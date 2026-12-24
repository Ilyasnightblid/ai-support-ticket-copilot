import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AuditEvent, Page, TicketDetail, TicketFilter, TicketSummary } from './models';

@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/tickets';

  list(filter: TicketFilter): Observable<Page<TicketSummary>> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filter)) {
      if (value !== undefined && value !== '' && value !== false) {
        params = params.set(key, String(value));
      }
    }
    return this.http.get<Page<TicketSummary>>(this.url, { params });
  }

  get(id: number): Observable<TicketDetail> {
    return this.http.get<TicketDetail>(`${this.url}/${id}`);
  }

  create(title: string, description: string): Observable<TicketDetail> {
    return this.http.post<TicketDetail>(this.url, { title, description });
  }

  history(id: number): Observable<AuditEvent[]> {
    return this.http.get<AuditEvent[]>(`${this.url}/${id}/audit`);
  }

  saveDraft(id: number, content: string): Observable<TicketDetail> {
    return this.http.put<TicketDetail>(`${this.url}/${id}/draft`, { content });
  }

  approve(id: number, content: string): Observable<TicketDetail> {
    return this.http.post<TicketDetail>(`${this.url}/${id}/approve`, { content });
  }

  assign(id: number, assigneeId: number): Observable<TicketDetail> {
    return this.http.put<TicketDetail>(`${this.url}/${id}/assignee`, { assigneeId });
  }

  act(id: number, action: 'start' | 'resolve' | 'reanalyse'): Observable<TicketDetail> {
    return this.http.post<TicketDetail>(`${this.url}/${id}/${action}`, {});
  }
}
