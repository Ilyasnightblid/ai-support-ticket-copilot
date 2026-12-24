import { fakeAsync, tick } from '@angular/core/testing';
import { demoInterceptors, demoMode } from './demo';
import { MockApi, MockRequest } from './mock-api';

describe('demo mode', () => {
  const call = (api: MockApi, token: string | null, path: string, extra: Partial<MockRequest> = {}) =>
    api.handle({ method: 'GET', path, params: {}, body: null, token, ...extra });

  it('is off unless the demo configuration replaces the file', () => {
    expect(demoMode).toBeFalse();
    expect(demoInterceptors).toEqual([]);
  });

  it('asks for the demo password', () => {
    const login = (password: string) => call(new MockApi(), null, '/api/auth/login',
      { method: 'POST', body: { email: 'agent@demo.local', password } }).status;

    expect(login('demo')).toBe(200);
    expect(login('wrong')).toBe(401);
  });

  it('shows a requester only their tickets, without analysis or draft', () => {
    const api = new MockApi();

    const own = call(api, 'demo-3', '/api/tickets/1').body as { analysis: unknown; reply: unknown };
    expect(own.analysis).toBeNull();
    expect(own.reply).toBeNull();
    expect(call(api, 'demo-4', '/api/tickets/1').status).toBe(404);
    expect(call(api, 'demo-3', '/api/tickets/1/audit').status).toBe(403);
    expect(call(api, 'demo-2', '/api/metrics').status).toBe(403);
  });

  it('plays the analysis of a new ticket and lets an agent approve it', fakeAsync(() => {
    const api = new MockApi(1000);
    const body = { title: 'New problem', description: 'Something happened' };
    const id = (call(api, 'demo-3', '/api/tickets', { method: 'POST', body }).body as { id: number }).id;
    tick(1000);

    const approved = call(api, 'demo-2', `/api/tickets/${id}/approve`, { method: 'POST', body: { content: 'Ok' } });

    expect(approved.status).toBe(200);
    expect((call(api, 'demo-3', `/api/tickets/${id}`).body as { reply: { content: string } }).reply.content).toBe('Ok');
  }));
});
