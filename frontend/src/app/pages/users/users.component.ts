import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AdminService } from '../../core/admin.service';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';
import { Role, User } from '../../core/models';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <h1>Users</h1>
    @if (error()) {
      <p class="error" role="alert">{{ error() }}</p>
    }
    <ul class="tickets">
      @for (user of users(); track user.id) {
        <li class="card user-row">
          <span><strong>{{ user.fullName }}</strong> <span class="muted">{{ user.email }} · {{ user.role }}</span></span>
          <button type="button" class="secondary" [disabled]="user.id === auth.user()?.id" (click)="toggle(user)">
            {{ user.enabled ? 'Disable' : 'Enable' }}
          </button>
        </li>
      }
    </ul>

    <section class="card medium">
      <h2>Add a user</h2>
      <form [formGroup]="form" (ngSubmit)="create()">
        <label>Full name <input formControlName="fullName"></label>
        <label>Email <input type="email" formControlName="email" autocomplete="off"></label>
        <label>Password (8 characters or more)
          <input type="password" formControlName="password" autocomplete="new-password">
        </label>
        <label>Role
          <select formControlName="role">
            <option value="REQUESTER">Requester</option>
            <option value="AGENT">Agent</option>
            <option value="ADMIN">Admin</option>
          </select>
        </label>
        <button type="submit" [disabled]="form.invalid">Create user</button>
      </form>
    </section>
  `,
})
export class UsersComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly admin = inject(AdminService);

  readonly users = signal<User[]>([]);
  readonly error = signal('');
  readonly form = inject(FormBuilder).nonNullable.group({
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    role: ['REQUESTER' as Role, Validators.required],
  });

  ngOnInit(): void {
    this.reload();
  }

  create(): void {
    this.error.set('');
    this.admin.createUser(this.form.getRawValue()).subscribe({
      next: () => {
        this.form.reset();
        this.reload();
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  toggle(user: User): void {
    this.error.set('');
    this.admin.setEnabled(user.id, !user.enabled).subscribe({
      next: () => this.reload(),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  private reload(): void {
    this.admin.users().subscribe({
      next: (users) => this.users.set(users),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
