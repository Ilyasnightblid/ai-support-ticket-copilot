import { Metrics, NewUser, TicketDetail, TicketSummary, User } from '../core/models';
import { DEMO_PASSWORD, draftFor, MockTicket, seedTickets, USERS } from './mock-data';

export interface MockRequest {
  method: string;
  path: string;
  params: Record<string, string>;
  body: any;
  token: string | null;
}

export interface MockResponse {
  status: number;
  body: unknown;
}

const ANALYSIS_DELAY_MS = 3000;
const ok = (body: unknown, status = 200): MockResponse => ({ status, body });
const fail = (status: number, detail: string): MockResponse => ({ status, body: { detail } });

/**
 * An in-memory stand-in for the API, for demonstrations and screenshots. It follows the same role
 * rules so that the screens look right, but it enforces nothing: the real rules live in the back end.
 * Its state is lost when the page is reloaded.
 */
export class MockApi {
  private users: User[] = USERS.map((user) => ({ ...user }));
  private tickets: MockTicket[] = seedTickets();

  constructor(private readonly delayMs = ANALYSIS_DELAY_MS) {
    this.approveSeed(2);
  }

  handle(request: MockRequest): MockResponse {
    const { method, path, body } = request;
    if (path === '/api/auth/login') {
      return this.login(body);
    }
    const viewer = this.users.find((u) => request.token === `demo-${u.id}` && u.enabled);
    if (!viewer) {
      return fail(401, 'Please sign in');
    }
    const staff = viewer.role !== 'REQUESTER';
    const [, , resource, id, action] = path.split('/');

    if (resource === 'tickets') {
      if (!id) {
        return method === 'POST' ? this.create(viewer, body) : this.list(viewer, request.params);
      }
      const ticket = this.tickets.find((t) => t.id === Number(id) && (staff || t.requesterId === viewer.id));
      if (!ticket) {
        return fail(404, 'Ticket not found');
      }
      if (!action) {
        return ok(this.view(ticket, viewer));
      }
      return staff ? this.act(viewer, ticket, action, body) : fail(403, 'Not allowed');
    }
    if (resource === 'users' && id === 'staff' && staff) {
      return ok(this.users.filter((u) => u.role !== 'REQUESTER' && u.enabled));
    }
    if (viewer.role !== 'ADMIN') {
      return fail(403, 'Not allowed');
    }
    if (resource === 'metrics') {
      return ok(this.metrics());
    }
    if (resource === 'users') {
      return this.manageUsers(method, Number(id), body);
    }
    return fail(404, 'Not found');
  }

  private login(body: { email: string; password: string }): MockResponse {
    const user = this.users.find((u) => u.email === body.email.toLowerCase() && u.enabled);
    return user && body.password === DEMO_PASSWORD
      ? ok({ token: `demo-${user.id}`, user })
      : fail(401, 'Invalid email or password');
  }

  private list(viewer: User, params: Record<string, string>): MockResponse {
    const staff = viewer.role !== 'REQUESTER';
    const q = (params['q'] ?? '').toLowerCase();
    const found = this.tickets
      .filter((t) => staff || t.requesterId === viewer.id)
      .filter((t) => !params['status'] || t.status === params['status'])
      .filter((t) => !q || `${t.title} ${t.description}`.toLowerCase().includes(q))
      .filter((t) => !staff || !params['category'] || t.analysis?.category === params['category'])
      .filter((t) => !staff || !params['priority'] || t.analysis?.priority === params['priority'])
      .filter((t) => !staff || !params['assignedToMe'] || t.assigneeId === viewer.id)
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    const page = Number(params['page'] ?? 0);
    const items: TicketSummary[] = found.slice(page * 20, (page + 1) * 20).map((t) => ({
      id: t.id,
      title: t.title,
      status: t.status,
      analysisStatus: t.analysisStatus,
      category: staff ? t.analysis?.category ?? null : null,
      priority: staff ? t.analysis?.priority ?? null : null,
      suggestedTeam: staff ? t.analysis?.suggestedTeam ?? null : null,
      requesterName: t.requesterName,
      assigneeName: staff ? t.assigneeName : null,
      createdAt: t.createdAt,
    }));
    return ok({ items, page, size: 20, total: found.length });
  }

