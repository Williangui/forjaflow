import { Component, input, output, signal } from '@angular/core';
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
  variationId: string;
  quantity: number;
  unitPrice: number;
  marketplaceFee: number;
  shippingFee: number;
}

export interface CreateOrderRequest {
  channelId: string | null;
  source: string;
  externalOrderId: string | null;
  customerName: string | null;
  marketplaceFee: number;
  shippingFee: number;
  items: Array<{ variationId: string; quantity: number; unitPrice: number }>;
}

@Component({
  selector: 'app-order-form',
  standalone: true,
  imports: [FormField],
  template: `
    <section class="panel create-panel">
      <div class="panel-heading"><div><h2>Registrar pedido</h2>
        <p>Associe o pedido a uma variação cadastrada.</p></div></div>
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
        <label>Variação<select [formField]="orderForm.variationId">
          <option value="">Selecione</option>
          @for (variation of variations(); track variation.id) {
            <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
          }
        </select>
          @if (orderForm.variationId().touched() && orderForm.variationId().invalid()) {
            <small class="field-error">Selecione uma variação.</small>
          }
        </label>
        <label>ID externo<input [formField]="orderForm.externalOrderId"></label>
        <label>Cliente<input [formField]="orderForm.customerName"></label>
        <label>Quantidade<input type="number" [formField]="orderForm.quantity">
          @if (orderForm.quantity().touched() && orderForm.quantity().invalid()) {
            <small class="field-error">Informe uma quantidade maior que zero.</small>
          }
        </label>
        <label>Preço unitário (R$)<input type="number" step="0.01" [formField]="orderForm.unitPrice">
          @if (orderForm.unitPrice().touched() && orderForm.unitPrice().invalid()) {
            <small class="field-error">O preço não pode ser negativo.</small>
          }
        </label>
        <label>Taxa (R$)<input type="number" step="0.01" [formField]="orderForm.marketplaceFee"></label>
        <label>Frete (R$)<input type="number" step="0.01" [formField]="orderForm.shippingFee"></label>
        <button class="primary-button" type="submit">+ Registrar pedido</button>
      </form>
    </section>
  `,
})
export class OrderFormComponent {
  readonly variations = input<VariationOption[]>([]);
  readonly channels = input<ChannelOption[]>([]);
  readonly submitted = output<CreateOrderRequest>();
  readonly model = signal<OrderFormValue>({
    channelId: '',
    source: 'MANUAL',
    externalOrderId: '',
    customerName: '',
    variationId: '',
    quantity: 1,
    unitPrice: 0,
    marketplaceFee: 0,
    shippingFee: 0,
  });
  readonly orderForm = form(this.model, (path) => {
    required(path.source);
    required(path.variationId, { message: 'Selecione uma variação.' });
    maxLength(path.externalOrderId, 160);
    maxLength(path.customerName, 200);
    min(path.quantity, 1, { message: 'A quantidade deve ser maior que zero.' });
    min(path.unitPrice, 0, { message: 'O preço não pode ser negativo.' });
    min(path.marketplaceFee, 0);
    min(path.shippingFee, 0);
  });

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.orderForm, {
      action: async () => {
        const value = this.model();
        this.submitted.emit({
          channelId: value.channelId || null,
          source: value.source,
          externalOrderId: value.externalOrderId.trim() || null,
          customerName: value.customerName.trim() || null,
          marketplaceFee: value.marketplaceFee,
          shippingFee: value.shippingFee,
          items: [{ variationId: value.variationId, quantity: value.quantity, unitPrice: value.unitPrice }],
        });
        this.model.update((current) => ({ ...current, externalOrderId: '', customerName: '' }));
        return undefined;
      },
    });
  }
}
