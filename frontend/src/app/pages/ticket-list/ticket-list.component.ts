import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, debounceTime, EMPTY, merge, Subject, switchMap, timer } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';
import { CATEGORIES, Page, PRIORITIES, STATUSES, TicketFilter, TicketSummary } from '../../core/models';
import { TicketService } from '../../core/ticket.service';
import { BadgeComponent } from '../../shared/badge.component';
import { LabelPipe } from '../../shared/label.pipe';

const REFRESH_MS = 5000;

@Component({
  selector: 'app-ticket-list',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, DatePipe, BadgeComponent, LabelPipe],
  templateUrl: './ticket-list.component.html',
})
export class TicketListComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly tickets = inject(TicketService);
  private readonly destroyRef = inject(DestroyRef);

  readonly statuses = STATUSES;
  readonly categories = CATEGORIES;
  readonly priorities = PRIORITIES;
  readonly filters = inject(FormBuilder).nonNullable.group({
    q: '',
    status: '' as TicketFilter['status'],
    category: '' as TicketFilter['category'],
    priority: '' as TicketFilter['priority'],
    assignedToMe: false,
  });
  readonly page = signal<Page<TicketSummary> | null>(null);
  readonly error = signal('');
  private readonly pageNumber = signal(0);
  private readonly pageRequested = new Subject<void>();

  ngOnInit(): void {
    const filtersChanged = this.filters.valueChanges.pipe(debounceTime(300));
    filtersChanged.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.goTo(0));

    // switchMap drops the answer of an outdated request; the timer keeps analysis statuses fresh.
    merge(timer(0, REFRESH_MS), this.pageRequested)
      .pipe(
        switchMap(() => this.load()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((page) => {
        this.page.set(page);
        this.error.set('');
      });
  }

  goTo(page: number): void {
    this.pageNumber.set(page);
    this.pageRequested.next();
  }

  private load() {
    return this.tickets.list({ ...this.filters.getRawValue(), page: this.pageNumber() }).pipe(
      catchError((error) => {
        this.error.set(errorMessage(error));
        return EMPTY;
      }),
    );
  }
}
