import { httpResource } from '@angular/common/http';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MetricCardComponent } from '../../../shared/ui/metric-card/metric-card.component';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';
import { CompanyContextService } from '../../../core/company/company-context.service';

interface Product {
  id: string;
  active: boolean;
}

interface Spool {
  id: string;
  code: string;
  material: string;
  color: string;
  remainingGrams: number;
  minimumAlertGrams: number;
  alertRequired: boolean;
}

interface MarketplaceOrder {
  id: string;
  externalOrderId: string | null;
  source: string;
  status: string;
  customerName: string | null;
  grossAmount: number;
  createdAt: string;
  shippingDeadline: string | null;
}

interface ProductionOrder {
  id: string;
  orderNumber: string;
  status: string;
  dueAt: string | null;
  createdAt: string;
}

interface Printer {
  id: string;
  name: string;
  accumulatedPrintMinutes: number;
}

interface Supply {
  id: string;
  name: string;
  unit: string;
  quantity: number;
  minimumQuantity: number;
}

interface FinishedGoods {
  id: string;
  variationId: string;
  quantity: number;
  minimumQuantity: number;
  lowStock: boolean;
}

interface ProfitLoss {
  currency: string;
  income: number;
  expenses: number;
  net: number;
}

interface Metric {
  label: string;
  value: number | string;
  detail: string;
  icon: string;
  tone: string;
}

const activeProductionStatuses = new Set([
  'AWAITING_SLICING',
  'QUEUED',
  'PRINTING',
  'POST_PROCESSING',
  'PACKING',
  'READY_FOR_PICKUP',
]);

const activeOrderStatuses = new Set([
  'RECEIVED',
  'APPROVED',
  'IN_PRODUCTION',
  'READY_TO_SHIP',
]);

const orderStatusLabels: Record<string, string> = {
  RECEIVED: 'Recebido',
  APPROVED: 'Aprovado',
  IN_PRODUCTION: 'Em produção',
  READY_TO_SHIP: 'Pronto para envio',
  SHIPPED: 'Enviado',
  CANCELLED: 'Cancelado',
  REFUNDED: 'Reembolsado',
};

const productionStatusLabels: Record<string, string> = {
  AWAITING_SLICING: 'Aguardando fatiamento',
  QUEUED: 'Na fila',
  PRINTING: 'Imprimindo',
  POST_PROCESSING: 'Pós-processamento',
  PACKING: 'Embalando',
  READY_FOR_PICKUP: 'Pronto para coleta',
  SHIPPED: 'Enviado',
  CANCELLED: 'Cancelada',
};

