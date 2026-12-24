import { CurrencyPipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormField, form, max, min, required, submit } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { finalize, firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { CompanyContextService } from '../../../core/company/company-context.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface PrinterOption {
  id: string;
  name: string;
  averagePowerWatts: number | null;
}

interface SpoolOption {
  id: string;
  code: string;
  material: string;
  color: string | null;
  initialGrams: number;
  purchaseCost: number;
  currency: string;
}

interface SupplyOption {
  id: string;
  sku: string;
  name: string;
  unit: string;
  quantity: number;
  unitCost: number;
}

interface PricingFormValue {
  packagingCost: number;
  otherCost: number;
  printerPowerWatts: number;
  printMinutes: number;
  electricityRatePerKwh: number;
  machineCostPerHour: number;
  commissionPercent: number;
  fixedMarketplaceFee: number;
  targetMarginPercent: number;
}

type PricingSettings = Pick<PricingFormValue,
  'packagingCost' | 'otherCost' | 'electricityRatePerKwh' | 'machineCostPerHour'
  | 'commissionPercent' | 'fixedMarketplaceFee' | 'targetMarginPercent'>;

interface PricingResult {
  filamentCost: number;
  energyCost: number;
  machineCost: number;
  baseCost: number;
  suggestedPrice: number;
  marketplaceCommission: number;
  estimatedProfit: number;
}

interface PricingFilamentInput {
  spoolId: string;
  grams: number;
}

interface CustomizedSupplyInput {
  source: 'INVENTORY' | 'CUSTOM';
  inventorySupplyId: string;
  name: string;
  quantity: number;
  unitCost: number;
}

interface CustomizedPricingInput {
  name: string;
  supplies: Array<{
    inventorySupplyId?: string;
    name?: string;
    quantity: number;
    unitCost?: number;
  }>;
  packagingCost: number;
  otherCost: number;
  commissionPercent: number;
  fixedMarketplaceFee: number;
  targetMarginPercent: number;
}

interface CustomizedPricingResult {
  sku: string;
  baseCost: number;
  suppliesCost: number;
  commissionValue: number;
  suggestedPrice: number;
  estimatedProfit: number;
}

interface QuoteItemDraft {
  description: string;
  quantity: number;
  unitPrice: number;
  plannedPrintMinutes?: number | null;
}

interface CreatedQuote {
  id: string;
}

