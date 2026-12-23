import { CurrencyPipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormField, form, max, min, required, submit } from '@angular/forms/signals';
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
  filamentGrams: number;
  filamentCostPerKg: number;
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

interface CustomizedSupplyInput {
  inventorySupplyId: string;
  name: string;
  quantity: number;
  unitCost: number;
}

interface CustomizedPricingInput {
  name: string;
  supplies: Array<{ name: string; quantity: number; unitCost: number }>;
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
            <label>Filamento cadastrado<select [value]="selectedSpoolId()" (change)="selectPricingSpool($event)">
              <option value="">Selecione uma bobina</option>
              @for (spool of spools(); track spool.id) {
                <option [value]="spool.id">
                  {{ spool.code }} · {{ spool.material }}{{ spool.color ? ' · ' + spool.color : '' }}
                  · {{ spool.purchaseCost | currency:spool.currency }} / {{ spool.initialGrams }} g
                </option>
              }
            </select></label>
            <label>Consumo de filamento (g)<input type="number" step="0.001" [formField]="pricingForm.filamentGrams"></label>
            <div class="pricing-cost-note">
              <span>Custo do filamento por kg</span>
              <strong>{{ selectedSpoolCostPerKg() | currency:'BRL' }}/kg</strong>
              <small>Calculado pelo preço e peso inicial da bobina selecionada.</small>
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
          <p class="inline-feedback">O custo por kg usa a bobina cadastrada; a potência é carregada da impressora.
            Salve os custos e taxas para reutilizá-los em outras simulações.</p>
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
                  <label>Insumo cadastrado<select [value]="supply.inventorySupplyId"
                    (change)="selectInventorySupply(index, $event)">
                    <option value="">Informar manualmente</option>
                    @for (option of supplies(); track option.id) {
                      <option [value]="option.id">{{ option.sku }} — {{ option.name }}
                        · {{ option.unitCost | currency:'BRL' }}/{{ option.unit }}</option>
                    }
                  </select></label>
                  <label>Material/serviço<input [value]="supply.name" maxlength="120"
                    (input)="setCustomSupply(index, 'name', $event)"></label>
                  <label>Quantidade utilizada<input type="number" min="0.001" step="0.001" [value]="supply.quantity"
                    (input)="setCustomSupply(index, 'quantity', $event)"></label>
                  <label>Custo unitário (R$)<input type="number" min="0" step="0.0001" [value]="supply.unitCost"
                    (input)="setCustomSupply(index, 'unitCost', $event)"></label>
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
          }
        </section>
      }
    </section>
  `,
})
export class PricingPageComponent {
  readonly #api = inject(ErpApiService);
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
  readonly selectedSpoolId = signal('');
  readonly selectedSpoolCostPerKg = computed(() => {
    const spool = this.spools().find((item) => item.id === this.selectedSpoolId());
    return !spool || spool.initialGrams <= 0 ? 0 : spool.purchaseCost * 1000 / spool.initialGrams;
  });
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
    supplies: [{ inventorySupplyId: '', name: '', quantity: 1, unitCost: 0 }],
    packagingCost: 0,
    otherCost: 0,
    commissionPercent: 0,
    fixedMarketplaceFee: 0,
    targetMarginPercent: 30,
  });
  readonly customPricingLoading = signal(false);
  readonly customPricingResult = signal<CustomizedPricingResult | null>(null);
  readonly pricingModel = signal<PricingFormValue>({
    filamentGrams: 100,
    filamentCostPerKg: 0,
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
    required(path.filamentGrams);
    required(path.filamentCostPerKg);
    required(path.packagingCost);
    required(path.otherCost);
    required(path.printMinutes);
    required(path.electricityRatePerKwh);
    required(path.machineCostPerHour);
    required(path.commissionPercent);
    required(path.fixedMarketplaceFee);
    required(path.targetMarginPercent);
    min(path.filamentGrams, 0);
    min(path.filamentCostPerKg, 0);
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
    if (!this.selectedSpoolId()) {
      this.error.set('Selecione uma bobina cadastrada para calcular o custo do filamento.');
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
          this.pricingResult.set(await firstValueFrom(this.#api.create<PricingFormValue, PricingResult>(
            'pricing/calculate', { ...this.pricingModel(), printerPowerWatts },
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

  selectPricingSpool(event: Event): void {
    this.selectedSpoolId.set((event.target as HTMLSelectElement).value);
    this.pricingModel.update((current) => ({ ...current, filamentCostPerKg: this.selectedSpoolCostPerKg() }));
    this.pricingResult.set(null);
    this.error.set('');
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
      supplies: [...current.supplies, { inventorySupplyId: '', name: '', quantity: 1, unitCost: 0 }],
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
      || this.customPricing().supplies.some((supply) => !supply.name.trim() || supply.quantity <= 0)) {
      this.error.set('Informe o nome do personalizado e cada insumo com quantidade válida.');
      return;
    }
    const request: CustomizedPricingInput = {
      ...this.customPricing(),
      supplies: this.customPricing().supplies.map(({ name, quantity, unitCost }) => ({ name, quantity, unitCost })),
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
