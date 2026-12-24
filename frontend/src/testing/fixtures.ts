import { Role, TicketDetail, User } from '../app/core/models';

export function user(role: Role, id = 1): User {
  return { id, email: `${role.toLowerCase()}@test.local`, fullName: `Test ${role}`, role, enabled: true };
}

export function ticket(overrides: Partial<TicketDetail> = {}): TicketDetail {
  return {
    id: 7,
    title: 'VPN down',
    description: 'The VPN does not connect',
    status: 'ANALYSED',
    analysisStatus: 'DONE',
    requesterName: 'Lea Martin',
    assigneeName: null,
    assigneeId: null,
    createdAt: '2026-01-05T09:00:00Z',
    updatedAt: '2026-01-05T09:00:00Z',
    analysis: {
      category: 'NETWORK',
      priority: 'HIGH',
      summary: 'VPN down.',
      suggestedTeam: 'INFRASTRUCTURE',
      analyser: 'local-keywords-v1',
      analysedAt: '2026-01-05T09:00:01Z',
    },
    reply: { content: 'Hello Lea', approved: false, approvedBy: null, approvedAt: null },
    ...overrides,
  };
}

/** Puts a signed-in user of the given role in the storage that AuthService reads at start-up. */
export function signIn(role: Role): void {
  sessionStorage.setItem('copilot.session', JSON.stringify({ token: 'test-token', user: user(role) }));
}
