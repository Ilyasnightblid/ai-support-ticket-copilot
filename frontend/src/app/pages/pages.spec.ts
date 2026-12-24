import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Type } from '@angular/core';
import { discardPeriodicTasks, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { signIn, ticket, user } from '../../testing/fixtures';
import { LoginComponent } from './login/login.component';
import { MetricsComponent } from './metrics/metrics.component';
import { TicketListComponent } from './ticket-list/ticket-list.component';
import { TicketNewComponent } from './ticket-new/ticket-new.component';
import { UsersComponent } from './users/users.component';

function render<T>(component: Type<T>) {
  TestBed.configureTestingModule({
    imports: [component],
    providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(component);
  fixture.detectChanges();
  return {
    fixture,
    component: fixture.componentInstance,
    element: fixture.nativeElement as HTMLElement,
    backend: TestBed.inject(HttpTestingController),
    router: TestBed.inject(Router),
  };
}

describe('pages', () => {
  beforeEach(() => sessionStorage.clear());

  it('login: shows the server message and stays on the page', () => {
    const { fixture, component, element, backend } = render(LoginComponent);
    component.form.setValue({ email: 'a@test.local', password: 'wrong' });

    component.submit();
    backend.expectOne('/api/auth/login')
      .flush({ detail: 'Invalid email or password' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(element.querySelector('[role=alert]')!.textContent).toContain('Invalid email or password');
  });

  it('new ticket: refuses short input, then opens the created ticket', () => {
    const { component, backend, router } = render(TicketNewComponent);
    const navigate = spyOn(router, 'navigate');
    component.form.setValue({ title: 'VPN', description: 'short' });
    expect(component.form.invalid).toBeTrue();

    component.form.setValue({ title: 'VPN down', description: 'It does not connect' });
    component.submit();
    backend.expectOne('/api/tickets').flush(ticket({ id: 12 }));

    expect(navigate).toHaveBeenCalledWith(['/tickets', 12]);
  });

  it('ticket list: offers analysis filters to staff and applies them', fakeAsync(() => {
    signIn('AGENT');
    const { fixture, component, element, backend } = render(TicketListComponent);
    const empty = { items: [], page: 0, size: 20, total: 0 };
    tick(0);
    backend.expectOne((r) => r.url === '/api/tickets').flush(empty);

    component.filters.patchValue({ priority: 'CRITICAL' });
    tick(300);

    expect(backend.expectOne((r) => r.url === '/api/tickets').request.params.get('priority')).toBe('CRITICAL');
    fixture.detectChanges();
    expect(element.textContent).toContain('Assigned to me');
    discardPeriodicTasks();
  }));

  it('ticket list: hides analysis filters from requesters', () => {
    signIn('REQUESTER');
    const { element } = render(TicketListComponent);

    expect(element.textContent).toContain('My tickets');
    expect(element.textContent).not.toContain('Priority');
  });

  it('metrics: draws one labelled bar per value', () => {
    const { fixture, element, backend } = render(MetricsComponent);
    backend.expectOne('/api/metrics').flush({
      totalTickets: 3, byStatus: { RESOLVED: 1, NEW: 2 }, byCategory: {}, byPriority: {}, byTeam: {},
      failedAnalyses: 0, approvedReplies: 1, approvedWithoutEdit: 1, averageMinutesToApproval: 4.25,
    });
    fixture.detectChanges();

    const labels = Array.from(element.querySelectorAll('.bar-label'), (e) => e.textContent);
    expect(labels).toEqual(['New', 'Resolved']);
    expect(element.querySelector<HTMLElement>('.bar-fill')!.style.width).toBe('100%');
    expect(element.textContent).toContain('1 / 1');
  });

  it('users: lists accounts and toggles them', () => {
    signIn('ADMIN');
    const { fixture, element, backend } = render(UsersComponent);
    backend.expectOne('/api/users').flush([user('AGENT', 2)]);
    fixture.detectChanges();

    element.querySelector<HTMLButtonElement>('.user-row button')!.click();

    const call = backend.expectOne('/api/users/2/enabled');
    expect(call.request.body).toEqual({ enabled: false });
  });
});
