import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { demoMode } from './demo/demo';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (demoMode) {
      <p class="demo-banner">Demo mode: fictitious data held in the browser, no server. Password: <code>demo</code></p>
    }
    @if (auth.user(); as user) {
      <header class="topbar">
        <a class="brand" routerLink="/tickets">Support Copilot</a>
        <nav aria-label="Main">
          <a routerLink="/tickets" routerLinkActive="active">Tickets</a>
          @if (user.role === 'ADMIN') {
            <a routerLink="/metrics" routerLinkActive="active">Metrics</a>
            <a routerLink="/users" routerLinkActive="active">Users</a>
          }
        </nav>
        <div class="who">
          <span>{{ user.fullName }} · {{ user.role }}</span>
          <button type="button" class="secondary" (click)="logout()">Sign out</button>
        </div>
      </header>
    }
    <main>
      <router-outlet />
    </main>
  `,
})
export class AppComponent {
  readonly demoMode = demoMode;
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
