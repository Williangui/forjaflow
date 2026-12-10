import { CurrencyPipe, DatePipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface FinanceEntry {
  id: string;
  type: string;
  category: string;
  description: string;
  amount: number;
  currency: string;
  occurredAt: string;
}

interface ProfitLoss {
  currency: string;
  income: number;
  expenses: number;
  net: number;
}

interface ChannelOption {
  id: string;
  displayName: string;
}

interface SettlementRecord {
  id: string;
  channelId: string;
  externalSettlementId: string;
  grossAmount: number;
  feesAmount: number;
  shippingAmount: number;
  refundsAmount: number;
  netAmount: number;
  paidAt: string | null;
}

interface EntryFormValue {
  type: string;
  category: string;
  description: string;
  amount: number;
  occurredAt: string;
}

interface SettlementFormValue {
  channelId: string;
  externalSettlementId: string;
  grossAmount: number;
  feesAmount: number;
  shippingAmount: number;
  refundsAmount: number;
  paidAt: string;
  notes: string;
}

function today(): string {
  return new Date().toISOString().slice(0, 10);
}

@Component({
  selector: 'app-finance-page',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Financeiro" description="Registre lançamentos e acompanhe a DRE simplificada por período." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Novo lançamento</h2>
          <p>Registre receitas e despesas da operação.</p></div></div>
        <form class="inline-form finance-form" novalidate (submit)="createEntry($event)">
          <label>Tipo<select [formField]="entryForm.type">
            <option value="INCOME">Receita</option><option value="EXPENSE">Despesa</option>
          </select></label>
          <label>Categoria<select [formField]="entryForm.category">
            <option value="SALE">Venda</option><option value="FILAMENT">Filamento</option>
            <option value="PACKAGING">Embalagem</option><option value="ENERGY">Energia</option>
            <option value="MAINTENANCE">Manutenção</option><option value="TAX">Imposto</option>
            <option value="FEE">Taxa</option><option value="REFUND">Reembolso</option>
            <option value="OTHER">Outro</option>
          </select></label>
          <label>Descrição<input [formField]="entryForm.description"></label>
          <label>Valor (R$)<input type="number" step="0.01" [formField]="entryForm.amount"></label>
          <label>Data e hora<input type="datetime-local" [formField]="entryForm.occurredAt"></label>
          <button class="primary-button" type="submit">+ Registrar lançamento</button>
        </form>
      </section>
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Registrar repasse</h2>
          <p>Concilie valores recebidos de um canal de venda.</p></div></div>
        <form class="inline-form settlement-form" novalidate (submit)="createSettlement($event)">
          <label>Canal<select [formField]="settlementForm.channelId">
            <option value="">Selecione</option>
            @for (channel of channels(); track channel.id) {
              <option [value]="channel.id">{{ channel.displayName }}</option>
            }
          </select></label>
          <label>ID do repasse<input [formField]="settlementForm.externalSettlementId"></label>
          <label>Valor bruto (R$)<input type="number" step="0.01" [formField]="settlementForm.grossAmount"></label>
          <label>Taxas (R$)<input type="number" step="0.01" [formField]="settlementForm.feesAmount"></label>
          <label>Frete (R$)<input type="number" step="0.01" [formField]="settlementForm.shippingAmount"></label>
          <label>Reembolsos (R$)<input type="number" step="0.01" [formField]="settlementForm.refundsAmount"></label>
          <label>Pago em<input type="datetime-local" [formField]="settlementForm.paidAt"></label>
          <label>Observação<input [formField]="settlementForm.notes"></label>
          <button class="primary-button" type="submit" [disabled]="saving()">
            {{ saving() ? 'Salvando…' : '+ Registrar repasse' }}
          </button>
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Repasses</h2><p>{{ settlements().length }} registros</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (settlementsLoading()) { <div class="empty-state"><span class="loader"></span><p>Carregando repasses…</p></div> }
        @else if (settlementsError()) { <div class="empty-state" role="alert"><p>Não foi possível carregar os repasses.</p></div> }
        @else if (!settlements().length) { <div class="empty-state"><p>Nenhum repasse registrado.</p></div> }
        @else {
          <div class="record-list">
            @for (settlement of settlements(); track settlement.id) {
              <article class="record-row">
                <span class="record-symbol">↔</span>
                <div class="record-main"><strong>{{ settlement.externalSettlementId }}</strong>
                  <small>{{ channelName(settlement.channelId) }} · Bruto {{ settlement.grossAmount | currency:'BRL' }} · Taxas {{ settlement.feesAmount | currency:'BRL' }}{{ settlement.paidAt ? ' · ' + (settlement.paidAt | date:'short') : '' }}</small></div>
                <span class="record-status">{{ settlement.netAmount | currency:'BRL' }}</span>
              </article>
            }
          </div>
        }
      </section>
      <section class="panel">
        <div class="panel-heading"><div><h2>Resultado por período</h2>
          <p>DRE resumida agrupada por moeda.</p></div></div>
        <div class="period-filter">
          <label>De<input type="date" [value]="from()" (change)="setDate('from', $event)"></label>
          <label>Até<input type="date" [value]="to()" (change)="setDate('to', $event)"></label>
          <button class="secondary-button" type="button" (click)="reload()">Consultar</button>
        </div>
        @if (profitLoss().length) {
          <div class="profit-grid">
            @for (result of profitLoss(); track result.currency) {
              <article class="profit-card">
                <strong>Resultado em {{ result.currency }}</strong>
                <span>Receitas <b>{{ result.income | currency:result.currency }}</b></span>
                <span>Despesas <b>{{ result.expenses | currency:result.currency }}</b></span>
                <span>Saldo <b>{{ result.net | currency:result.currency }}</b></span>
              </article>
            }
          </div>
        } @else if (profitError()) {
          <p class="inline-feedback" role="alert">{{ profitError() }}</p>
        } @else {
          <p class="inline-feedback">Nenhum lançamento no período selecionado.</p>
        }
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Lançamentos</h2><p>{{ entries().length }} registros</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando lançamentos…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Não foi possível carregar os lançamentos</strong><p>{{ loadError() }}</p></div> }
        @else if (!entries().length) { <div class="empty-state"><strong>Sem lançamentos</strong><p>Registre uma receita ou despesa acima.</p></div> }
        @else {
          <div class="record-list">
            @for (entry of entries(); track entry.id) {
              <article class="record-row">
                <span class="record-symbol">{{ entry.type === 'INCOME' ? '+' : '−' }}</span>
                <div class="record-main"><strong>{{ entry.description }}</strong>
                  <small>{{ entry.category }} · {{ entry.occurredAt | date:'short' }}</small></div>
                <span class="record-status">{{ entry.amount | currency:entry.currency }}</span>
              </article>
            }
          </div>
        }
      </section>
    </section>
  `,
})
export class FinancePageComponent {
  readonly #api = inject(ErpApiService);
  readonly from = signal(today());
  readonly to = signal(today());
  readonly #reloadKey = signal(0);
  readonly #entries = httpResource<FinanceEntry[]>(() => {
    this.#reloadKey();
    return `/api/v1/finance/entries?from=${this.from()}&to=${this.to()}`;
  });
  readonly #profitLoss = httpResource<ProfitLoss[]>(() => {
    this.#reloadKey();
    return `/api/v1/finance/profit-loss?from=${this.from()}&to=${this.to()}`;
  });
  readonly #settlements = httpResource<SettlementRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/finance/settlements';
  });
  readonly #channels = httpResource<ChannelOption[]>(() => '/api/v1/channels');
  readonly entries = computed(() => this.#entries.hasValue() ? this.#entries.value() : []);
  readonly profitLoss = computed(() => this.#profitLoss.hasValue() ? this.#profitLoss.value() : []);
  readonly settlements = computed(() => this.#settlements.hasValue() ? this.#settlements.value() : []);
  readonly channels = computed(() => this.#channels.hasValue() ? this.#channels.value() : []);
  readonly loading = this.#entries.isLoading;
  readonly settlementsLoading = this.#settlements.isLoading;
  readonly settlementsError = computed(() => this.#settlements.error());
  readonly loadError = computed(() => this.#entries.error() ? 'Verifique o período e a conexão com a API.' : '');
  readonly profitError = computed(() => this.#profitLoss.error() ? 'Não foi possível calcular a DRE para este período.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly saving = signal(false);
  readonly model = signal<EntryFormValue>({
    type: 'EXPENSE', category: 'OTHER', description: '', amount: 0,
    occurredAt: `${today()}T12:00`,
  });
  readonly entryForm = form(this.model, (path) => {
    required(path.type);
    required(path.category);
    required(path.description);
    maxLength(path.description, 240);
    min(path.amount, 0);
    required(path.occurredAt);
  });
  readonly settlementModel = signal<SettlementFormValue>({
    channelId: '', externalSettlementId: '', grossAmount: 0, feesAmount: 0,
    shippingAmount: 0, refundsAmount: 0, paidAt: '', notes: '',
  });
  readonly settlementForm = form(this.settlementModel, (path) => {
    required(path.channelId);
    required(path.externalSettlementId);
    maxLength(path.externalSettlementId, 160);
    maxLength(path.notes, 500);
    min(path.grossAmount, 0);
    min(path.feesAmount, 0);
    min(path.shippingAmount, 0);
    min(path.refundsAmount, 0);
  });

  createEntry(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.entryForm, {
      action: async () => {
        const value = this.model();
        this.#api.create('finance/entries', {
          ...value,
          description: value.description.trim(),
          currency: 'BRL',
          occurredAt: new Date(value.occurredAt).toISOString(),
        }).subscribe({
          next: () => {
            this.notice.set('Lançamento financeiro registrado.');
            this.model.set({ ...value, description: '', amount: 0 });
            this.reload();
          },
          error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
        });
        return undefined;
      },
    });
  }

  createSettlement(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.settlementForm, {
      action: async () => {
        const value = this.settlementModel();
        this.saving.set(true);
        this.error.set('');
        try {
          await firstValueFrom(this.#api.create('finance/settlements', {
            ...value,
            externalSettlementId: value.externalSettlementId.trim(),
            paidAt: value.paidAt ? new Date(value.paidAt).toISOString() : null,
            notes: value.notes.trim() || null,
            orderIds: [],
          }));
          this.notice.set('Repasse registrado.');
          this.settlementModel.set({
            channelId: '', externalSettlementId: '', grossAmount: 0, feesAmount: 0,
            shippingAmount: 0, refundsAmount: 0, paidAt: '', notes: '',
          });
          this.reload();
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

  channelName(channelId: string): string {
    return this.channels().find((channel) => channel.id === channelId)?.displayName ?? channelId;
  }

  setDate(field: 'from' | 'to', event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (field === 'from') this.from.set(value);
    else this.to.set(value);
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
