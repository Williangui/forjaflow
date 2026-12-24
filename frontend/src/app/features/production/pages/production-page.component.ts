import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';
import { CompanyContextService } from '../../../core/company/company-context.service';

interface ProductOption {
  variations?: Array<{ id: string; sku: string; name: string }>;
}

interface PrinterOption {
  id: string;
  name: string;
  model: string | null;
}

interface ProductionOrder {
  id: string;
  orderNumber: string;
  variationId: string;
  printerId: string | null;
  quantity: number;
  status: string;
  dueAt: string | null;
  plannedPrintMinutes: number | null;
  actualPrintMinutes: number | null;
}

interface ProductionFormValue {
  orderNumber: string;
  variationId: string;
  orderItemId: string;
  quantity: number;
  plannedPrintMinutes: number | null;
}

const nextStatuses: Record<string, string[]> = {
  AWAITING_SLICING: ['QUEUED', 'CANCELLED'],
  QUEUED: ['PRINTING', 'CANCELLED'],
  PRINTING: ['POST_PROCESSING', 'CANCELLED'],
  POST_PROCESSING: ['PACKING', 'CANCELLED'],
  PACKING: ['READY_FOR_PICKUP', 'CANCELLED'],
  READY_FOR_PICKUP: ['SHIPPED', 'CANCELLED'],
};

const statusNames: Record<string, string> = {
  AWAITING_SLICING: 'Aguardando fatiamento',
  QUEUED: 'Na fila',
  PRINTING: 'Imprimindo',
  POST_PROCESSING: 'Pós-processamento',
  PACKING: 'Embalagem',
  READY_FOR_PICKUP: 'Pronto para envio',
  SHIPPED: 'Enviado',
  CANCELLED: 'Cancelado',
};

