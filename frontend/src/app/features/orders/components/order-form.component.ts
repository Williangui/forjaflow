import { Component, effect, input, output, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';

export interface VariationOption {
  id: string;
  sku: string;
  name: string;
}

export interface ChannelOption {
  id: string;
  displayName: string;
}

export interface OrderFormValue {
  channelId: string;
  source: string;
  externalOrderId: string;
  customerName: string;
  customerPhone: string;
  marketplaceFee: number;
  shippingFee: number;
}

interface OrderItemFormValue {
  variationId: string;
  quantity: number;
  unitPrice: number;
  plannedPrintMinutes?: number | null;
}

export interface CreateOrderRequest {
  channelId: string | null;
  source: string;
  externalOrderId: string | null;
  customerName: string | null;
  customerPhone: string | null;
  customerReference: string | null;
  shippingDeadline: string | null;
  notes: string | null;
  marketplaceFee: number;
  shippingFee: number;
  items: Array<{ variationId: string; quantity: number; unitPrice: number; plannedPrintMinutes?: number | null }>;
}

export interface EditOrderValue {
  id: string;
  channelId: string | null;
  source: string;
  externalOrderId: string | null;
  customerName: string | null;
  customerPhone: string | null;
  customerReference: string | null;
  shippingDeadline: string | null;
  notes: string | null;
  marketplaceFee: number;
  shippingFee: number;
  items: Array<{ variationId: string; quantity: number; unitPrice: number; plannedPrintMinutes?: number | null }>;
}

@Component({
  selector: 'app-order-form',
  standalone: true,
  imports: [FormField],
  template: `
    <section class="panel create-panel">
      <div class="panel-heading"><div><h2>{{ editing() ? 'Editar pedido' : 'Registrar pedido' }}</h2>
        <p>{{ editing()
          ? 'Edite os dados e aprove novamente para reenviar os itens à produção.'
          : 'Associe o pedido a uma variação cadastrada.' }}</p></div>
        @if (editing()) {
          <button class="secondary-button" type="button" (click)="cancel.emit()">Cancelar edição</button>
        }
      </div>
      <form class="inline-form order-form" novalidate (submit)="submitForm($event)">
        <label>Origem<select [formField]="orderForm.source">
          <option value="MANUAL">Manual</option><option value="MERCADO_LIVRE">Mercado Livre</option>
          <option value="SHOPEE">Shopee</option><option value="CSV">Importação CSV</option>
        </select></label>
        <label>Canal<select [formField]="orderForm.channelId">
          <option value="">Sem canal</option>
          @for (channel of channels(); track channel.id) {
            <option [value]="channel.id">{{ channel.displayName }}</option>
          }
        </select></label>
        <label>ID externo<input [formField]="orderForm.externalOrderId"></label>
        <label>Cliente<input [formField]="orderForm.customerName"></label>
        <label>Telefone do cliente<input type="tel" autocomplete="tel" [formField]="orderForm.customerPhone"></label>
        <label>Taxa (R$)<input type="number" step="0.01" [formField]="orderForm.marketplaceFee"></label>
        <label>Frete (R$)<input type="number" step="0.01" [formField]="orderForm.shippingFee"></label>
        <div class="order-items">
          <div class="order-items-heading"><strong>Itens do pedido</strong>
            <button class="secondary-button" type="button" (click)="addItem()">+ Adicionar item</button></div>
          @for (item of items(); track $index; let index = $index) {
            <div class="order-line">
              <label>Variação<select [value]="item.variationId" (change)="setVariation(index, $event)">
                <option value="">Selecione</option>
                @for (variation of variations(); track variation.id) {
                  <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
                }
              </select>
                @if (lineErrors() && !item.variationId) {
                  <small class="field-error">Selecione uma variação.</small>
                }
              </label>
              <label>Quantidade<input type="number" min="1" [value]="item.quantity"
                (input)="setNumber(index, 'quantity', $event)">
                @if (lineErrors() && item.quantity < 1) {
                  <small class="field-error">Informe uma quantidade maior que zero.</small>
                }
              </label>
              <label>Preço unitário (R$)<input type="number" min="0" step="0.01" [value]="item.unitPrice"
                (input)="setNumber(index, 'unitPrice', $event)">
                @if (lineErrors() && item.unitPrice < 0) {
                  <small class="field-error">O preço não pode ser negativo.</small>
                }
              </label>
              @if (items().length > 1) {
                <button class="secondary-button remove-order-item" type="button"
                  (click)="removeItem(index)" aria-label="Remover item">Remover</button>
              }
            </div>
          }
        </div>
        <button class="primary-button" type="submit">{{ editing() ? 'Salvar alterações' : '+ Registrar pedido' }}</button>
      </form>
    </section>
  `,
})
export class OrderFormComponent {
  readonly variations = input<VariationOption[]>([]);
  readonly channels = input<ChannelOption[]>([]);
  readonly editing = input<EditOrderValue | null>(null);
  readonly submitted = output<CreateOrderRequest>();
  readonly cancel = output<void>();
  readonly model = signal<OrderFormValue>({
    channelId: '',
    source: 'MANUAL',
    externalOrderId: '',
    customerName: '',
    customerPhone: '',
    marketplaceFee: 0,
    shippingFee: 0,
  });
  readonly items = signal<OrderItemFormValue[]>([this.newItem()]);
  readonly lineErrors = signal(false);
  readonly orderForm = form(this.model, (path) => {
    required(path.source);
    maxLength(path.externalOrderId, 160);
    maxLength(path.customerName, 200);
    maxLength(path.customerPhone, 40);
    min(path.marketplaceFee, 0);
    min(path.shippingFee, 0);
  });

  constructor() {
    effect(() => {
      const editing = this.editing();
      if (!editing) {
        this.model.set({
          channelId: '',
          source: 'MANUAL',
          externalOrderId: '',
          customerName: '',
          customerPhone: '',
          marketplaceFee: 0,
          shippingFee: 0,
        });
        this.items.set([this.newItem()]);
        return;
      }
      this.model.set({
        channelId: editing.channelId ?? '',
        source: editing.source,
        externalOrderId: editing.externalOrderId ?? '',
        customerName: editing.customerName ?? '',
        customerPhone: editing.customerPhone ?? '',
        marketplaceFee: editing.marketplaceFee,
        shippingFee: editing.shippingFee,
      });
      this.items.set(editing.items.map((item) => ({ ...item })));
    });
  }

  addItem(): void {
    this.items.update((items) => [...items, this.newItem()]);
  }

  removeItem(index: number): void {
    this.items.update((items) => items.length > 1 ? items.filter((_, itemIndex) => itemIndex !== index) : items);
  }

  setVariation(index: number, event: Event): void {
    const variationId = (event.target as HTMLSelectElement).value;
    this.items.update((items) => items.map((item, itemIndex) =>
      itemIndex === index ? { ...item, variationId } : item));
  }

  setNumber(index: number, field: 'quantity' | 'unitPrice', event: Event): void {
    const parsedValue = Number((event.target as HTMLInputElement).value);
    const value = Number.isFinite(parsedValue) ? parsedValue : 0;
    this.items.update((items) => items.map((item, itemIndex) =>
      itemIndex === index ? { ...item, [field]: value } : item));
  }

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.orderForm, {
      action: async () => {
        const items = this.items();
        const hasInvalidItem = items.length === 0 || items.some((item) =>
          !item.variationId || !Number.isFinite(item.quantity) || item.quantity < 1 ||
          !Number.isFinite(item.unitPrice) || item.unitPrice < 0);
        this.lineErrors.set(hasInvalidItem);
        if (hasInvalidItem) return undefined;

        const value = this.model();
        this.submitted.emit({
          channelId: value.channelId || null,
          source: value.source,
          externalOrderId: value.externalOrderId.trim() || null,
          customerName: value.customerName.trim() || null,
          customerPhone: value.customerPhone.trim() || null,
          customerReference: this.editing()?.customerReference ?? null,
          shippingDeadline: this.editing()?.shippingDeadline ?? null,
          notes: this.editing()?.notes ?? null,
          marketplaceFee: value.marketplaceFee,
          shippingFee: value.shippingFee,
          items: items.map(({ variationId, quantity, unitPrice, plannedPrintMinutes }) => ({
            variationId, quantity, unitPrice, plannedPrintMinutes: plannedPrintMinutes ?? null,
          })),
        });
        this.model.update((current) => ({ ...current, externalOrderId: '', customerName: '', customerPhone: '' }));
        return undefined;
      },
    });
  }

  private newItem(): OrderItemFormValue {
    return { variationId: '', quantity: 1, unitPrice: 0 };
  }
}