  private view(ticket: MockTicket, viewer: User): TicketDetail {
    const { requesterId, history, ...detail } = ticket;
    if (viewer.role !== 'REQUESTER') {
      return structuredClone(detail);
    }
    return structuredClone({
      ...detail,
      analysis: null,
      assigneeName: null,
      assigneeId: null,
      reply: detail.reply?.approved ? detail.reply : null,
    });
  }

  private create(viewer: User, body: { title: string; description: string }): MockResponse {
    const at = new Date().toISOString();
    const ticket: MockTicket = {
      id: this.tickets.length + 1,
      requesterId: viewer.id,
      title: body.title,
      description: body.description,
      status: 'ANALYSING',
      analysisStatus: 'RUNNING',
      requesterName: viewer.fullName,
      assigneeName: null,
      assigneeId: null,
      createdAt: at,
      updatedAt: at,
      analysis: null,
      reply: null,
      history: [{ action: 'TICKET_CREATED', actor: viewer.email, detail: null, at }],
    };
    this.tickets.push(ticket);
    setTimeout(() => this.completeAnalysis(ticket, viewer), this.delayMs);
    return ok(this.view(ticket, viewer), 201);
  }

  /** The mock does not analyse text: every new ticket gets the same neutral placeholder analysis. */
  private completeAnalysis(ticket: MockTicket, requester: User): void {
    ticket.status = 'ANALYSED';
    ticket.analysisStatus = 'DONE';
    ticket.analysis = {
      category: 'GENERAL',
      priority: 'MEDIUM',
      suggestedTeam: 'SERVICE_DESK',
      summary: ticket.title,
      analyser: 'demo mode (no analysis is run)',
      analysedAt: new Date().toISOString(),
    };
    const content = draftFor(requester, ticket.title, 'Could you give us a few more details about what you need?');
    ticket.reply = { content, approved: false, approvedBy: null, approvedAt: null };
    this.log(ticket, 'system', 'ANALYSIS_COMPLETED', 'GENERAL / MEDIUM');
  }

  private act(viewer: User, ticket: MockTicket, action: string, body: any): MockResponse {
    const approved = !!ticket.reply?.approved;
    const replyable = ticket.status === 'ANALYSED' || ticket.status === 'IN_PROGRESS';
    switch (action) {
      case 'audit':
        return ok([...ticket.history]);
      case 'draft':
        if (approved || !replyable) {
          return fail(409, 'This reply cannot be changed');
        }
        ticket.reply = { content: body.content, approved: false, approvedBy: null, approvedAt: null };
        this.log(ticket, viewer.email, 'DRAFT_EDITED');
        break;
      case 'approve':
        if (approved || !replyable) {
          return fail(409, 'This reply cannot be changed');
        }
        this.approve(ticket, viewer, body.content);
        break;
      case 'assignee': {
        const assignee = this.users.find((u) => u.id === body.assigneeId && u.role !== 'REQUESTER');
        if (!assignee || ticket.status === 'RESOLVED') {
          return fail(409, 'This ticket cannot be assigned');
        }
        this.assign(ticket, assignee);
        this.log(ticket, viewer.email, 'ASSIGNED', assignee.email);
        break;
      }
      case 'start':
        if (ticket.status !== 'ANALYSED') {
          return fail(409, 'Work cannot start on this ticket');
        }
        ticket.status = 'IN_PROGRESS';
        if (!ticket.assigneeId) {
          this.assign(ticket, viewer);
        }
        this.log(ticket, viewer.email, 'WORK_STARTED');
        break;
      case 'resolve':
        if (ticket.status !== 'IN_PROGRESS') {
          return fail(409, 'Only a ticket in progress can be resolved');
        }
        ticket.status = 'RESOLVED';
        this.log(ticket, viewer.email, 'TICKET_RESOLVED');
        break;
      case 'reanalyse': {
        if (approved || ticket.status !== 'ANALYSED') {
          return fail(409, 'This ticket cannot be analysed again');
        }
        ticket.status = 'ANALYSING';
        ticket.analysisStatus = 'RUNNING';
        this.log(ticket, viewer.email, 'REANALYSIS_REQUESTED');
        const previous = { analysis: ticket.analysis, reply: ticket.reply };
        setTimeout(() => Object.assign(ticket, previous, { status: 'ANALYSED', analysisStatus: 'DONE' }), this.delayMs);
        break;
      }
      default:
        return fail(404, 'Not found');
    }
    return ok(this.view(ticket, viewer));
  }

