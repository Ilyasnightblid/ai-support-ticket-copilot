import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, discardPeriodicTasks, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signIn, ticket, user } from '../../../testing/fixtures';
import { Role, TicketDetail } from '../../core/models';
import { TicketDetailComponent } from './ticket-detail.component';

describe('TicketDetailComponent', () => {
  let fixture: ComponentFixture<TicketDetailComponent>;
  let backend: HttpTestingController;

  function open(role: Role, detail: TicketDetail): void {
    signIn(role);
    TestBed.configureTestingModule({
      imports: [TicketDetailComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    backend = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TicketDetailComponent);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    backend.expectOne('/api/tickets/7').flush(detail);
    if (role !== 'REQUESTER') {
      backend.expectOne('/api/users/staff').flush([user('AGENT', 2)]);
      backend.expectOne('/api/tickets/7/audit').flush([]);
    }
    fixture.detectChanges();
  }

  const element = () => fixture.nativeElement as HTMLElement;
  const approveButton = () => element().querySelector<HTMLButtonElement>('button.approve')!;

  beforeEach(() => sessionStorage.clear());

  it('shows the analysis and refuses approval until the agent confirms the review', fakeAsync(() => {
    open('AGENT', ticket());

    expect(element().textContent).toContain('Infrastructure');
    expect(element().textContent).toContain('Draft only');
    expect(approveButton().disabled).toBeTrue();

    fixture.componentInstance.reviewed.set(true);
    fixture.detectChanges();
    expect(approveButton().disabled).toBeFalse();

    fixture.componentInstance.editDraft('Changed after review');
    fixture.detectChanges();
    expect(approveButton().disabled).toBeTrue();
    discardPeriodicTasks();
  }));

  it('sends exactly the text in the editor when approving', fakeAsync(() => {
    open('AGENT', ticket());
    fixture.componentInstance.editDraft('My wording');
    fixture.componentInstance.reviewed.set(true);
    fixture.detectChanges();

    approveButton().click();

    const call = backend.expectOne('/api/tickets/7/approve');
    expect(call.request.body).toEqual({ content: 'My wording' });
    call.flush(ticket({
      status: 'IN_PROGRESS',
      reply: { content: 'My wording', approved: true, approvedBy: 'Test AGENT', approvedAt: '2026-01-05T10:00:00Z' },
    }));
    backend.expectOne('/api/tickets/7/audit').flush([]);
    fixture.detectChanges();
    expect(element().textContent).toContain('Approved by Test AGENT');
    expect(element().querySelector('textarea')).toBeNull();
    discardPeriodicTasks();
  }));

  it('polls while analysing and stops once analysed', fakeAsync(() => {
    open('AGENT', ticket({ status: 'ANALYSING', analysisStatus: 'RUNNING', analysis: null, reply: null }));
    expect(element().textContent).toContain('Analysing');

    tick(1500);
    backend.expectOne('/api/tickets/7').flush(ticket());
    backend.expectOne('/api/tickets/7/audit').flush([]);
    fixture.detectChanges();
    tick(3000);

    backend.expectNone('/api/tickets/7');
    expect(element().querySelector('textarea')).not.toBeNull();
    discardPeriodicTasks();
  }));

  it('gives a requester no analysis, editor or approval control', fakeAsync(() => {
    open('REQUESTER', ticket({ analysis: null, reply: null }));

    expect(element().textContent).toContain('has not replied yet');
    expect(element().textContent).not.toContain('AI analysis');
    expect(element().querySelector('textarea')).toBeNull();
    expect(approveButton()).toBeNull();
    discardPeriodicTasks();
  }));
});
