import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

interface QuoteItem {
  id: string;
  description: string;
  quantity: number;
  unitPrice: number;
  total: number;
  variationId: string | null;
}

interface QuoteRecord {
  id: string;
  quoteNumber: string;
  status: 'PENDING' | 'CONVERTED';
  customerName: string;
  customerPhone: string | null;
  createdDate: string;
  deliveryDeadline: string;
  deliveryDays: number;
  validUntil: string;
  companyName: string;
  items: QuoteItem[];
  total: number;
}

interface ProductOption {
  active: boolean;
  variations?: Array<{ id: string; sku: string; name: string; active: boolean }>;
}

@Component({
  selector: 'app-quotes-page',
  standalone: true,
  imports: [CurrencyPipe, DatePipe],
  template: `
    <main class="page-content">
      <header class="page-heading">
        <div><p class="eyebrow">COMERCIAL</p><h1>Orçamentos</h1>
          <p class="muted">Consulte, baixe os relatórios e converta propostas aprovadas em pedidos.</p></div>
        <button class="secondary-button" type="button" (click)="load()">Atualizar</button>
      </header>
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      @if (loading()) {
        <section class="panel empty-state"><span class="loader"></span><p>Carregando orçamentos…</p></section>
      } @else if (!quotes().length) {
        <section class="panel empty-state"><strong>Nenhum orçamento cadastrado</strong>
          <p>Após calcular um preço, escolha “Gerar orçamento” para criar a primeira proposta.</p></section>
      } @else {
        <section class="quote-list">
          @for (quote of quotes(); track quote.id) {
            <article class="panel quote-card">
              <div class="quote-card-heading">
                <div><span class="quote-number">ORÇAMENTO {{ quote.quoteNumber }}</span>
                  <h2>{{ quote.customerName }}</h2>
                  <small>{{ quote.customerPhone || 'Telefone não informado' }} · Criado em
                    {{ quote.createdDate | date:'dd/MM/yyyy':'UTC' }}</small></div>
                <span class="admin-status" [class.status-active]="quote.status === 'CONVERTED'">
                  <i></i>{{ quote.status === 'CONVERTED' ? 'Convertido em pedido' : 'Aguardando aprovação' }}
                </span>
              </div>
              <div class="quote-summary">
                <span>{{ quote.items.length }} {{ quote.items.length === 1 ? 'item' : 'itens' }}</span>
                <span>Entrega: {{ quote.deliveryDays }} dias após aprovação</span>
                <span>Válido até {{ quote.validUntil | date:'dd/MM/yyyy':'UTC' }}</span>
                <strong>{{ quote.total | currency:'BRL' }}</strong>
              </div>
              @if (quote.status === 'PENDING') {
                <div class="quote-items-map">
                  <strong>Vincule cada item a uma variação do catálogo para habilitar a conversão</strong>
                  @for (item of quote.items; track item.id) {
                    <label class="quote-mapping-row">
                      <span>{{ item.description }} · {{ item.quantity }} × {{ item.unitPrice | currency:'BRL' }}</span>
                      <select [value]="mappingFor(quote.id, item)" (change)="setMapping(quote.id, item.id, $event)">
                        <option value="">Selecione uma variação</option>
                        @for (variation of variations(); track variation.id) {
                          <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
                        }
                      </select>
                    </label>
                  }
                </div>
              }
              <div class="quote-actions">
                <button class="secondary-button" type="button" [disabled]="reportLoading() === quote.id"
                  (click)="downloadReport(quote)">
                  {{ reportLoading() === quote.id ? 'Preparando relatório…' : 'Baixar relatório PDF' }}
                </button>
                @if (quote.status === 'PENDING') {
                  <button class="primary-button" type="button"
                    [disabled]="converting() === quote.id || !hasAllMappings(quote)"
                    (click)="convert(quote)">
                    {{ converting() === quote.id ? 'Convertendo…' : 'Converter em pedido' }}
                  </button>
                }
              </div>
            </article>
          }
        </section>
      }
    </main>
  `,
})
export class QuotesPageComponent implements OnInit {
  readonly #http = inject(HttpClient);
  readonly quotes = signal<QuoteRecord[]>([]);
  readonly variations = signal<Array<{ id: string; sku: string; name: string }>>([]);
  readonly mappings = signal<Record<string, string>>({});
  readonly loading = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly reportLoading = signal<string | null>(null);
  readonly converting = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
    void this.loadVariations();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.#http.get<QuoteRecord[]>('/api/v1/quotes').subscribe({
      next: (quotes) => {
        this.quotes.set(quotes);
        const defaults = Object.fromEntries(quotes.flatMap((quote) => quote.items
          .flatMap((item) => item.variationId
            ? [[this.mappingKey(quote.id, item.id), item.variationId]]
            : [])));
        this.mappings.set(defaults);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(this.errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  async loadVariations(): Promise<void> {
    try {
      const products = await firstValueFrom(this.#http.get<ProductOption[]>('/api/v1/products'));
      this.variations.set(products.filter((product) => product.active)
        .flatMap((product) => (product.variations ?? []).filter((variation) => variation.active)));
    } catch (error: unknown) {
      this.error.set(this.errorMessage(error));
    }
  }

  mappingFor(quoteId: string, item: QuoteItem): string {
    return this.mappings()[this.mappingKey(quoteId, item.id)] ?? '';
  }

  setMapping(quoteId: string, itemId: string, event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    const key = this.mappingKey(quoteId, itemId);
    this.mappings.update((current) => ({ ...current, [key]: value }));
  }

  hasAllMappings(quote: QuoteRecord): boolean {
    return quote.items.length > 0 && quote.items.every((item) => !!this.mappings()[this.mappingKey(quote.id, item.id)]);
  }

  async downloadReport(quote: QuoteRecord): Promise<void> {
    this.reportLoading.set(quote.id);
    this.error.set('');
    try {
      const blob = await firstValueFrom(this.#http.get(`/api/v1/quotes/${quote.id}/report`, { responseType: 'blob' }));
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `Orcamento-${quote.quoteNumber}.pdf`;
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (error: unknown) {
      this.error.set(this.errorMessage(error));
    } finally {
      this.reportLoading.set(null);
    }
  }

  async convert(quote: QuoteRecord): Promise<void> {
    if (!this.hasAllMappings(quote)) return;
    this.converting.set(quote.id);
    this.error.set('');
    try {
      await firstValueFrom(this.#http.post(`/api/v1/quotes/${quote.id}/convert`, {
        items: quote.items.map((item) => ({
          quoteItemId: item.id,
          variationId: this.mappings()[this.mappingKey(quote.id, item.id)],
        })),
      }));
      this.notice.set(`Orçamento ${quote.quoteNumber} convertido em pedido.`);
      this.load();
    } catch (error: unknown) {
      this.error.set(this.errorMessage(error));
    } finally {
      this.converting.set(null);
    }
  }

  private mappingKey(quoteId: string, itemId: string): string {
    return `${quoteId}:${itemId}`;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') return error.error.detail;
    return 'Não foi possível concluir a operação. Verifique a conexão e tente novamente.';
  }
}
