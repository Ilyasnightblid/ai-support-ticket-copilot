import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/error-message';
import { TicketService } from '../../core/ticket.service';

@Component({
  selector: 'app-ticket-new',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <a routerLink="/tickets">← Back to tickets</a>
    <section class="card medium">
      <h1>New ticket</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Title
          <input formControlName="title" maxlength="200" placeholder="In one line, what is wrong?">
        </label>
        <label>Description
          <textarea formControlName="description" rows="7" maxlength="4000"
                    placeholder="What happened, since when, and who is affected? Never include passwords."></textarea>
        </label>
        @if (error()) {
          <p class="error" role="alert">{{ error() }}</p>
        }
        <button type="submit" [disabled]="form.invalid || busy()">Create ticket</button>
      </form>
    </section>
  `,
})
export class TicketNewComponent {
  private readonly tickets = inject(TicketService);
  private readonly router = inject(Router);

  readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.minLength(5)]],
    description: ['', [Validators.required, Validators.minLength(10)]],
  });
  readonly error = signal('');
  readonly busy = signal(false);

  submit(): void {
    const { title, description } = this.form.getRawValue();
    this.busy.set(true);
    this.tickets.create(title, description).subscribe({
      next: (ticket) => this.router.navigate(['/tickets', ticket.id]),
      error: (error) => {
        this.busy.set(false);
        this.error.set(errorMessage(error));
      },
    });
  }
}