@Component({
  selector: 'app-pricing-page',
  standalone: true,
  imports: [CurrencyPipe, FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Precificação" [description]="companyContext.isPersonalized()
        ? 'Calcule o preço dos personalizados com insumos, custos e taxas.'
        : 'Simule o preço de venda considerando filamento, impressora, custos e margem.'" />
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      @if (companyContext.isThreeD()) {
        <section class="panel create-panel">
          <div class="panel-heading"><div><h2>Simular preço de venda</h2>
            <p>Considere consumo, custos, comissão do canal e margem desejada.</p></div></div>
          <form class="inline-form pricing-form" novalidate (submit)="calculatePrice($event)">
            <div class="order-items">
              <div class="order-items-heading"><strong>Filamentos utilizados</strong>
                <button class="secondary-button" type="button" (click)="addPricingFilament()">+ Adicionar filamento</button>
              </div>
              @for (filament of pricingFilaments(); track $index; let index = $index) {
                <div class="order-line">
                  <label>Filamento cadastrado<select [value]="filament.spoolId"
                    (change)="selectPricingSpool(index, $event)">
                    <option value="">Selecione uma bobina</option>
                    @for (spool of spools(); track spool.id) {
                      <option [value]="spool.id">
                        {{ spool.code }} · {{ spool.material }}{{ spool.color ? ' · ' + spool.color : '' }}
                        · {{ spool.purchaseCost | currency:spool.currency }} / {{ spool.initialGrams }} g
                      </option>
                    }
                  </select></label>
                  <label>Quantidade utilizada (g)<input type="number" min="0.001" step="0.001"
                    [value]="filament.grams" (input)="setPricingFilamentGrams(index, $event)"></label>
                  @if (filament.spoolId) {
                    <span class="pricing-cost-note">
                      <span>Custo calculado do filamento</span>
                      <strong>{{ spoolCostForGrams(filament.spoolId, filament.grams) | currency:'BRL' }}</strong>
                      <small>Custo obtido da bobina cadastrada.</small>
                    </span>
                  }
                  @if (pricingFilaments().length > 1) {
                    <button class="secondary-button remove-order-item" type="button"
                      (click)="removePricingFilament(index)">Remover</button>
                  }
                </div>
              }
            </div>
            <label>Embalagem (R$)<input type="number" step="0.01" [formField]="pricingForm.packagingCost"></label>
            <label>Outros custos (R$)<input type="number" step="0.01" [formField]="pricingForm.otherCost"></label>
            <label>Impressora<select [value]="selectedPrinterId()" (change)="selectPricingPrinter($event)">
              <option value="">Selecione um equipamento</option>
              @for (printer of printers(); track printer.id) {
                <option [value]="printer.id">{{ printer.name }}{{ printer.averagePowerWatts !== null
                  ? ' · ' + printer.averagePowerWatts + ' W médios'
                  : ' · consumo não cadastrado' }}</option>
              }
            </select></label>
            <label>Tempo de impressão (min)<input type="number" step="1" [formField]="pricingForm.printMinutes"></label>
            <label>Tarifa de energia (R$/kWh)<input type="number" step="0.01"
              [formField]="pricingForm.electricityRatePerKwh"></label>
            <label>Uso/depreciação da impressora (R$/h)<input type="number" step="0.01"
              [formField]="pricingForm.machineCostPerHour"></label>
            <label>Comissão (%)<input type="number" step="0.01" [formField]="pricingForm.commissionPercent"></label>
            <label>Taxa fixa (R$)<input type="number" step="0.01" [formField]="pricingForm.fixedMarketplaceFee"></label>
            <label>Margem desejada (%)<input type="number" step="0.01" [formField]="pricingForm.targetMarginPercent"></label>
            <button class="primary-button" type="submit" [disabled]="pricingLoading()">
              {{ pricingLoading() ? 'Calculando…' : 'Calcular preço' }}
            </button>
            <button class="secondary-button" type="button" [disabled]="pricingSettingsSaving()"
              (click)="savePricingSettings()">
              {{ pricingSettingsSaving() ? 'Salvando…' : 'Salvar valores como padrão' }}
            </button>
          </form>
          @if (pricingSettingsSaved()) { <p class="inline-feedback" role="status">Valores padrão do cálculo salvos.</p> }
          <p class="inline-feedback">O custo de cada filamento é calculado pela bobina cadastrada e pela quantidade informada;
            a potência é carregada da impressora. Salve os custos e taxas para reutilizá-los em outras simulações.</p>
          @if (pricingResult(); as result) {
            <div class="profit-grid">
              <article class="profit-card"><strong>Preço sugerido</strong>
                <span>Venda <b>{{ result.suggestedPrice | currency:'BRL' }}</b></span></article>
              <article class="profit-card"><strong>Composição</strong>
                <span>Filamento <b>{{ result.filamentCost | currency:'BRL' }}</b></span>
                <span>Energia <b>{{ result.energyCost | currency:'BRL' }}</b></span>
                <span>Uso da impressora <b>{{ result.machineCost | currency:'BRL' }}</b></span>
                <span>Custo base <b>{{ result.baseCost | currency:'BRL' }}</b></span></article>
              <article class="profit-card"><strong>Resultado estimado</strong>
                <span>Comissão <b>{{ result.marketplaceCommission | currency:'BRL' }}</b></span>
                <span>Lucro <b>{{ result.estimatedProfit | currency:'BRL' }}</b></span></article>
            </div>
            <div class="quote-pricing-actions">
              <button class="primary-button" type="button" (click)="startQuote('')">Iniciar novo orçamento</button>
              @if (quoteFormOpen()) {
                <button class="secondary-button" type="button" (click)="addPricingToQuote('')">
                  Adicionar ao orçamento em montagem ({{ quoteItems().length }} itens)
                </button>
              }
            </div>
          }
        </section>
      } @else if (companyContext.isPersonalized()) {
        <section class="panel create-panel">
          <div class="panel-heading"><div><h2>Simular preço de personalizado</h2>
            <p>Selecione insumos cadastrados ou informe um custo manual para cada componente.</p></div></div>
          <form class="inline-form pricing-form" (submit)="calculateCustomizedPrice($event)">
            <label>Nome do produto<input [value]="customPricing().name"
              (input)="setCustomName($event)" maxlength="200"></label>
            <div class="order-items">
              <div class="order-items-heading"><strong>Insumos e serviços</strong>
                <button class="secondary-button" type="button" (click)="addCustomSupply()">+ Adicionar insumo</button></div>
              @for (supply of customPricing().supplies; track $index; let index = $index) {
                <div class="order-line">
                  <label>Tipo de item<select [value]="supply.source"
                    (change)="setCustomSupplySource(index, $event)">
                    <option value="INVENTORY">Insumo cadastrado</option>
                    <option value="CUSTOM">Item avulso</option>
                  </select></label>
                  @if (supply.source === 'INVENTORY') {
                    <label>Insumo<select [value]="supply.inventorySupplyId"
                      (change)="selectInventorySupply(index, $event)">
                    <option value="">Selecione</option>
                    @for (option of supplies(); track option.id) {
                      <option [value]="option.id">{{ option.sku }} — {{ option.name }}
                        · {{ option.unitCost | currency:'BRL' }}/{{ option.unit }}</option>
                    }
                  </select></label>
                    @if (supply.inventorySupplyId) {
                      <span class="form-hint">Custo unitário do cadastro:
                        {{ supply.unitCost | currency:'BRL' }}</span>
                    }
                  } @else {
                    <label>Item avulso<input [value]="supply.name" maxlength="120"
                      (input)="setCustomSupply(index, 'name', $event)"></label>
                    <label>Custo unitário (R$)<input type="number" min="0" step="0.0001" [value]="supply.unitCost"
                      (input)="setCustomSupply(index, 'unitCost', $event)"></label>
                  }
                  <label>Quantidade utilizada<input type="number" min="0.001" step="0.001" [value]="supply.quantity"
                    (input)="setCustomSupply(index, 'quantity', $event)"></label>
                  @if (customPricing().supplies.length > 1) {
                    <button class="secondary-button remove-order-item" type="button"
                      (click)="removeCustomSupply(index)">Remover</button>
                  }
                </div>
              }
            </div>
            <label>Embalagem (R$)<input type="number" min="0" step="0.01"
              [value]="customPricing().packagingCost" (input)="setCustomPricing('packagingCost', $event)"></label>
            <label>Outros custos (R$)<input type="number" min="0" step="0.01"
              [value]="customPricing().otherCost" (input)="setCustomPricing('otherCost', $event)"></label>
            <label>Comissão (%)<input type="number" min="0" max="100" step="0.01"
              [value]="customPricing().commissionPercent" (input)="setCustomPricing('commissionPercent', $event)"></label>
            <label>Taxa fixa (R$)<input type="number" min="0" step="0.01"
              [value]="customPricing().fixedMarketplaceFee" (input)="setCustomPricing('fixedMarketplaceFee', $event)"></label>
            <label>Margem desejada (%)<input type="number" min="0" max="99.99" step="0.01"
              [value]="customPricing().targetMarginPercent" (input)="setCustomPricing('targetMarginPercent', $event)"></label>
            <button class="primary-button" type="submit" [disabled]="customPricingLoading()">
              {{ customPricingLoading() ? 'Calculando…' : 'Calcular preço' }}
            </button>
          </form>
          @if (customPricingResult(); as result) {
            <div class="profit-grid">
              <article class="profit-card"><strong>Preço sugerido</strong>
                <span>Venda <b>{{ result.suggestedPrice | currency:'BRL' }}</b></span></article>
              <article class="profit-card"><strong>Composição</strong>
                <span>Insumos <b>{{ result.suppliesCost | currency:'BRL' }}</b></span>
                <span>Custo base <b>{{ result.baseCost | currency:'BRL' }}</b></span>
                <span>Comissão <b>{{ result.commissionValue | currency:'BRL' }}</b></span></article>
              <article class="profit-card"><strong>Resultado estimado</strong>
                <span>Lucro <b>{{ result.estimatedProfit | currency:'BRL' }}</b></span></article>
            </div>
            <div class="quote-pricing-actions">
              <button class="primary-button" type="button" (click)="startQuote(customPricing().name)">
                Iniciar novo orçamento
              </button>
              @if (quoteFormOpen()) {
                <button class="secondary-button" type="button" (click)="addPricingToQuote(customPricing().name)">
                  Adicionar ao orçamento em montagem ({{ quoteItems().length }} itens)
                </button>
              }
            </div>
          }
        </section>
      }
      @if (quoteFormOpen()) {
        <section class="panel create-panel quote-create-panel">
          <div class="panel-heading"><div><h2>Gerar orçamento</h2>
            <p>Orçamento em montagem com {{ quoteItems().length }} itens. O prazo e a validade usam os padrões desta empresa.</p></div>
            <button class="secondary-button" type="button" (click)="quoteFormOpen.set(false)">Cancelar</button>
          </div>
          <form class="inline-form quote-form" (submit)="createQuote($event)">
            <label>Cliente<input [value]="quoteCustomerName()" (input)="quoteCustomerName.set(inputValue($event))"
              maxlength="200" required></label>
            <label>Telefone / WhatsApp<input [value]="quoteCustomerPhone()" (input)="quoteCustomerPhone.set(inputValue($event))"
              maxlength="40"></label>
            <label>Prazo de entrega (dias após aprovação)<input type="number" min="1" max="365" step="1"
              [value]="quoteDeliveryDays()" (input)="quoteDeliveryDays.set(numberValue($event))" required></label>
            <div class="order-items">
              <div class="order-items-heading"><strong>Itens do orçamento</strong>
                <button class="secondary-button" type="button" (click)="addQuoteItem()">+ Adicionar item</button>
              </div>
              @for (item of quoteItems(); track $index; let index = $index) {
                <div class="order-line quote-item-line">
                  <label>Descrição<input [value]="item.description" maxlength="200"
                    (input)="setQuoteItem(index, 'description', $event)"></label>
                  <label>Quantidade<input type="number" min="1" step="1" [value]="item.quantity"
                    (input)="setQuoteItem(index, 'quantity', $event)"></label>
                  <label>Preço unitário (R$)<input type="number" min="0" step="0.01" [value]="item.unitPrice"
                    (input)="setQuoteItem(index, 'unitPrice', $event)"></label>
                  @if (quoteItems().length > 1) {
                    <button class="secondary-button remove-order-item" type="button" (click)="removeQuoteItem(index)">
                      Remover</button>
                  }
                </div>
              }
            </div>
            <button class="primary-button" type="submit" [disabled]="quoteSaving()">
              {{ quoteSaving() ? 'Gerando…' : 'Gerar e salvar orçamento' }}
            </button>
          </form>
        </section>
      }
    </section>
  `,
})
export class PricingPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #router = inject(Router);
  readonly companyContext = inject(CompanyContextService);
  readonly #printerResource = httpResource<PrinterOption[]>(() =>
    this.companyContext.isThreeD() ? '/api/v1/printers' : undefined,
  );
  readonly #spoolResource = httpResource<SpoolOption[]>(() =>
    this.companyContext.isThreeD() ? '/api/v1/inventory/spools' : undefined,
  );
  readonly #supplyResource = httpResource<SupplyOption[]>(() =>
    this.companyContext.isPersonalized() ? '/api/v1/inventory/supplies' : undefined,
  );
  readonly printers = computed(() => this.#printerResource.hasValue() ? this.#printerResource.value() : []);
  readonly spools = computed(() => this.#spoolResource.hasValue() ? this.#spoolResource.value() : []);
  readonly supplies = computed(() => this.#supplyResource.hasValue() ? this.#supplyResource.value() : []);
  readonly selectedPrinterId = signal('');
  readonly pricingFilaments = signal<PricingFilamentInput[]>([{ spoolId: '', grams: 100 }]);
  readonly error = signal('');
  readonly pricingLoading = signal(false);
  readonly pricingSettingsSaving = signal(false);
  readonly pricingSettingsSaved = signal(false);
  readonly pricingResult = signal<PricingResult | null>(null);
  readonly customPricing = signal<{
    name: string;
    supplies: CustomizedSupplyInput[];
    packagingCost: number;
    otherCost: number;
    commissionPercent: number;
    fixedMarketplaceFee: number;
    targetMarginPercent: number;
  }>({
    name: '',
    supplies: [{ source: 'INVENTORY', inventorySupplyId: '', name: '', quantity: 1, unitCost: 0 }],
    packagingCost: 0,
    otherCost: 0,
    commissionPercent: 0,
    fixedMarketplaceFee: 0,
    targetMarginPercent: 30,
  });
  readonly customPricingLoading = signal(false);
  readonly customPricingResult = signal<CustomizedPricingResult | null>(null);
  readonly quoteFormOpen = signal(false);
  readonly quoteSaving = signal(false);
  readonly quoteCustomerName = signal('');
  readonly quoteCustomerPhone = signal('');
  readonly quoteDeliveryDays = signal(7);
  readonly quoteItems = signal<QuoteItemDraft[]>([]);
  readonly pricingModel = signal<PricingFormValue>({
    packagingCost: 5,
    otherCost: 0,
    printerPowerWatts: 0,
    printMinutes: 0,
    electricityRatePerKwh: 0,
    machineCostPerHour: 0,
    commissionPercent: 10,
    fixedMarketplaceFee: 2,
    targetMarginPercent: 20,
  });
  readonly pricingForm = form(this.pricingModel, (path) => {
    required(path.packagingCost);
    required(path.otherCost);
    required(path.printMinutes);
    required(path.electricityRatePerKwh);
    required(path.machineCostPerHour);
    required(path.commissionPercent);
    required(path.fixedMarketplaceFee);
    required(path.targetMarginPercent);
    min(path.packagingCost, 0);
    min(path.otherCost, 0);
    min(path.printMinutes, 0.001);
    min(path.electricityRatePerKwh, 0.001);
    min(path.machineCostPerHour, 0.001);
    min(path.commissionPercent, 0);
    max(path.commissionPercent, 100);
    min(path.fixedMarketplaceFee, 0);
    min(path.targetMarginPercent, 0);
    max(path.targetMarginPercent, 99.99);
  });

  constructor() {
    effect(() => {
      if (!this.companyContext.isThreeD()) return;
      this.#api.get<PricingSettings>('pricing/settings').subscribe({
        next: (settings) => this.pricingModel.update((current) => ({ ...current, ...settings })),
        error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
      });
    });
  }

  savePricingSettings(): void {
    const model = this.pricingModel();
    const settings: PricingSettings = {
      packagingCost: model.packagingCost,
      otherCost: model.otherCost,
      electricityRatePerKwh: model.electricityRatePerKwh,
      machineCostPerHour: model.machineCostPerHour,
      commissionPercent: model.commissionPercent,
      fixedMarketplaceFee: model.fixedMarketplaceFee,
      targetMarginPercent: model.targetMarginPercent,
    };
    this.pricingSettingsSaving.set(true);
    this.pricingSettingsSaved.set(false);
    this.#api.update<PricingSettings, PricingSettings>('pricing/settings', settings).pipe(
      finalize(() => this.pricingSettingsSaving.set(false)),
    ).subscribe({
      next: (saved) => {
        this.pricingModel.update((current) => ({ ...current, ...saved }));
        this.pricingSettingsSaved.set(true);
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  calculatePrice(event: SubmitEvent): void {
    event.preventDefault();
    if (this.pricingFilaments().some((filament) => !filament.spoolId || filament.grams <= 0)) {
      this.error.set('Selecione uma bobina cadastrada e informe a quantidade utilizada para cada filamento.');
      return;
    }
    const printerPowerWatts = this.printers().find((item) => item.id === this.selectedPrinterId())?.averagePowerWatts;
    if (!printerPowerWatts || printerPowerWatts <= 0) {
      this.error.set('Selecione uma impressora e cadastre seu consumo médio em Produção → Impressoras.');
      return;
    }
    void submit(this.pricingForm, {
      action: async () => {
        this.error.set('');
        this.pricingLoading.set(true);
        try {
          this.pricingResult.set(await firstValueFrom(this.#api.create<
            PricingFormValue & { filaments: PricingFilamentInput[] }, PricingResult
          >(
            'pricing/calculate', {
              ...this.pricingModel(),
              printerPowerWatts,
              filaments: this.pricingFilaments().map(({ spoolId, grams }) => ({ spoolId, grams })),
            },
          )));
        } catch (error) {
          if (error instanceof HttpErrorResponse) this.error.set(apiError(error));
          else throw error;
        } finally {
          this.pricingLoading.set(false);
        }
        return undefined;
      },
    });
  }

  selectPricingPrinter(event: Event): void {
    this.selectedPrinterId.set((event.target as HTMLSelectElement).value);
    this.pricingResult.set(null);
    this.error.set('');
  }

  selectPricingSpool(index: number, event: Event): void {
    const spoolId = (event.target as HTMLSelectElement).value;
    this.pricingFilaments.update((current) => current.map((filament, filamentIndex) =>
      filamentIndex === index ? { ...filament, spoolId } : filament));
    this.pricingResult.set(null);
    this.error.set('');
  }

  addPricingFilament(): void {
    this.pricingFilaments.update((current) => [...current, { spoolId: '', grams: 1 }]);
  }

  removePricingFilament(index: number): void {
    this.pricingFilaments.update((current) => current.length > 1
      ? current.filter((_, filamentIndex) => filamentIndex !== index) : current);
    this.pricingResult.set(null);
  }

  setPricingFilamentGrams(index: number, event: Event): void {
    const value = (event.target as HTMLInputElement).valueAsNumber;
    this.pricingFilaments.update((current) => current.map((filament, filamentIndex) =>
      filamentIndex === index
        ? { ...filament, grams: Number.isFinite(value) && value >= 0 ? value : 0 }
        : filament));
    this.pricingResult.set(null);
  }

  spoolCostForGrams(spoolId: string, grams: number): number {
    const spool = this.spools().find((item) => item.id === spoolId);
    return !spool || spool.initialGrams <= 0 ? 0 : grams * spool.purchaseCost / spool.initialGrams;
  }

  startQuote(description: string): void {
    const unitPrice = this.companyContext.isThreeD()
      ? this.pricingResult()?.suggestedPrice
      : this.customPricingResult()?.suggestedPrice;
    if (unitPrice === undefined) return;
    if (this.quoteFormOpen() && !window.confirm('Iniciar outro orçamento e descartar o orçamento em montagem?')) return;
    this.quoteCustomerName.set('');
    this.quoteCustomerPhone.set('');
    this.quoteDeliveryDays.set(this.companyContext.activeCompany()?.defaultDeliveryDays ?? 7);
    this.quoteItems.set([this.pricedQuoteItem(description, unitPrice)]);
    this.quoteFormOpen.set(true);
  }

  addPricingToQuote(description: string): void {
    if (!this.quoteFormOpen()) return;
    const unitPrice = this.companyContext.isThreeD()
      ? this.pricingResult()?.suggestedPrice
      : this.customPricingResult()?.suggestedPrice;
    if (unitPrice === undefined) return;
    this.quoteItems.update((items) => [...items, this.pricedQuoteItem(description, unitPrice)]);
  }

  addQuoteItem(): void {
    this.quoteItems.update((items) => [...items, { description: '', quantity: 1, unitPrice: 0 }]);
  }

  removeQuoteItem(index: number): void {
    this.quoteItems.update((items) => items.length > 1
      ? items.filter((_, itemIndex) => itemIndex !== index) : items);
  }

  setQuoteItem(index: number, field: keyof QuoteItemDraft, event: Event): void {
    const target = event.target as HTMLInputElement;
    this.quoteItems.update((items) => items.map((item, itemIndex) => itemIndex !== index ? item : {
      ...item,
      [field]: field === 'description' ? target.value : Math.max(0, target.valueAsNumber || 0),
    }));
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  createQuote(event: SubmitEvent): void {
    event.preventDefault();
    const customerName = this.quoteCustomerName().trim();
    const items = this.quoteItems();
    if (!customerName || items.some((item) => !item.description.trim()
      || !Number.isInteger(item.quantity) || item.quantity < 1 || item.unitPrice < 0)) {
      this.error.set('Informe o cliente e a descrição, quantidade e preço válidos para cada item.');
      return;
    }
    this.error.set('');
    this.quoteSaving.set(true);
    this.#api.create<
      { customerName: string; customerPhone: string | null; deliveryDays: number; items: QuoteItemDraft[] }, CreatedQuote
    >('quotes', {
      customerName,
      customerPhone: this.quoteCustomerPhone().trim() || null,
      deliveryDays: this.quoteDeliveryDays(),
      items: items.map((item) => ({ ...item, description: item.description.trim() })),
    }).pipe(finalize(() => this.quoteSaving.set(false))).subscribe({
      next: () => {
        this.quoteFormOpen.set(false);
        this.quoteItems.set([]);
        void this.#router.navigateByUrl('/quotes');
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  private pricedQuoteItem(description: string, unitPrice: number): QuoteItemDraft {
    const plannedPrintMinutes = Math.ceil(this.pricingModel().printMinutes);
    return {
      description,
      quantity: 1,
      unitPrice,
      plannedPrintMinutes: this.companyContext.isThreeD() && plannedPrintMinutes > 0
        ? plannedPrintMinutes : null,
    };
  }

  numberValue(event: Event): number {
    const value = Number((event.target as HTMLInputElement).value);
    return Number.isInteger(value) && value >= 1 && value <= 365 ? value : 1;
  }

  selectInventorySupply(index: number, event: Event): void {
    const id = (event.target as HTMLSelectElement).value;
    const selected = this.supplies().find((supply) => supply.id === id);
    this.customPricing.update((current) => ({
      ...current,
      supplies: current.supplies.map((supply, supplyIndex) => supplyIndex !== index ? supply : {
        ...supply,
        inventorySupplyId: selected?.id ?? '',
        name: selected?.name ?? '',
        unitCost: selected?.unitCost ?? 0,
      }),
    }));
    this.customPricingResult.set(null);
  }

  setCustomSupplySource(index: number, event: Event): void {
    const source = (event.target as HTMLSelectElement).value as CustomizedSupplyInput['source'];
    this.customPricing.update((current) => ({
      ...current,
      supplies: current.supplies.map((supply, supplyIndex) => supplyIndex !== index ? supply : {
        source, inventorySupplyId: '', name: '', quantity: supply.quantity, unitCost: 0,
      }),
    }));
    this.customPricingResult.set(null);
  }

  setCustomPricing(
    field: 'packagingCost' | 'otherCost' | 'commissionPercent' | 'fixedMarketplaceFee' | 'targetMarginPercent',
    event: Event,
  ): void {
    const value = (event.target as HTMLInputElement).valueAsNumber;
    this.customPricing.update((current) => ({
      ...current, [field]: Number.isFinite(value) && value >= 0 ? value : 0,
    }));
    this.customPricingResult.set(null);
  }

  setCustomName(event: Event): void {
    this.customPricing.update((current) => ({ ...current, name: (event.target as HTMLInputElement).value }));
    this.customPricingResult.set(null);
  }

  setCustomSupply(
    index: number,
    field: 'name' | 'quantity' | 'unitCost',
    event: Event,
  ): void {
    const target = event.target as HTMLInputElement;
    this.customPricing.update((current) => ({
      ...current,
      supplies: current.supplies.map((supply, supplyIndex) => supplyIndex !== index ? supply : {
        ...supply,
        [field]: field === 'name'
          ? target.value
          : Number.isFinite(target.valueAsNumber) && target.valueAsNumber >= 0
            ? target.valueAsNumber : 0,
      }),
    }));
    this.customPricingResult.set(null);
  }

  addCustomSupply(): void {
    this.customPricing.update((current) => ({
      ...current,
      supplies: [...current.supplies, {
        source: 'INVENTORY', inventorySupplyId: '', name: '', quantity: 1, unitCost: 0,
      }],
    }));
  }

  removeCustomSupply(index: number): void {
    this.customPricing.update((current) => ({
      ...current,
      supplies: current.supplies.length > 1
        ? current.supplies.filter((_, supplyIndex) => supplyIndex !== index) : current.supplies,
    }));
  }

  calculateCustomizedPrice(event: SubmitEvent): void {
    event.preventDefault();
    this.error.set('');
    if (!this.customPricing().name.trim()
      || this.customPricing().supplies.some((supply) => supply.quantity <= 0
        || (supply.source === 'INVENTORY' && !supply.inventorySupplyId)
        || (supply.source === 'CUSTOM' && (!supply.name.trim() || supply.unitCost < 0)))) {
      this.error.set('Informe o nome, a quantidade e os dados de cada insumo ou item avulso.');
      return;
    }
    const request: CustomizedPricingInput = {
      ...this.customPricing(),
      supplies: this.customPricing().supplies.map((supply) => supply.source === 'INVENTORY'
        ? { inventorySupplyId: supply.inventorySupplyId, quantity: supply.quantity }
        : { name: supply.name, quantity: supply.quantity, unitCost: supply.unitCost }),
    };
    this.customPricingLoading.set(true);
    this.#api.create<CustomizedPricingInput, CustomizedPricingResult>(
      'pricing/personalizados/simulate', request,
    ).pipe(finalize(() => this.customPricingLoading.set(false))).subscribe({
      next: (result) => this.customPricingResult.set(result),
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
