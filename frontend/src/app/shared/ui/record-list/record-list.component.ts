import { Component, input, output } from '@angular/core';
import { ErpRecord } from '../../../core/data-access/erp-api.service';

@Component({
  selector: 'app-record-list',
  standalone: true,
  template: `
    <section class="panel records-panel">
      <div class="panel-heading">
        <div><h2>{{ title() }}</h2><p>{{ records().length }} registros encontrados</p></div>
        <button class="secondary-button" type="button" (click)="refresh.emit()">↻ Atualizar</button>
      </div>
      @if (loading()) {
        <div class="empty-state"><span class="loader"></span><p>Carregando dados…</p></div>
      } @else if (error()) {
        <div class="empty-state" role="alert"><strong>Não foi possível carregar os dados</strong>
          <p>{{ error() }}</p><button class="secondary-button" (click)="refresh.emit()">Tentar novamente</button></div>
      } @else if (records().length === 0) {
        <div class="empty-state"><span class="empty-icon">◫</span><strong>Nenhum registro por aqui</strong>
          <p>Os dados cadastrados neste módulo aparecerão nesta lista.</p></div>
      } @else {
        <div class="record-list">
          @for (record of records(); track record['id'] ?? $index) {
            <article class="record-row">
              <span class="record-symbol">{{ icon() }}</span>
              <div class="record-main"><strong>{{ titleFor(record) }}</strong>
                <small>{{ subtitleFor(record) || 'Registro ForjaFlow' }}</small></div>
              @if (record['status']) { <span class="record-status">{{ record['status'] }}</span> }
            </article>
          }
        </div>
      }
    </section>
  `,
})
export class RecordListComponent {
  readonly title = input.required<string>();
  readonly icon = input('◫');
  readonly records = input<ErpRecord[]>([]);
  readonly loading = input(false);
  readonly error = input('');
  readonly refresh = output<void>();

  titleFor(record: ErpRecord): string {
    return String(record['name'] ?? record['sku'] ?? record['orderNumber'] ?? record['code'] ?? 'Registro');
  }

  subtitleFor(record: ErpRecord): string {
    const fields = ['sku', 'status', 'material', 'color', 'remainingGrams', 'quantity'];
    const labels: Record<string, string> = {
      sku: 'SKU', status: 'Status', material: 'Material', color: 'Cor',
      remainingGrams: 'Saldo (g)', quantity: 'Quantidade',
    };
    return fields
      .filter((field) => record[field] !== undefined && record[field] !== null)
      .map((field) => `${labels[field]}: ${record[field]}`)
      .join(' · ');
  }
}
