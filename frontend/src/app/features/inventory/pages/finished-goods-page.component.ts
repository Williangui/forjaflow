import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface ProductOption {
  variations?: Array<{ id: string; sku: string; name: string }>;
}

interface FinishedGoodsRecord {
  id: string;
  variationId: string;
  quantity: number;
  minimumQuantity: number;
  lowStock: boolean;
}

interface MovementFormValue {
  variationId: string;
  quantity: number;
  direction: string;
  note: string;
}

interface MinimumFormValue {
  variationId: string;
  minimumQuantity: number;
}

@Component({
  selector: 'app-finished-goods-page',
  standalone: true,
  imports: [FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Produtos prontos" description="Acompanhe estoque de pronta entrega e níveis mínimos." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Ajustar estoque acabado</h2>
          <p>Registre uma entrada de produção/devolução ou uma saída manual.</p></div></div>
        <form class="inline-form finished-form" novalidate (submit)="adjustStock($event)">
          <label>Variação<select [formField]="movementForm.variationId">
            <option value="">Selecione</option>
            @for (variation of variations(); track variation.id) {
              <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
            }
          </select></label>
          <label>Direção<select [formField]="movementForm.direction">
            <option value="IN">Entrada</option><option value="OUT">Saída</option>
          </select></label>
          <label>Quantidade<input type="number" [formField]="movementForm.quantity"></label>
          <label>Observação<input [formField]="movementForm.note"></label>
          <button class="primary-button" type="submit">Registrar ajuste</button>
        </form>
      </section>
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Estoque mínimo</h2>
          <p>Configure a quantidade de alerta para a variação selecionada.</p></div></div>
        <form class="inline-form minimum-form" novalidate (submit)="setMinimum($event)">
          <label>Variação<select [formField]="minimumForm.variationId">
            <option value="">Selecione</option>
            @for (variation of variations(); track variation.id) {
              <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
            }
          </select></label>
          <label>Quantidade mínima<input type="number" [formField]="minimumForm.minimumQuantity"></label>
          <button class="primary-button" type="submit">Salvar mínimo</button>
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Saldo de produtos acabados</h2>
          <p>{{ stock().length }} variações com saldo controlado</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando estoque…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Não foi possível carregar o estoque</strong><p>{{ loadError() }}</p></div> }
        @else if (!stock().length) { <div class="empty-state"><strong>Estoque acabado vazio</strong><p>Registre uma entrada de produto para começar.</p></div> }
        @else {
          <div class="record-list">
            @for (item of stock(); track item.id) {
              <article class="record-row">
                <span class="record-symbol">▣</span>
                <div class="record-main"><strong>{{ variationName(item.variationId) }}</strong>
                  <small>Disponível: {{ item.quantity }} un. · Mínimo: {{ item.minimumQuantity }} un.</small></div>
                @if (item.lowStock) { <span class="record-status low-stock">Estoque baixo</span> }
              </article>
            }
          </div>
        }
      </section>
    </section>
  `,
})
export class FinishedGoodsPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #stock = httpResource<FinishedGoodsRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/inventory/finished-goods';
  });
  readonly #products = httpResource<ProductOption[]>(() => '/api/v1/products');
  readonly stock = computed(() => this.#stock.hasValue() ? this.#stock.value() : []);
  readonly variations = computed(() => (this.#products.hasValue() ? this.#products.value() : [])
    .flatMap((product) => product.variations ?? []));
  readonly loading = this.#stock.isLoading;
  readonly loadError = computed(() => this.#stock.error() ? 'Verifique a conexão com a API.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly movementModel = signal<MovementFormValue>({
    variationId: '', quantity: 1, direction: 'IN', note: '',
  });
  readonly minimumModel = signal<MinimumFormValue>({ variationId: '', minimumQuantity: 0 });
  readonly movementForm = form(this.movementModel, (path) => {
    required(path.variationId);
    min(path.quantity, 1);
    maxLength(path.note, 500);
  });
  readonly minimumForm = form(this.minimumModel, (path) => {
    required(path.variationId);
    min(path.minimumQuantity, 0);
  });

  adjustStock(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.movementForm, {
      action: async () => {
        const value = this.movementModel();
        this.#api.create('inventory/finished-goods/movements', {
          variationId: value.variationId,
          quantity: value.quantity,
          inbound: value.direction === 'IN',
          note: value.note.trim() || null,
        }).subscribe({
          next: () => {
            this.notice.set('Movimentação de produto acabado registrada.');
            this.movementModel.set({ ...value, quantity: 1, note: '' });
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  setMinimum(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.minimumForm, {
      action: async () => {
        const value = this.minimumModel();
        this.#api.update(`inventory/finished-goods/${value.variationId}/minimum`, {
          minimumQuantity: value.minimumQuantity,
        }).subscribe({
          next: () => {
            this.notice.set('Estoque mínimo atualizado.');
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  variationName(variationId: string): string {
    const variation = this.variations().find((item) => item.id === variationId);
    return variation ? `${variation.sku} — ${variation.name}` : variationId;
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
