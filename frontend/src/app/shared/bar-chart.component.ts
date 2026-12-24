import { Component, Input } from '@angular/core';
import { LabelPipe } from './label.pipe';

interface Bar {
  key: string;
  count: number;
  percent: number;
}

/** Horizontal bars with the value written next to each one, so no hover is needed to read them. */
@Component({
  selector: 'app-bar-chart',
  standalone: true,
  imports: [LabelPipe],
  template: `
    <figure class="card">
      <figcaption>{{ heading }}</figcaption>
      @for (bar of bars; track bar.key) {
        <div class="bar-row">
          <span class="bar-label">{{ bar.key | label }}</span>
          <span class="bar-track"><span class="bar-fill" [style.width.%]="bar.percent"></span></span>
          <span class="bar-value">{{ bar.count }}</span>
        </div>
      } @empty {
        <p class="muted">No data yet.</p>
      }
    </figure>
  `,
})
export class BarChartComponent {
  @Input({ required: true }) heading!: string;
  bars: Bar[] = [];

  /** Keys listed in `order` keep that order; without it, the largest bar comes first. */
  @Input() order: readonly string[] | null = null;

  @Input({ required: true })
  set data(data: Record<string, number>) {
    const max = Math.max(1, ...Object.values(data));
    const bars = Object.entries(data).map(([key, count]) => ({ key, count, percent: (100 * count) / max }));
    const order = this.order;
    this.bars = bars.sort((a, b) =>
      order ? order.indexOf(a.key) - order.indexOf(b.key) : b.count - a.count,
    );
  }
}
