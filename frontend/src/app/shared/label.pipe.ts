import { Pipe, PipeTransform } from '@angular/core';

/** ACCOUNT_ACCESS becomes "Account access". */
@Pipe({ name: 'label', standalone: true })
export class LabelPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (!value) {
      return '—';
    }
    const words = value.toLowerCase().replaceAll('_', ' ').replace(/\bit\b/, 'IT');
    return words.charAt(0).toUpperCase() + words.slice(1);
  }
}
