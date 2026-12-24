import { Component, Input } from '@angular/core';
import { LabelPipe } from './label.pipe';

@Component({
  selector: 'app-badge',
  standalone: true,
  imports: [LabelPipe],
  template: `<span class="badge" [attr.data-value]="value">{{ value | label }}</span>`,
})
export class BadgeComponent {
  @Input({ required: true }) value!: string | null;
}