@Component({
  selector: 'app-production-page',
  standalone: true,
  imports: [FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Produção" [description]="companyContext.isPersonalized()
        ? 'Gerencie ordens e o fluxo de produção dos seus personalizados.'
        : 'Gerencie ordens, impressoras e o fluxo Kanban da fábrica.'" />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Nova ordem de produção</h2>
          <p>Associe uma variação e, opcionalmente, um item de pedido.</p></div></div>
        <form class="inline-form production-form" novalidate (submit)="submitForm($event)">
          <label>Número da ordem<input [formField]="productionForm.orderNumber">
            @if (productionForm.orderNumber().touched() && productionForm.orderNumber().invalid()) {
              <small class="field-error">Informe um número de ordem.</small>
            }
          </label>
          <label>Variação<select [formField]="productionForm.variationId">
            <option value="">Selecione</option>
            @for (variation of variations(); track variation.id) {
              <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
            }
          </select>
            @if (productionForm.variationId().touched() && productionForm.variationId().invalid()) {
              <small class="field-error">Selecione uma variação.</small>
            }
          </label>
          <label>Item do pedido (opcional)<input [formField]="productionForm.orderItemId"></label>
          <label>Quantidade<input type="number" [formField]="productionForm.quantity"></label>
          @if (companyContext.isThreeD()) {
            <label>Tempo planejado (min)<input type="number" [formField]="productionForm.plannedPrintMinutes"></label>
          }
          <button class="primary-button" type="submit">+ Criar ordem</button>
        </form>
      </section>

      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Quadro de produção</h2>
          <p>{{ orders().length }} ordens na operação</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) {
          <div class="empty-state"><span class="loader"></span><p>Carregando fila…</p></div>
        } @else if (loadError()) {
          <div class="empty-state" role="alert"><strong>Não foi possível carregar as ordens</strong><p>{{ loadError() }}</p></div>
        } @else if (orders().length === 0) {
          <div class="empty-state"><strong>Fila vazia</strong><p>Crie uma ordem de produção para começar.</p></div>
        } @else {
          <div class="order-grid">
            @for (order of orders(); track order.id) {
              <article class="order-card">
                <div class="order-card-heading">
                  <div><strong>{{ order.orderNumber }}</strong>
                    <small>{{ variationName(order.variationId) }} · {{ order.quantity }} un.</small></div>
                  <span class="record-status">{{ statusName(order.status) }}</span>
                </div>
                <div class="production-actions">
                  @if (companyContext.isThreeD() && order.status !== 'SHIPPED' && order.status !== 'CANCELLED') {
                    <label class="compact-field">Impressora
                      <select [value]="order.printerId ?? ''" (change)="assignPrinter(order.id, $event)">
                        <option value="">Sem impressora</option>
                        @for (printer of printers(); track printer.id) {
                          <option [value]="printer.id">{{ printer.name }}</option>
                        }
                      </select>
                    </label>
                  }
                  @if (companyContext.isThreeD() && order.status === 'PRINTING') {
                    @if (order.plannedPrintMinutes) {
                      <span class="planned-print-time">Previsto na precificação: {{ order.plannedPrintMinutes }} min</span>
                    }
                    <label class="compact-field">Tempo real (min)
                      <input type="number" min="1" [value]="printTime(order)"
                        (input)="setPrintTime(order.id, $event)">
                    </label>
                    <button class="secondary-button" type="button" [disabled]="!printTime(order)"
                      (click)="recordPrintTime(order)">Registrar tempo</button>
                  }
                </div>
                @if (next(order.status).length) {
                  <div class="order-actions">
                    @for (status of next(order.status); track status) {
                      <button class="secondary-button" type="button" (click)="changeStatus(order, status)">
                        {{ statusName(status) }}
                      </button>
                    }
                  </div>
                }
              </article>
            }
          </div>
        }
      </section>
    </section>
  `,
})
export class ProductionPageComponent {
  readonly #api = inject(ErpApiService);
  readonly companyContext = inject(CompanyContextService);
  readonly #reloadKey = signal(0);
  readonly #orders = httpResource<ProductionOrder[]>(() => {
    this.#reloadKey();
    return '/api/v1/production-orders';
  });
  readonly #products = httpResource<ProductOption[]>(() => '/api/v1/products');
  readonly #printers = httpResource<PrinterOption[]>(() =>
    this.companyContext.activeCompany()?.segment !== 'IMPRESSAO_3D' ? undefined : '/api/v1/printers',
  );
  readonly orders = computed(() => this.#orders.hasValue() ? this.#orders.value() : []);
  readonly variations = computed(() => (this.#products.hasValue() ? this.#products.value() : [])
    .flatMap((product) => product.variations ?? []));
  readonly printers = computed(() => this.#printers.hasValue() ? this.#printers.value() : []);
  readonly loading = this.#orders.isLoading;
  readonly loadError = computed(() => this.#orders.error() ? 'Verifique a conexão com a API.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly #printTimes = signal<Record<string, number>>({});
  readonly model = signal<ProductionFormValue>({
    orderNumber: '',
    variationId: '',
    orderItemId: '',
    quantity: 1,
    plannedPrintMinutes: null,
  });
  readonly productionForm = form(this.model, (path) => {
    required(path.orderNumber);
    maxLength(path.orderNumber, 40);
    required(path.variationId);
    min(path.quantity, 1);
    min(path.plannedPrintMinutes, 1);
  });

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.productionForm, {
      action: async () => {
        const value = this.model();
        const body = {
          orderNumber: value.orderNumber.trim(),
          variationId: value.variationId,
          orderItemId: value.orderItemId.trim() || null,
          quantity: value.quantity,
          plannedPrintMinutes: value.plannedPrintMinutes,
        };
        this.#api.create('production-orders', body).subscribe({
          next: () => {
            this.notice.set('Ordem de produção criada.');
            this.model.set({ ...value, orderNumber: '', orderItemId: '' });
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  assignPrinter(orderId: string, event: Event): void {
    const printerId = (event.target as HTMLSelectElement).value;
    if (!printerId) {
      return;
    }
    this.error.set('');
    this.#api.update(`production-orders/${orderId}/printer`, { printerId }).subscribe({
      next: () => {
        this.notice.set('Impressora atribuída à ordem.');
        this.reload();
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  changeStatus(order: ProductionOrder, status: string): void {
    this.#api.update(`production-orders/${order.id}/status`, { status, note: null }).subscribe({
      next: () => {
        this.notice.set(`Ordem atualizada para ${this.statusName(status)}.`);
        this.reload();
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  recordPrintTime(order: ProductionOrder): void {
    const minutes = this.printTime(order);
    if (minutes <= 0) {
      return;
    }
    this.#api.create(`production-orders/${order.id}/print-time`, { minutes, note: null }).subscribe({
      next: () => {
        this.notice.set('Tempo de impressão registrado.');
        this.#printTimes.update((times) => ({ ...times, [order.id]: 0 }));
        this.reload();
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  setPrintTime(orderId: string, event: Event): void {
    const minutes = (event.target as HTMLInputElement).valueAsNumber;
    this.#printTimes.update((times) => ({ ...times, [orderId]: Number.isFinite(minutes) ? minutes : 0 }));
  }

  printTime(order: ProductionOrder): number {
    return this.#printTimes()[order.id] ?? order.plannedPrintMinutes ?? 0;
  }

  next(status: string): string[] {
    return nextStatuses[status] ?? [];
  }

  statusName(status: string): string {
    if (status === 'PRINTING' && this.companyContext.isPersonalized()) return 'Montando';
    return statusNames[status] ?? status;
  }

  variationName(variationId: string): string {
    return this.variations().find((variation) => variation.id === variationId)?.sku ?? variationId;
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