function localDateParam(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [RouterLink, MetricCardComponent, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header
        title="Visão geral"
        [description]="companyContext.isPersonalized()
          ? 'Acompanhe pedidos, produção, estoque de produtos e resultados da empresa ativa.'
          : 'Acompanhe os principais indicadores e alertas da sua operação.'"
      />

      @if (hasErrors()) {
        <div class="alert error-message" role="alert">
          Não foi possível atualizar todos os dados. As informações disponíveis continuam exibidas.
        </div>
      }

      <div class="dashboard-toolbar">
        <span class="dashboard-period">Resumo financeiro de {{ currentMonth }}</span>
        <button class="secondary-button" type="button" (click)="refresh()">Atualizar dados</button>
      </div>

      <div class="metric-grid dashboard-metrics">
        @for (card of metrics(); track card.label) {
          <app-metric-card
            [label]="card.label"
            [value]="card.value"
            [detail]="card.detail"
            [icon]="card.icon"
            [tone]="card.tone"
          />
        }
      </div>

      <div class="dashboard-columns">
        <section class="panel dashboard-panel">
          <div class="panel-heading">
            <div>
              <h2>Fila de produção</h2>
              <p>Ordens em andamento e próximas etapas</p>
            </div>
            <a class="dashboard-link" routerLink="/production">Abrir produção →</a>
          </div>
          @if (productionQueue().length) {
            <div class="dashboard-list">
              @for (order of productionQueue(); track order.id) {
                <article class="dashboard-row">
                  <span class="dashboard-symbol violet">▥</span>
                  <span class="dashboard-row-main">
                    <strong>{{ order.orderNumber }}</strong>
                    <small>{{ order.dueAt ? 'Prazo: ' + formatDate(order.dueAt) : 'Prazo não definido' }}</small>
                  </span>
                  <span class="record-status">{{ productionLabel(order.status) }}</span>
                </article>
              }
            </div>
          } @else {
            <div class="dashboard-empty">Nenhuma ordem de produção ativa.</div>
          }
        </section>

        <section class="panel dashboard-panel">
          <div class="panel-heading">
            <div>
              <h2>Pedidos recentes</h2>
              <p>Últimos pedidos registrados</p>
            </div>
            <a class="dashboard-link" routerLink="/orders">Abrir pedidos →</a>
          </div>
          @if (recentOrders().length) {
            <div class="dashboard-list">
              @for (order of recentOrders(); track order.id) {
                <article class="dashboard-row">
                  <span class="dashboard-symbol orange">⇄</span>
                  <span class="dashboard-row-main">
                    <strong>{{ order.customerName || order.externalOrderId || 'Pedido direto' }}</strong>
                    <small>{{ order.source }} · {{ formatMoney(order.grossAmount) }} · {{ formatDate(order.createdAt) }}</small>
                  </span>
                  <span class="record-status">{{ orderLabel(order.status) }}</span>
                </article>
              }
            </div>
          } @else {
            <div class="dashboard-empty">Nenhum pedido registrado.</div>
          }
        </section>
      </div>

      <div class="dashboard-columns dashboard-columns-bottom">
        @if (companyContext.activeCompany()) {
        <section class="panel dashboard-panel">
          <div class="panel-heading">
            <div>
            <h2>{{ companyContext.isPersonalized() ? 'Produtos prontos que exigem atenção' : 'Estoque que exige atenção' }}</h2>
            <p>{{ companyContext.isPersonalized()
              ? 'Produtos acabados abaixo do nível mínimo'
              : 'Bobinas abaixo do mínimo e produtos acabados em nível baixo' }}</p>
          </div>
          <a class="dashboard-link" [routerLink]="companyContext.isPersonalized()
            ? '/inventory/finished-goods' : '/inventory/spools'">Ver estoque →</a>
          </div>
          @if (stockAlerts().length) {
            <div class="dashboard-list">
              @for (alert of stockAlerts(); track alert.id) {
                <article class="dashboard-row">
                  <span class="dashboard-symbol" [class.orange]="alert.kind === 'spool'" [class.blue]="alert.kind !== 'spool'">
                    {{ alert.kind === 'spool' ? '◉' : '▦' }}
                  </span>
                  <span class="dashboard-row-main">
                    <strong>{{ alert.title }}</strong>
                    <small>{{ alert.detail }}</small>
                  </span>
                  <span class="record-status alert-status">Baixo</span>
                </article>
              }
            </div>
          } @else {
            <div class="dashboard-empty">Nenhum alerta de estoque no momento.</div>
          }
          @if (supplyAlerts().length) {
            <div class="supply-alert-note">
              {{ supplyAlerts().length }} insumo(s) de embalagem também estão no mínimo ou abaixo.
              <a routerLink="/inventory/supplies">Ver insumos</a>
            </div>
          }
        </section>
        }

        @if (companyContext.isThreeD()) {
        <section class="panel dashboard-panel">
          <div class="panel-heading">
            <div>
              <h2>Capacidade da fábrica</h2>
              <p>Impressoras cadastradas e horas acumuladas</p>
            </div>
            <a class="dashboard-link" routerLink="/printers">Ver impressoras →</a>
          </div>
          @if (printers().length) {
            <div class="dashboard-list">
              @for (printer of printers(); track printer.id) {
                <article class="dashboard-row">
                  <span class="dashboard-symbol blue">▤</span>
                  <span class="dashboard-row-main">
                    <strong>{{ printer.name }}</strong>
                    <small>{{ formatHours(printer.accumulatedPrintMinutes) }} de impressão acumulada</small>
                  </span>
                </article>
              }
            </div>
          } @else {
            <div class="dashboard-empty">Nenhuma impressora cadastrada.</div>
          }
        </section>
        }
      </div>

      <section class="panel quick-panel">
        <div class="panel-heading">
          <div>
            <h2>Acesso rápido</h2>
            <p>Atalhos para os módulos do seu dia a dia</p>
          </div>
        </div>
        <div class="quick-grid">
          <a class="quick-link" routerLink="/catalog">
            <span class="quick-icon orange">▦</span>
            <span><strong>Catálogo</strong><small>Produtos e variações</small></span><b>→</b>
          </a>
          <a class="quick-link" routerLink="/pricing">
            <span class="quick-icon green">$</span>
            <span><strong>Precificação</strong><small>Simule custos e preço de venda</small></span><b>→</b>
          </a>
          @if (companyContext.isThreeD()) {
          <a class="quick-link" routerLink="/inventory/spools">
            <span class="quick-icon blue">◉</span>
            <span><strong>Bobinas</strong><small>Estoque e consumo</small></span><b>→</b>
          </a>
          <a class="quick-link" routerLink="/printers">
            <span class="quick-icon violet">▣</span>
            <span><strong>Impressoras</strong><small>Equipamentos e capacidade</small></span><b>→</b>
          </a>
          } @else if (companyContext.isPersonalized()) {
          <a class="quick-link" routerLink="/inventory/finished-goods">
            <span class="quick-icon blue">▣</span>
            <span><strong>Produtos prontos</strong><small>Estoque de itens acabados</small></span><b>→</b>
          </a>
          <a class="quick-link" routerLink="/orders">
            <span class="quick-icon orange">⇄</span>
            <span><strong>Pedidos</strong><small>Acompanhe os pedidos recebidos</small></span><b>→</b>
          </a>
          }
          <a class="quick-link" routerLink="/finance">
            <span class="quick-icon green">◈</span>
            <span><strong>Financeiro</strong><small>Entradas e resultados</small></span><b>→</b>
          </a>
          <a class="quick-link" routerLink="/channels">
            <span class="quick-icon violet">⌁</span>
            <span><strong>Canais de venda</strong><small>Marketplaces conectados</small></span><b>→</b>
          </a>
        </div>
      </section>
    </section>
  `,
})
export class DashboardPageComponent {
  readonly companyContext = inject(CompanyContextService);
  readonly #today = new Date();
  readonly #from = localDateParam(new Date(this.#today.getFullYear(), this.#today.getMonth(), 1));
  readonly #to = localDateParam(this.#today);
  readonly currentMonth = new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric' }).format(this.#today);

  readonly #products = httpResource<Product[]>(() => '/api/v1/products');
  readonly #spools = httpResource<Spool[]>(() =>
    this.companyContext.activeCompany()?.segment !== 'IMPRESSAO_3D'
      ? undefined
      : '/api/v1/inventory/spools',
  );
  readonly #orders = httpResource<MarketplaceOrder[]>(() => '/api/v1/orders');
  readonly #production = httpResource<ProductionOrder[]>(() => '/api/v1/production-orders');
  readonly #printers = httpResource<Printer[]>(() =>
    this.companyContext.activeCompany()?.segment !== 'IMPRESSAO_3D' ? undefined : '/api/v1/printers',
  );
  readonly #supplies = httpResource<Supply[]>(() => '/api/v1/inventory/supplies');
  readonly #finishedGoods = httpResource<FinishedGoods[]>(() => '/api/v1/inventory/finished-goods');
  readonly #profitLoss = httpResource<ProfitLoss[]>(
    () => `/api/v1/finance/profit-loss?from=${this.#from}&to=${this.#to}`,
  );

  readonly hasErrors = computed(() => [
    this.#products.error(),
    this.#spools.error(),
    this.#orders.error(),
    this.#production.error(),
    this.#printers.error(),
    this.#supplies.error(),
    this.#finishedGoods.error(),
    this.#profitLoss.error(),
  ].some(Boolean));

  readonly metrics = computed<Metric[]>(() => {
    if (!this.companyContext.activeCompany()) return [];
    const orders = this.#orders.value() ?? [];
    const production = this.#production.value() ?? [];
    const activeOrders = orders.filter((order) => activeOrderStatuses.has(order.status)).length;
    const activeProduction = production.filter((order) => activeProductionStatuses.has(order.status)).length;
    const spools = this.#spools.value() ?? [];
    const finishedGoods = this.#finishedGoods.value() ?? [];
    const printers = this.#printers.value() ?? [];
    const profitLoss = this.#profitLoss.value() ?? [];
    const monthlyNet = profitLoss.reduce((total, entry) => total + Number(entry.net ?? 0), 0);
    const lowStock = spools.filter((spool) => spool.alertRequired).length
      + finishedGoods.filter((stock) => stock.lowStock).length;
    const accumulatedMinutes = printers.reduce((total, printer) => total + printer.accumulatedPrintMinutes, 0);

    const metrics: Metric[] = [
      { label: 'Pedidos em andamento', value: this.countOrLoading(this.#orders, activeOrders), detail: 'Recebidos, aprovados, em produção ou prontos para envio', icon: '⇄', tone: 'orange' },
      { label: 'Ordens em produção', value: this.countOrLoading(this.#production, activeProduction), detail: 'Em todas as etapas ativas', icon: '▥', tone: 'violet' },
      { label: 'Resultado do mês', value: this.isLoading(this.#profitLoss) ? '…' : this.formatMoney(monthlyNet), detail: 'Receitas menos despesas', icon: '$', tone: monthlyNet >= 0 ? 'green' : 'orange' },
      { label: 'Produtos ativos', value: this.countOrLoading(this.#products, (this.#products.value() ?? []).filter((product) => product.active).length), detail: 'No catálogo', icon: '▦', tone: 'green' },
    ];
    if (this.companyContext.isPersonalized()) {
      metrics.splice(3, 0, {
        label: 'Produtos prontos em alerta',
        value: this.countOrLoading(this.#finishedGoods, finishedGoods.filter((stock) => stock.lowStock).length),
        detail: 'Abaixo do estoque mínimo',
        icon: '▣',
        tone: finishedGoods.some((stock) => stock.lowStock) ? 'orange' : 'green',
      });
      return metrics;
    }
    metrics.splice(3, 0,
      { label: 'Alertas de estoque', value: this.countOrLoading(this.#spools, lowStock), detail: 'Bobinas e produtos acabados', icon: '◉', tone: lowStock ? 'orange' : 'green' },
      { label: 'Impressoras', value: this.countOrLoading(this.#printers, printers.length), detail: `${this.formatHours(accumulatedMinutes)} acumuladas`, icon: '▤', tone: 'blue' },
    );
    return metrics;
  });

  readonly printers = computed(() => this.#printers.value() ?? []);
  readonly productionQueue = computed(() => (this.#production.value() ?? [])
    .filter((order) => activeProductionStatuses.has(order.status))
    .sort((left, right) => (left.dueAt ?? '9999').localeCompare(right.dueAt ?? '9999'))
    .slice(0, 5));

  readonly recentOrders = computed(() => (this.#orders.value() ?? [])
    .slice()
    .sort((left, right) => right.createdAt.localeCompare(left.createdAt))
    .slice(0, 5));

  readonly stockAlerts = computed(() => {
    const spoolAlerts = (this.#spools.value() ?? [])
      .filter((spool) => spool.alertRequired)
      .map((spool) => ({
        id: spool.id,
        kind: 'spool',
        title: `${spool.code} · ${spool.material}`,
        detail: `${spool.color} · ${this.formatGrams(spool.remainingGrams)} restantes (mínimo ${this.formatGrams(spool.minimumAlertGrams)})`,
      }));
    const finishedAlerts = (this.#finishedGoods.value() ?? [])
      .filter((stock) => stock.lowStock)
      .map((stock) => ({
        id: stock.id,
        kind: 'finished',
        title: `Produto ${stock.variationId.slice(0, 8)}`,
        detail: `${stock.quantity} unidade(s) disponíveis · mínimo ${stock.minimumQuantity}`,
      }));
    return [...spoolAlerts, ...finishedAlerts].slice(0, 6);
  });

  readonly supplyAlerts = computed(() => (this.#supplies.value() ?? [])
    .filter((supply) => Number(supply.quantity) <= Number(supply.minimumQuantity)));

  refresh(): void {
    this.#products.reload();
    this.#spools.reload();
    this.#orders.reload();
    this.#production.reload();
    this.#printers.reload();
    this.#supplies.reload();
    this.#finishedGoods.reload();
    this.#profitLoss.reload();
  }

  orderLabel(status: string): string {
    return orderStatusLabels[status] ?? status;
  }

  productionLabel(status: string): string {
    if (status === 'PRINTING' && this.companyContext.isPersonalized()) return 'Montando';
    return productionStatusLabels[status] ?? status;
  }

  formatMoney(amount: number): string {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL',
      maximumFractionDigits: 2,
    }).format(Number(amount) || 0);
  }

  formatDate(value: string): string {
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short' }).format(new Date(value));
  }

  formatGrams(value: number): string {
    return `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 0 }).format(value)} g`;
  }

  formatHours(minutes: number): string {
    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;
    return `${hours}h ${remainingMinutes}min`;
  }

  private countOrLoading<T>(
    resource: { value: () => T[] | undefined; isLoading: () => boolean },
    count: number,
  ): number | string {
    if (resource.value() !== undefined) return count;
    return resource.isLoading() ? '…' : '—';
  }

  private isLoading<T>(resource: { isLoading: () => boolean }): boolean {
    return resource.isLoading();
  }
}
