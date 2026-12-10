import { DatePipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, min, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';
import { SpoolFormComponent, SpoolFormValue } from '../components/spool-form.component';

interface SpoolRecord {
  id: string;
  code: string;
  brand: string | null;
  material: string;
  color: string | null;
  initialGrams: number;
  remainingGrams: number;
  minimumAlertGrams: number;
  purchaseCost: number;
  alertRequired: boolean;
}

interface SpoolMovement {
  id: string;
  type: string;
  grams: number;
  direction: string;
  note: string | null;
  createdAt: string;
}

interface MovementFormValue {
  spoolId: string;
  type: string;
  grams: number;
  direction: string;
  note: string;
}

const movementNames: Record<string, string> = {
  PURCHASE: 'Compra',
  CONSUMPTION: 'Consumo',
  LOSS: 'Perda',
  ADJUSTMENT: 'Ajuste',
  RETURN: 'Devolução',
};

@Component({
  selector: 'app-spools-page',
  standalone: true,
  imports: [DatePipe, FormField, PageHeaderComponent, SpoolFormComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Bobinas" description="Rastreie o saldo e o material de cada bobina." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <app-spool-form [resetKey]="formResetKey()" [initialValue]="spoolFormValue()" [saving]="spoolSaving()"
        (submitted)="saveSpool($event)" (cancelled)="cancelEdit()" />
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Movimentar bobina</h2>
          <p>Registre compras, consumo, perdas e ajustes de gramatura.</p></div></div>
        <form class="inline-form spool-movement-form" novalidate (submit)="registerMovement($event)">
          <label>Bobina<select [formField]="movementForm.spoolId">
            <option value="">Selecione</option>
            @for (spool of spools(); track spool.id) {
              <option [value]="spool.id">{{ spool.code }} · {{ spool.material }} · {{ spool.remainingGrams }} g</option>
            }
          </select></label>
          <label>Tipo<select [formField]="movementForm.type">
            <option value="PURCHASE">Compra</option><option value="CONSUMPTION">Consumo</option>
            <option value="LOSS">Perda</option><option value="RETURN">Devolução</option>
            <option value="ADJUSTMENT">Ajuste</option>
          </select></label>
          <label>Gramas<input type="number" step="0.001" [formField]="movementForm.grams"></label>
          @if (movementType() === 'ADJUSTMENT') {
            <label>Direção<select [formField]="movementForm.direction">
              <option value="IN">Entrada</option><option value="OUT">Saída</option>
            </select></label>
          }
          <label>Observação<input [formField]="movementForm.note"></label>
          <button class="primary-button" type="submit" [disabled]="saving()">
            {{ saving() ? 'Salvando…' : 'Registrar movimentação' }}
          </button>
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Estoque de bobinas</h2><p>{{ spools().length }} bobinas</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando estoque…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Não foi possível carregar as bobinas</strong><p>{{ loadError() }}</p></div> }
        @else if (!spools().length) { <div class="empty-state"><strong>Nenhuma bobina cadastrada</strong><p>Cadastre uma bobina para iniciar o controle.</p></div> }
        @else {
          <div class="record-list">
            @for (spool of spools(); track spool.id) {
              <article class="record-row">
                <span class="record-symbol">◉</span>
                <div class="record-main"><strong>{{ spool.code }} · {{ spool.material }}{{ spool.color ? ' · ' + spool.color : '' }}</strong>
                  <small>{{ spool.brand || 'Sem marca' }} · Saldo: {{ spool.remainingGrams }} / {{ spool.initialGrams }} g · Mínimo: {{ spool.minimumAlertGrams }} g</small></div>
                @if (spool.alertRequired) { <span class="record-status low-stock">Estoque baixo</span> }
                <div class="record-actions">
                  <button class="secondary-button" type="button" (click)="editSpool(spool)">Editar</button>
                  <button class="secondary-button" type="button" (click)="selectSpool(spool.id)">Histórico</button>
                </div>
              </article>
            }
          </div>
        }
      </section>
      @if (selectedSpool()) {
        <section class="panel records-panel">
          <div class="panel-heading"><div><h2>Movimentações</h2>
            <p>{{ selectedSpoolName() }}</p></div>
            <button class="secondary-button" type="button" (click)="clearSelection()">Fechar</button></div>
          @if (movementsLoading()) { <div class="empty-state"><span class="loader"></span><p>Carregando histórico…</p></div> }
          @else if (movementsError()) { <div class="empty-state" role="alert"><p>Não foi possível carregar o histórico.</p></div> }
          @else if (!movements().length) { <div class="empty-state"><p>Esta bobina ainda não tem movimentações.</p></div> }
          @else {
            <div class="record-list">
              @for (movement of movements(); track movement.id) {
                <article class="record-row">
                  <span class="record-symbol">{{ movement.direction === 'IN' ? '+' : '−' }}</span>
                  <div class="record-main"><strong>{{ movementNames[movement.type] ?? movement.type }} · {{ movement.grams }} g</strong>
                    <small>{{ movement.note || 'Sem observação' }} · {{ movement.createdAt | date:'short' }}</small></div>
                  <span class="record-status">{{ movement.direction === 'IN' ? 'Entrada' : 'Saída' }}</span>
                </article>
              }
            </div>
          }
        </section>
      }
    </section>
  `,
})
export class SpoolsPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #spools = httpResource<SpoolRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/inventory/spools';
  });
  readonly selectedSpool = signal('');
  readonly editingSpool = signal<SpoolRecord | null>(null);
  readonly spoolFormValue = computed(() => {
    const spool = this.editingSpool();
    return spool ? {
      code: spool.code,
      brand: spool.brand ?? '',
      material: spool.material,
      color: spool.color ?? '',
      initialGrams: spool.initialGrams,
      minimumAlertGrams: spool.minimumAlertGrams,
      purchaseCost: spool.purchaseCost,
    } : null;
  });
  readonly #movements = httpResource<SpoolMovement[]>(() => {
    const spoolId = this.selectedSpool();
    return spoolId ? `/api/v1/inventory/spools/${spoolId}/movements` : undefined;
  });
  readonly spools = computed(() => this.#spools.hasValue() ? this.#spools.value() : []);
  readonly movements = computed(() => this.#movements.hasValue() ? this.#movements.value() : []);
  readonly loading = this.#spools.isLoading;
  readonly movementsLoading = this.#movements.isLoading;
  readonly loadError = computed(() => this.#spools.error() ? 'Verifique a conexão com a API.' : '');
  readonly movementsError = computed(() => this.#movements.error());
  readonly formResetKey = signal(0);
  readonly spoolSaving = signal(false);
  readonly notice = signal('');
  readonly error = signal('');
  readonly saving = signal(false);
  readonly movementModel = signal<MovementFormValue>({
    spoolId: '', type: 'PURCHASE', grams: 1, direction: 'IN', note: '',
  });
  readonly movementForm = form(this.movementModel, (path) => {
    required(path.spoolId);
    required(path.type);
    min(path.grams, 0.001);
  });
  readonly movementType = computed(() => this.movementModel().type);
  readonly movementNames = movementNames;

  create(value: SpoolFormValue): void {
    this.notice.set('');
    this.error.set('');
    this.spoolSaving.set(true);
    this.#api.create('inventory/spools', value).subscribe({
      next: () => {
        this.notice.set('Bobina adicionada ao estoque.');
        this.formResetKey.update((key) => key + 1);
        this.spoolSaving.set(false);
        this.reload();
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(apiError(error));
        this.spoolSaving.set(false);
      },
    });
  }

  saveSpool(value: SpoolFormValue): void {
    const spool = this.editingSpool();
    if (!spool) {
      this.create(value);
      return;
    }

    this.notice.set('');
    this.error.set('');
    this.spoolSaving.set(true);
    this.#api.update(`inventory/spools/${spool.id}`, value).subscribe({
      next: () => {
        this.notice.set('Dados da bobina atualizados.');
        this.editingSpool.set(null);
        this.formResetKey.update((key) => key + 1);
        this.spoolSaving.set(false);
        this.reload();
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(apiError(error));
        this.spoolSaving.set(false);
      },
    });
  }

  editSpool(spool: SpoolRecord): void {
    this.editingSpool.set(spool);
    this.notice.set('');
    this.error.set('');
  }

  cancelEdit(): void {
    this.editingSpool.set(null);
    this.formResetKey.update((key) => key + 1);
  }

  registerMovement(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.movementForm, {
      action: async () => {
        const value = this.movementModel();
        this.saving.set(true);
        this.error.set('');
        try {
          await firstValueFrom(this.#api.create(
            `inventory/spools/${value.spoolId}/movements`,
            {
              type: value.type,
              grams: value.grams,
              direction: value.type === 'ADJUSTMENT' ? value.direction : null,
              note: value.note.trim() || null,
            },
          ));
          this.notice.set('Movimentação de bobina registrada.');
          this.movementModel.set({ ...value, grams: 1, note: '' });
          this.reload();
          if (this.selectedSpool() === value.spoolId) this.#movements.reload();
        } catch (error) {
          if (error instanceof HttpErrorResponse) this.error.set(apiError(error));
          else throw error;
        } finally {
          this.saving.set(false);
        }
        return undefined;
      },
    });
  }

  selectSpool(spoolId: string): void {
    this.selectedSpool.set(spoolId);
  }

  clearSelection(): void {
    this.selectedSpool.set('');
  }

  selectedSpoolName(): string {
    const spool = this.spools().find((item) => item.id === this.selectedSpool());
    return spool ? `${spool.code} · ${spool.material}` : '';
  }

  reload(): void {
    this.#reloadKey.update((key) => key + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