  private approve(ticket: MockTicket, viewer: User, content: string): void {
    const at = new Date().toISOString();
    ticket.reply = { content, approved: true, approvedBy: viewer.fullName, approvedAt: at };
    ticket.status = 'IN_PROGRESS';
    if (!ticket.assigneeId) {
      this.assign(ticket, viewer);
    }
    this.log(ticket, viewer.email, 'REPLY_APPROVED', content);
  }

  /** One ticket starts already answered so that the screens and metrics are not empty. */
  private approveSeed(id: number): void {
    const ticket = this.tickets.find((t) => t.id === id)!;
    this.approve(ticket, this.users[1], ticket.reply!.content);
  }

  private assign(ticket: MockTicket, user: User): void {
    ticket.assigneeId = user.id;
    ticket.assigneeName = user.fullName;
  }

  private log(ticket: MockTicket, actor: string, action: string, detail: string | null = null): void {
    ticket.history.push({ action, actor, detail, at: new Date().toISOString() });
  }

  private metrics(): Metrics {
    const count = (key: (t: MockTicket) => string | undefined) =>
      this.tickets.reduce<Record<string, number>>((totals, ticket) => {
        const value = key(ticket);
        if (value) {
          totals[value] = (totals[value] ?? 0) + 1;
        }
        return totals;
      }, {});
    const approved = this.tickets.filter((t) => t.reply?.approved);
    const minutes = approved.map((t) => (Date.parse(t.reply!.approvedAt!) - Date.parse(t.createdAt)) / 60_000);
    const unchanged = approved.filter((t) =>
      !t.history.some((e) => e.action === 'DRAFT_EDITED'));
    return {
      totalTickets: this.tickets.length,
      byStatus: count((t) => t.status),
      byCategory: count((t) => t.analysis?.category),
      byPriority: count((t) => t.analysis?.priority),
      byTeam: count((t) => t.analysis?.suggestedTeam),
      failedAnalyses: 0,
      approvedReplies: approved.length,
      approvedWithoutEdit: unchanged.length,
      averageMinutesToApproval: minutes.length ? minutes.reduce((a, b) => a + b, 0) / minutes.length : null,
    };
  }

  private manageUsers(method: string, id: number, body: any): MockResponse {
    if (method === 'GET') {
      return ok(structuredClone(this.users));
    }
    if (method === 'POST') {
      const { password, ...fields } = body as NewUser;
      if (this.users.some((u) => u.email === fields.email.toLowerCase())) {
        return fail(409, 'A user with this email already exists');
      }
      const user = { ...fields, email: fields.email.toLowerCase(), id: this.users.length + 1, enabled: true };
      this.users.push(user);
      return ok(user, 201);
    }
    const user = this.users.find((u) => u.id === id);
    if (!user) {
      return fail(404, 'User not found');
    }
    user.enabled = body.enabled;
    return ok({ ...user });
  }
}
