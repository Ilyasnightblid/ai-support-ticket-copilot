import { AuditEvent, Role, TicketDetail, User } from '../core/models';

// Fictitious people and tickets. The analyses and drafts are copied from the output of the
// local analyser (local-keywords-v1) for these exact texts.

export const DEMO_PASSWORD = 'demo';

export const USERS: User[] = [
  { id: 1, email: 'admin@demo.local', fullName: 'Amina Admin', role: 'ADMIN' as Role, enabled: true },
  { id: 2, email: 'agent@demo.local', fullName: 'Adam Agent', role: 'AGENT' as Role, enabled: true },
  { id: 3, email: 'requester@demo.local', fullName: 'Lea Martin', role: 'REQUESTER' as Role, enabled: true },
  { id: 4, email: 'requester2@demo.local', fullName: 'Karim Benali', role: 'REQUESTER' as Role, enabled: true },
];

export interface MockTicket extends TicketDetail {
  requesterId: number;
  history: AuditEvent[];
}

interface Seed {
  requester: User;
  title: string;
  description: string;
  analysis: [category: string, priority: string, team: string, sentence: string];
  draft: string;
}

const LEA = USERS[2];
const KARIM = USERS[3];
const URGENT = 'We understand this is urgent and are treating it as a priority. ';

const SEEDS: Seed[] = [
  {
    requester: LEA,
    title: 'Cannot log in after password reset',
    description: 'I reset my password this morning and now the login page says my account is locked. '
      + 'I have a client meeting at noon and I need access urgently.',
    analysis: ['ACCOUNT_ACCESS', 'HIGH', 'IDENTITY',
      'I reset my password this morning and now the login page says my account is locked.'],
    draft: URGENT + 'To restore your access, could you confirm the email address of the account and the exact '
      + 'message shown when you try to sign in? Please do not send us your password.',
  },
  {
    requester: LEA,
    title: 'Charged twice for the March invoice',
    description: 'Our card was debited twice for the same invoice. Please refund the duplicate payment.',
    analysis: ['BILLING', 'MEDIUM', 'FINANCE', 'Please refund the duplicate payment.'],
    draft: 'Could you send us the invoice number and the date of the transaction concerned, so that we can '
      + 'check it with the finance team? Please do not include card numbers.',
  },
  {
    requester: LEA,
    title: 'Production dashboard is down for everyone',
    description: 'Since 9am the dashboard returns a 500 error for all users. The whole team is blocked.',
    analysis: ['BUG', 'CRITICAL', 'APPLICATION', 'Since 9am the dashboard returns a 500 error for all users.'],
    draft: URGENT + 'To reproduce the problem, could you tell us the steps you followed, when it first happened '
      + 'and, if possible, attach a screenshot of the error?',
  },
  {
    requester: LEA,
    title: 'VPN keeps disconnecting',
    description: 'The VPN drops every few minutes when I work from home. Wifi itself is fine.',
    analysis: ['NETWORK', 'MEDIUM', 'INFRASTRUCTURE', 'The VPN drops every few minutes when I work from home.'],
    draft: 'Could you tell us where you are connecting from, whether other sites or services work, and '
      + 'roughly when the problem started?',
  },
  {
    requester: KARIM,
    title: 'Laptop screen flickers',
    description: 'The screen of my laptop flickers when it is plugged into the docking station.',
    analysis: ['HARDWARE', 'MEDIUM', 'WORKPLACE_IT',
      'The screen of my laptop flickers when it is plugged into the docking station.'],
    draft: 'Could you give us the model or asset number of the equipment and tell us whether the problem '
      + 'happens with other cables or another port?',
  },
  {
    requester: KARIM,
    title: 'Suggestion: dark mode',
    description: 'It would be nice to have a dark mode in the reporting tool. No rush at all.',
    analysis: ['FEATURE_REQUEST', 'LOW', 'PRODUCT', 'It would be nice to have a dark mode in the reporting tool.'],
    draft: 'We have noted your suggestion. Could you describe how you would use it and how often, so that the '
      + 'product team can assess it?',
  },
];

export function draftFor(requester: User, title: string, body: string): string {
  const firstName = requester.fullName.split(' ')[0];
  return `Hello ${firstName},\n\nThank you for your message about "${title}". ${body}\n\n`
    + 'Kind regards,\nThe support team';
}

export function seedTickets(now = Date.now()): MockTicket[] {
  return SEEDS.map((seed, index) => {
    const at = new Date(now - (SEEDS.length - index) * 17 * 60_000).toISOString();
    const [category, priority, suggestedTeam, sentence] = seed.analysis;
    const separator = /[.!?]$/.test(seed.title) ? ' ' : '. ';
    return {
      id: index + 1,
      requesterId: seed.requester.id,
      title: seed.title,
      description: seed.description,
      status: 'ANALYSED',
      analysisStatus: 'DONE',
      requesterName: seed.requester.fullName,
      assigneeName: null,
      assigneeId: null,
      createdAt: at,
      updatedAt: at,
      analysis: {
        category: category as never,
        priority: priority as never,
        suggestedTeam,
        summary: seed.title + separator + sentence,
        analyser: 'local-keywords-v1 (demo data)',
        analysedAt: at,
      },
      reply: {
        content: draftFor(seed.requester, seed.title, seed.draft),
        approved: false,
        approvedBy: null,
        approvedAt: null,
      },
      history: [
        { action: 'TICKET_CREATED', actor: seed.requester.email, detail: null, at },
        { action: 'ANALYSIS_COMPLETED', actor: 'system', detail: `${category} / ${priority}`, at },
      ],
    } satisfies MockTicket;
  });
}
