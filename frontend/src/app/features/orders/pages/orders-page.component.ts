import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';
import {
  ChannelOption, CreateOrderRequest, EditOrderValue, OrderFormComponent, VariationOption,
} from '../components/order-form.component';

interface ProductOption {
  variations?: VariationOption[];
}

interface OrderItem {
  id: string;
  variationId: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
  plannedPrintMinutes: number | null;
}

interface OrderRecord {
  id: string;
  channelId: string | null;
  externalOrderId: string | null;
  source: string;
  status: string;
  customerName: string | null;
  customerPhone: string | null;
  customerReference: string | null;
  marketplaceFee: number;
  shippingFee: number;
  grossAmount: number;
  netAmount: number;
  shippingDeadline: string | null;
  notes: string | null;
  items: OrderItem[];
}

const nextStatuses: Record<string, string[]> = {
  RECEIVED: ['APPROVED', 'CANCELLED'],
  APPROVED: ['IN_PRODUCTION', 'CANCELLED'],
  IN_PRODUCTION: ['READY_TO_SHIP', 'CANCELLED'],
  READY_TO_SHIP: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['REFUNDED'],
};

const statusNames: Record<string, string> = {
  RECEIVED: 'Recebido', APPROVED: 'Aprovado', IN_PRODUCTION: 'Em produção',
  READY_TO_SHIP: 'Pronto para envio', SHIPPED: 'Enviado',
  CANCELLED: 'Cancelado', REFUNDED: 'Reembolsado',
};

@Component({
  selector: 'app-orders-page',
  standalone: true,
  imports: [CurrencyPipe, PageHeaderComponent, OrderFormComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Pedidos" description="Registre pedidos e acompanhe o fluxo até o envio." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <app-order-form [variations]="variations()" [channels]="channels()" [editing]="editingOrder()"
        (submitted)="save($event)" (cancel)="cancelEdit()" />
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Pedidos registrados</h2>
          <p>{{ orders().length }} pedidos</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) {
          <div class="empty-state"><span class="loader"></span><p>Carregando pedidos…</p></div>
        } @else if (loadError()) {
          <div class="empty-state" role="alert"><strong>Não foi possível carregar os pedidos</strong><p>{{ loadError() }}</p></div>
        } @else if (orders().length === 0) {
          <div class="empty-state"><strong>Nenhum pedido registrado</strong><p>Use o formulário acima para incluir o primeiro pedido.</p></div>
        } @else {
          <div class="order-grid">
            @for (order of orders(); track order.id) {
              <article class="order-card">
                <div class="order-card-heading">
                  <div><strong>{{ order.externalOrderId || 'Pedido manual' }}</strong>
                    <small>{{ order.customerName || order.source }}{{ order.customerPhone ? ' · ' + order.customerPhone : '' }}</small></div>
                  <span class="record-status">{{ statusName(order.status) }}</span>
                </div>
                <div class="order-meta"><span>{{ order.items.length }} item(ns)</span>
                  <span>Bruto {{ order.grossAmount | currency:'BRL' }}</span>
                  <span>Líquido {{ order.netAmount | currency:'BRL' }}</span></div>
                @if (next(order.status).length) {
                  <div class="order-actions">
                    @for (status of next(order.status); track status) {
                      <button class="secondary-button" type="button" (click)="changeStatus(order, status)">
                        {{ statusName(status) }}
                      </button>
                    }
                    @if (canEdit(order.status)) {
                      <button class="secondary-button" type="button" (click)="edit(order)">Editar pedido</button>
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
export class OrdersPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #orders = httpResource<OrderRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/orders';
  });
  readonly #products = httpResource<ProductOption[]>(() => '/api/v1/products');
  readonly #channels = httpResource<ChannelOption[]>(() => '/api/v1/channels');
  readonly orders = computed(() => this.#orders.hasValue() ? this.#orders.value() : []);
  readonly variations = computed(() => (this.#products.hasValue() ? this.#products.value() : [])
    .flatMap((product) => product.variations ?? []));
  readonly channels = computed(() => this.#channels.hasValue() ? this.#channels.value() : []);
  readonly loading = this.#orders.isLoading;
  readonly loadError = computed(() => this.#orders.error() ? 'Verifique a conexão com a API.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly editingOrder = signal<EditOrderValue | null>(null);

  save(value: CreateOrderRequest): void {
    this.notice.set('');
    this.error.set('');
    const editing = this.editingOrder();
    if (editing) {
      this.#api.update(`orders/${editing.id}`, value).subscribe({
        next: () => {
          this.editingOrder.set(null);
          this.notice.set('Pedido alterado. Aprove novamente para enviar à produção.');
          this.reload();
        },
        error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
      });
    } else {
      this.#api.create('orders', value).subscribe({
        next: () => {
          this.notice.set('Pedido registrado com sucesso.');
          this.reload();
        },
        error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
      });
    }
  }

  edit(order: OrderRecord): void {
    this.notice.set('');
    this.error.set('');
    this.editingOrder.set({
      id: order.id,
      channelId: order.channelId,
      source: order.source,
      externalOrderId: order.externalOrderId,
      customerName: order.customerName,
      customerPhone: order.customerPhone,
      customerReference: order.customerReference,
      shippingDeadline: order.shippingDeadline,
      notes: order.notes,
      marketplaceFee: order.marketplaceFee,
      shippingFee: order.shippingFee,
      items: order.items.map((item) => ({
        variationId: item.variationId,
        quantity: item.quantity,
        unitPrice: item.unitPrice,
        plannedPrintMinutes: item.plannedPrintMinutes,
      })),
    });
  }

  cancelEdit(): void {
    this.editingOrder.set(null);
  }

  canEdit(status: string): boolean {
    return status === 'RECEIVED' || status === 'APPROVED';
  }

  changeStatus(order: OrderRecord, status: string): void {
    this.notice.set('');
    this.error.set('');
    this.#api.update(`orders/${order.id}/status`, { status }).subscribe({
      next: () => {
        this.notice.set(`Pedido atualizado para ${this.statusName(status)}.`);
        this.reload();
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  next(status: string): string[] {
    return nextStatuses[status] ?? [];
  }

  statusName(status: string): string {
    return statusNames[status] ?? status;
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
