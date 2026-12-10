import { httpResource } from '@angular/common/http';
import { Component, computed, input } from '@angular/core';
import { ErpRecord } from '../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';
import { RecordListComponent } from '../../shared/ui/record-list/record-list.component';

@Component({
  selector: 'app-resource-page',
  standalone: true,
  imports: [PageHeaderComponent, RecordListComponent],
  template: `
    <section class="page-content">
      <app-page-header [title]="title()" [description]="description()" />
      <ng-content select="[resource-feedback]" />
      <ng-content select="[resource-actions]" />
      <app-record-list [title]="'Registros de ' + title()" [icon]="icon()"
        [records]="records()" [loading]="loading()" [error]="loadError()"
        (refresh)="reload()" />
    </section>
  `,
})
export class ResourcePageComponent {
  readonly title = input.required<string>();
  readonly description = input.required<string>();
  readonly apiPath = input.required<string>();
  readonly reloadKey = input(0);
  readonly #resource = httpResource<ErpRecord[]>(() => {
    this.reloadKey();
    return `/api/v1/${this.apiPath()}`;
  });
  readonly records = computed(() => this.#resource.hasValue() ? this.#resource.value() : []);
  readonly loading = this.#resource.isLoading;
  readonly loadError = computed(() => this.#resource.error()
    ? 'Não foi possível carregar os dados deste módulo. Tente novamente.'
    : '');

  icon(): string {
    const icons: Record<string, string> = {
      products: '▦', 'inventory/spools': '◉', 'inventory/supplies': '▤',
      orders: '⇄', 'production-orders': '▥', printers: '▣',
      'finance/entries': '◈', channels: '⌁',
    };
    return icons[this.apiPath()] ?? '◫';
  }

  reload(): void {
    this.#resource.reload();
  }
}
