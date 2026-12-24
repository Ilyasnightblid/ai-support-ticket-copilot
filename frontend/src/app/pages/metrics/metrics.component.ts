import { DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { AdminService } from '../../core/admin.service';
import { errorMessage } from '../../core/error-message';
import { Metrics, PRIORITIES, STATUSES } from '../../core/models';
import { BarChartComponent } from '../../shared/bar-chart.component';

@Component({
  selector: 'app-metrics',
  standalone: true,
  imports: [DecimalPipe, BarChartComponent],
  template: `
    <h1>Metrics</h1>
    @if (error()) {
      <p class="error" role="alert">{{ error() }}</p>
    }
    @if (metrics(); as m) {
      <div class="tiles">
        <div class="card tile"><strong>{{ m.totalTickets }}</strong><span>Tickets</span></div>
        <div class="card tile"><strong>{{ m.approvedReplies }}</strong><span>Approved replies</span></div>
        <div class="card tile">
          <strong>{{ m.approvedWithoutEdit }} / {{ m.approvedReplies }}</strong><span>Drafts sent unchanged</span>
        </div>
        <div class="card tile">
          <strong>{{ m.averageMinutesToApproval === null ? '—' : (m.averageMinutesToApproval | number: '1.0-1') + ' min' }}</strong>
          <span>Average time to approval</span>
        </div>
        <div class="card tile"><strong>{{ m.failedAnalyses }}</strong><span>Failed analyses</span></div>
      </div>
      <div class="charts">
        <app-bar-chart heading="Tickets by status" [order]="statuses" [data]="m.byStatus" />
        <app-bar-chart heading="Tickets by priority" [order]="priorities" [data]="m.byPriority" />
        <app-bar-chart heading="Tickets by category" [data]="m.byCategory" />
        <app-bar-chart heading="Tickets by suggested team" [data]="m.byTeam" />
      </div>
    }
  `,
})
export class MetricsComponent implements OnInit {
  private readonly admin = inject(AdminService);

  readonly statuses = STATUSES;
  readonly priorities = PRIORITIES;
  readonly metrics = signal<Metrics | null>(null);
  readonly error = signal('');

  ngOnInit(): void {
    this.admin.metrics().subscribe({
      next: (metrics) => this.metrics.set(metrics),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
