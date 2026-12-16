import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface SupplyRecord {
  id: string;
  sku: string;
  name: string;
  unit: string;
  quantity: number;
  minimumQuantity: number;
  unitCost: number;
  characteristicCategory: string | null;
  characteristicValue: string | null;
}

interface CharacteristicCategory {
  id: string;
  name: string;
  values: Array<{ id: string; value: string }>;
}

interface SupplyFormValue {
  sku: string;
  name: string;
  unit: string;
  minimumQuantity: number;
  unitCost: number;
}

interface MovementFormValue {
  supplyId: string;
  type: string;
  quantity: number;
  direction: string;
  note: string;
}

interface CategoryFormValue {
  name: string;
}

interface CharacteristicValueFormValue {
  categoryId: string;
  value: string;
}

@Component({
  selector: 'app-supplies-page',
  standalone: true,
  imports: [FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Insumos" description="Controle embalagens e materiais auxiliares com saldo rastreável." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Características de insumos</h2>
          <p>Cadastre categorias e valores para reutilizar no cadastro dos insumos.</p></div></div>
        <form class="inline-form supply-form" novalidate (submit)="createCharacteristicCategory($event)">
          <label>Nova categoria<input [formField]="categoryForm.name" placeholder="Ex.: Cor"></label>
          <button class="primary-button" type="submit">+ Cadastrar categoria</button>
        </form>
        <form class="inline-form supply-form" novalidate (submit)="createCharacteristicValue($event)">
          <label>Categoria<select [formField]="characteristicValueForm.categoryId">
            <option value="">Selecione</option>
            @for (category of characteristicCategories(); track category.id) {
              <option [value]="category.id">{{ category.name }}</option>
            }
          </select></label>
          <label>Novo valor<input [formField]="characteristicValueForm.value" placeholder="Ex.: Verde"></label>
          <button class="primary-button" type="submit">+ Adicionar valor</button>
        </form>
      </section>
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Novo insumo</h2><p>Cadastre caixas, etiquetas e materiais auxiliares.</p></div></div>
        <form class="inline-form supply-form" novalidate (submit)="createSupply($event)">
          <label>SKU<input [formField]="supplyForm.sku"></label>
          <label>Nome<input [formField]="supplyForm.name"></label>
          <label>Unidade<input [formField]="supplyForm.unit" placeholder="un, m, kg"></label>
          <label>Estoque mínimo<input type="number" [formField]="supplyForm.minimumQuantity"></label>
          <label>Custo unitário (R$)<input type="number" step="0.0001" [formField]="supplyForm.unitCost"></label>
          <label>Categoria da característica<select [value]="selectedCategoryId()" (change)="selectSupplyCategory($event)">
            <option value="">Sem característica</option>
            @for (category of characteristicCategories(); track category.id) {
              <option [value]="category.id">{{ category.name }}</option>
            }
          </select></label>
          <label>Valor<select [value]="selectedCharacteristicValueId()" (change)="selectSupplyCharacteristicValue($event)"
            [disabled]="!selectedCategoryId()">
            <option value="">Selecione</option>
            @for (value of selectedCharacteristicValues(); track value.id) {
              <option [value]="value.id">{{ value.value }}</option>
            }
          </select></label>
          <button class="primary-button" type="submit">+ Cadastrar insumo</button>
        </form>
      </section>
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Movimentar insumo</h2><p>Registre compras, consumo, perdas e ajustes.</p></div></div>
        <form class="inline-form supply-form" novalidate (submit)="moveSupply($event)">
          <label>Insumo<select [formField]="movementForm.supplyId">
            <option value="">Selecione</option>
            @for (supply of supplies(); track supply.id) {
              <option [value]="supply.id">{{ supply.sku }} — {{ supply.name }}</option>
            }
          </select></label>
          <label>Tipo<select [formField]="movementForm.type">
            <option value="PURCHASE">Compra</option><option value="CONSUMPTION">Consumo</option>
            <option value="LOSS">Perda</option><option value="RETURN">Devolução</option>
            <option value="ADJUSTMENT">Ajuste</option>
          </select></label>
          <label>Quantidade<input type="number" step="0.001" [formField]="movementForm.quantity"></label>
          @if (movementType() === 'ADJUSTMENT') {
            <label>Direção<select [formField]="movementForm.direction">
              <option value="IN">Entrada</option><option value="OUT">Saída</option>
            </select></label>
          }
          <label>Observação<input [formField]="movementForm.note"></label>
          <button class="primary-button" type="submit">Registrar movimentação</button>
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Saldo de insumos</h2><p>{{ supplies().length }} registros</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando estoque…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Falha ao carregar o estoque</strong><p>{{ loadError() }}</p></div> }
        @else if (!supplies().length) { <div class="empty-state"><strong>Nenhum insumo cadastrado</strong><p>Cadastre um insumo acima para iniciar o controle.</p></div> }
        @else {
          <div class="record-list">
            @for (supply of supplies(); track supply.id) {
              <article class="record-row">
                <span class="record-symbol">▤</span>
                <div class="record-main"><strong>{{ supply.name }} · {{ supply.sku }}</strong>
                  <small>Saldo: {{ supply.quantity }} {{ supply.unit }} · Mínimo: {{ supply.minimumQuantity }} · Custo: R$ {{ supply.unitCost }}
                    @if (supply.characteristicCategory && supply.characteristicValue) {
                      · {{ supply.characteristicCategory }}: {{ supply.characteristicValue }}
                    }
                  </small></div>
                @if (supply.quantity <= supply.minimumQuantity) { <span class="record-status low-stock">Estoque baixo</span> }
              </article>
            }
          </div>
        }
      </section>
    </section>
  `,
})
export class SuppliesPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #supplies = httpResource<SupplyRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/inventory/supplies';
  });
  readonly #characteristics = httpResource<CharacteristicCategory[]>(
    () => '/api/v1/inventory/supply-characteristics/categories',
  );
  readonly supplies = computed(() => this.#supplies.hasValue() ? this.#supplies.value() : []);
  readonly characteristicCategories = computed(() => this.#characteristics.hasValue() ? this.#characteristics.value() : []);
  readonly selectedCategoryId = signal('');
  readonly selectedCharacteristicValueId = signal('');
  readonly selectedCharacteristicValues = computed(() => this.characteristicCategories()
    .find((category) => category.id === this.selectedCategoryId())?.values ?? []);
  readonly loading = this.#supplies.isLoading;
  readonly loadError = computed(() => this.#supplies.error() ? 'Verifique a conexão com a API.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly supplyModel = signal<SupplyFormValue>({
    sku: '', name: '', unit: 'un', minimumQuantity: 0, unitCost: 0,
  });
  readonly categoryModel = signal<CategoryFormValue>({ name: '' });
  readonly characteristicValueModel = signal<CharacteristicValueFormValue>({ categoryId: '', value: '' });
  readonly movementModel = signal<MovementFormValue>({
    supplyId: '', type: 'PURCHASE', quantity: 1, direction: 'IN', note: '',
  });
  readonly supplyForm = form(this.supplyModel, (path) => {
    required(path.sku);
    maxLength(path.sku, 80);
    required(path.name);
    maxLength(path.name, 160);
    required(path.unit);
    maxLength(path.unit, 24);
    min(path.minimumQuantity, 0);
    min(path.unitCost, 0);
  });
  readonly movementForm = form(this.movementModel, (path) => {
    required(path.supplyId);
    required(path.type);
    min(path.quantity, 0.001);
    maxLength(path.note, 500);
  });
  readonly categoryForm = form(this.categoryModel, (path) => {
    required(path.name);
    maxLength(path.name, 80);
  });
  readonly characteristicValueForm = form(this.characteristicValueModel, (path) => {
    required(path.categoryId);
    required(path.value);
    maxLength(path.value, 80);
  });
  readonly movementType = computed(() => this.movementModel().type);

  createSupply(event: SubmitEvent): void {
    event.preventDefault();
    this.notice.set('');
    this.error.set('');
    void submit(this.supplyForm, {
      action: async () => {
        if (this.selectedCategoryId() && !this.selectedCharacteristicValueId()) {
          this.error.set('Selecione um valor para a característica escolhida.');
          return undefined;
        }
        this.#api.create('inventory/supplies', {
          ...this.supplyModel(),
          characteristicValueId: this.selectedCharacteristicValueId() || null,
        }).subscribe({
          next: () => {
            this.notice.set('Insumo cadastrado com sucesso.');
            this.supplyModel.set({ sku: '', name: '', unit: 'un', minimumQuantity: 0, unitCost: 0 });
            this.selectedCategoryId.set('');
            this.selectedCharacteristicValueId.set('');
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  createCharacteristicCategory(event: SubmitEvent): void {
    event.preventDefault();
    this.notice.set('');
    this.error.set('');
    void submit(this.categoryForm, {
      action: async () => {
        this.#api.create('inventory/supply-characteristics/categories', {
          name: this.categoryModel().name.trim(),
        }).subscribe({
          next: () => {
            this.notice.set('Categoria cadastrada com sucesso.');
            this.categoryModel.set({ name: '' });
            this.#characteristics.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  createCharacteristicValue(event: SubmitEvent): void {
    event.preventDefault();
    this.notice.set('');
    this.error.set('');
    void submit(this.characteristicValueForm, {
      action: async () => {
        const value = this.characteristicValueModel();
        this.#api.create(`inventory/supply-characteristics/categories/${value.categoryId}/values`, {
          value: value.value.trim(),
        }).subscribe({
          next: () => {
            this.notice.set('Valor cadastrado com sucesso.');
            this.characteristicValueModel.set({ ...value, value: '' });
            this.#characteristics.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  selectSupplyCategory(event: Event): void {
    this.selectedCategoryId.set((event.target as HTMLSelectElement).value);
    this.selectedCharacteristicValueId.set('');
  }

  selectSupplyCharacteristicValue(event: Event): void {
    this.selectedCharacteristicValueId.set((event.target as HTMLSelectElement).value);
  }

  moveSupply(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.movementForm, {
      action: async () => {
        const value = this.movementModel();
        const direction = value.type === 'ADJUSTMENT' ? value.direction : null;
        this.#api.create(`inventory/supplies/${value.supplyId}/movements`, {
          type: value.type, quantity: value.quantity, direction, note: value.note.trim() || null,
        }).subscribe({
          next: () => {
            this.notice.set('Movimentação de estoque registrada.');
            this.movementModel.set({ ...value, quantity: 1, note: '' });
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
