import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { LabelPipe } from '../shared/label.pipe';
import { errorMessage } from './error-message';
import { TicketService } from './ticket.service';

describe('TicketService', () => {
  let service: TicketService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(TicketService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('sends only the filters that are set', () => {
    service.list({ q: 'vpn', status: '', category: 'NETWORK', assignedToMe: false, page: 0 }).subscribe();

    const request = backend.expectOne((r) => r.url === '/api/tickets').request;
    expect(request.params.keys().sort()).toEqual(['category', 'page', 'q']);
  });

  it('calls the approval endpoint with the reviewed text', () => {
    service.approve(3, 'Final').subscribe();

    const call = backend.expectOne('/api/tickets/3/approve');
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual({ content: 'Final' });
  });
});

describe('errorMessage', () => {
  const response = (status: number, error: unknown) => new HttpErrorResponse({ status, error });

  it('explains each kind of failure without leaking internals', () => {
    expect(errorMessage(response(0, null))).toContain('unavailable');
    expect(errorMessage(response(409, { detail: 'Already approved' }))).toBe('Already approved');
    expect(errorMessage(response(400, { errors: { title: 'too short' } }))).toBe('title: too short');
    expect(errorMessage(new Error('stack'))).toBe('Something went wrong.');
  });
});

describe('LabelPipe', () => {
  it('makes enum names readable', () => {
    expect(new LabelPipe().transform('ACCOUNT_ACCESS')).toBe('Account access');
    expect(new LabelPipe().transform('WORKPLACE_IT')).toBe('Workplace IT');
    expect(new LabelPipe().transform(null)).toBe('—');
  });
});
