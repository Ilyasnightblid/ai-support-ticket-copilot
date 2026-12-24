import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'tickets',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/ticket-list/ticket-list.component').then((m) => m.TicketListComponent),
  },
  {
    path: 'tickets/new',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/ticket-new/ticket-new.component').then((m) => m.TicketNewComponent),
  },
  {
    path: 'tickets/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/ticket-detail/ticket-detail.component').then((m) => m.TicketDetailComponent),
  },
  {
    path: 'metrics',
    canActivate: [authGuard, roleGuard('ADMIN')],
    loadComponent: () => import('./pages/metrics/metrics.component').then((m) => m.MetricsComponent),
  },
  {
    path: 'users',
    canActivate: [authGuard, roleGuard('ADMIN')],
    loadComponent: () => import('./pages/users/users.component').then((m) => m.UsersComponent),
  },
  { path: '**', redirectTo: 'tickets' },
];
