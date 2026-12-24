import { DatePipe } from '@angular/common';
import { Component, computed, DestroyRef, inject, Input, numberAttribute, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, EMPTY, filter, interval, Observable, switchMap } from 'rxjs';
import { AdminService } from '../../core/admin.service';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';
import { AuditEvent, TicketDetail, User } from '../../core/models';
import { TicketService } from '../../core/ticket.service';
import { BadgeComponent } from '../../shared/badge.component';
import { LabelPipe } from '../../shared/label.pipe';

const POLL_MS = 1500;

@Component({
  selector: 'app-ticket-detail',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe, BadgeComponent, LabelPipe],
  templateUrl: './ticket-detail.component.html',
})
export class TicketDetailComponent implements OnInit {
  @Input({ required: true, transform: numberAttribute }) id!: number;

  readonly auth = inject(AuthService);
  private readonly tickets = inject(TicketService);
  private readonly admin = inject(AdminService);
  private readonly destroyRef = inject(DestroyRef);

  readonly ticket = signal<TicketDetail | null>(null);
  readonly history = signal<AuditEvent[]>([]);
  readonly staff = signal<User[]>([]);
  readonly error = signal('');
  readonly notice = signal('');
  readonly busy = signal(false);
  readonly draft = signal('');
  /** The agent's explicit statement that the text was read; any edit withdraws it. */
  readonly reviewed = signal(false);

  readonly analysing = computed(() => {
    const status = this.ticket()?.analysisStatus;
    return status === 'PENDING' || status === 'RUNNING';
  });
  readonly canReply = computed(() => {
    const ticket = this.ticket();
    return !!ticket && !ticket.reply?.approved && (ticket.status === 'ANALYSED' || ticket.status === 'IN_PROGRESS');
  });

  ngOnInit(): void {
    this.run(this.tickets.get(this.id));
    if (this.auth.isStaff()) {
      this.admin.staff().pipe(takeUntilDestroyed(this.destroyRef)).subscribe((staff) => this.staff.set(staff));
    }
    interval(POLL_MS)
      .pipe(
        filter(() => this.analysing() && !this.busy()),
        switchMap(() => this.tickets.get(this.id).pipe(catchError(() => EMPTY))),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((ticket) => this.show(ticket));
  }

  editDraft(text: string): void {
    this.draft.set(text);
    this.reviewed.set(false);
    this.notice.set('');
  }

  saveDraft(): void {
    this.run(this.tickets.saveDraft(this.id, this.draft()), 'Draft saved. It has not been sent.');
  }

  approve(): void {
    this.run(this.tickets.approve(this.id, this.draft()), 'Reply approved and visible to the requester.');
  }

  act(action: 'start' | 'resolve' | 'reanalyse'): void {
    this.run(this.tickets.act(this.id, action));
  }

  assign(assigneeId: number): void {
    this.run(this.tickets.assign(this.id, assigneeId));
  }

  private run(request: Observable<TicketDetail>, success = ''): void {
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (ticket) => {
        this.busy.set(false);
        this.notice.set(success);
        this.show(ticket);
      },
      error: (error) => {
        this.busy.set(false);
        this.error.set(errorMessage(error));
      },
    });
  }

  private show(ticket: TicketDetail): void {
    const previous = this.ticket()?.reply?.content ?? '';
    const next = ticket.reply?.content ?? '';
    // Replace the editor's text only when the server's text changed, never over unsaved typing.
    if (next !== previous) {
      this.draft.set(next);
      this.reviewed.set(false);
    }
    this.ticket.set(ticket);
    if (this.auth.isStaff()) {
      this.tickets.history(this.id)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe((events) => this.history.set(events));
    }
  }
}
