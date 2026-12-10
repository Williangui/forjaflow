import { Component, input } from '@angular/core';

@Component({
  selector: 'app-metric-card',
  standalone: true,
  template: `
    <article class="metric-card">
      <span [class]="'metric-icon ' + tone()">{{ icon() }}</span>
      <span class="metric-label">{{ label() }}</span>
      <strong>{{ value() }}</strong>
      <small>{{ detail() }}</small>
    </article>
  `,
})
export class MetricCardComponent {
  readonly label = input.required<string>();
  readonly value = input.required<number | string>();
  readonly detail = input.required<string>();
  readonly icon = input.required<string>();
  readonly tone = input('orange');
}
