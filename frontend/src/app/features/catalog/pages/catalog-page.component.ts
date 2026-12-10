import { CurrencyPipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, max, min, required, submit } from '@angular/forms/signals';
import { finalize, switchMap } from 'rxjs';
import { firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { ProductFormComponent, ProductFormValue } from '../components/product-form.component';
import { ProductOption, VariationFormComponent, VariationFormValue } from '../components/variation-form.component';
import { ResourcePageComponent } from '../../resources/resource-page.component';

interface ProductRecord extends ProductOption {
  variations: Array<{ id: string; sku: string; name: string }>;
}

interface PrinterOption {
  id: string;
  name: string;
  model: string | null;
  averagePowerWatts: number | null;
}

interface SpoolOption {
  id: string;
  code: string;
  brand: string | null;
  material: string;
  color: string | null;
  initialGrams: number;
  purchaseCost: number;
  currency: string;
}

interface UploadedAsset {
  id: string;
  storageKey: string;
}

interface SlicingMetadata {
  filamentGrams: number;
  estimatedPrintMinutes: number | null;
  filaments: Array<{ slotNumber: number; material: string; color: string | null; grams: number }>;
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

@Component({
  selector: 'app-catalog-page',
  standalone: true,
  imports: [CurrencyPipe, FormField, ProductFormComponent, ResourcePageComponent, VariationFormComponent],
  template: `
    <app-resource-page title="Catálogo"
      description="Produtos e variações cadastrados para produção."
      apiPath="products" [reloadKey]="reloadKey()">
      @if (notice()) { <div resource-feedback class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div resource-feedback class="alert error-message" role="alert">{{ error() }}</div> }
      <app-product-form resource-actions [resetKey]="formResetKey()" (submitted)="create($event)" />
      <app-variation-form resource-actions [products]="products()" [resetKey]="formResetKey()"
        (submitted)="createVariation($event)" />
      <section resource-actions class="panel create-panel">
        <div class="panel-heading"><div><h2>Importar projeto 3MF</h2>
          <p>Extraia consumo por material e tempo estimado para uma variação.</p></div></div>
        <form class="inline-form slicing-form" (submit)="inspectSlicing($event)">
          <label>Variação<select [value]="selectedVariation()" (change)="selectVariation($event)">
            <option value="">Selecione</option>
            @for (variation of variations(); track variation.id) {
              <option [value]="variation.id">{{ variation.sku }} — {{ variation.name }}</option>
            }
          </select></label>
          <label>Projeto 3MF<input type="file" accept=".3mf" (change)="selectFile($event)"></label>
          <label>Custo de embalagem (R$)<input type="number" min="0" step="0.01"
            [value]="packagingCost()" (input)="setPackagingCost($event)"></label>
          <button class="primary-button" type="submit" [disabled]="slicingLoading()">
            {{ slicingLoading() ? 'Analisando…' : 'Analisar e salvar' }}
          </button>
        </form>
      </section>
      <section resource-actions class="panel create-panel">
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
          <label>Tempo de impressão (min)<input type="number" step="1" [formField]="pricingForm.printMinutes">
            @if (pricingForm.printMinutes().touched() && pricingForm.printMinutes().invalid()) {
              <small class="field-error">Informe o tempo de impressão.</small>
            }
          </label>
          <label>Tarifa de energia (R$/kWh)<input type="number" step="0.01"
            [formField]="pricingForm.electricityRatePerKwh">
            @if (pricingForm.electricityRatePerKwh().touched() && pricingForm.electricityRatePerKwh().invalid()) {
              <small class="field-error">Informe a tarifa por kWh da sua conta de energia.</small>
            }
          </label>
          <label>Uso/depreciação da impressora (R$/h)<input type="number" step="0.01"
            [formField]="pricingForm.machineCostPerHour">
            @if (pricingForm.machineCostPerHour().touched() && pricingForm.machineCostPerHour().invalid()) {
              <small class="field-error">Informe o custo por hora de uso da impressora.</small>
            }
          </label>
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
        @if (pricingSettingsSaved()) {
          <p class="inline-feedback" role="status">Valores padrão do cálculo salvos.</p>
        }
        <p class="inline-feedback">
          O custo por kg é calculado automaticamente a partir da bobina cadastrada.
          A potência média é carregada do cadastro da impressora. Energia estimada = potência média ×
          tempo de impressão × tarifa por kWh ÷ 60.000.
          O custo de uso da máquina é rateado pelo tempo de impressão.
          Cadastre ou corrija a potência média em Produção → Impressoras.
          Salve embalagem, outros custos, tarifa, custo por hora, comissão, taxa fixa e margem para reutilizá-los.
        </p>
        @if (pricingResult(); as result) {
          <div class="profit-grid">
            <article class="profit-card"><strong>Preço sugerido</strong><span>Venda <b>{{ result.suggestedPrice | currency:'BRL' }}</b></span></article>
            <article class="profit-card"><strong>Composição</strong><span>Filamento <b>{{ result.filamentCost | currency:'BRL' }}</b></span>
              <span>Energia <b>{{ result.energyCost | currency:'BRL' }}</b></span>
              <span>Uso da impressora <b>{{ result.machineCost | currency:'BRL' }}</b></span>
              <span>Custo base <b>{{ result.baseCost | currency:'BRL' }}</b></span></article>
            <article class="profit-card"><strong>Resultado estimado</strong>
              <span>Comissão <b>{{ result.marketplaceCommission | currency:'BRL' }}</b></span>
              <span>Lucro <b>{{ result.estimatedProfit | currency:'BRL' }}</b></span></article>
          </div>
        }
      </section>
    </app-resource-page>
  `,
})
export class CatalogPageComponent {
  readonly #api = inject(ErpApiService);
  readonly reloadKey = signal(0);
  readonly formResetKey = signal(0);
  readonly #productResource = httpResource<ProductRecord[]>(() => {
    this.reloadKey();
    return '/api/v1/products';
  });
  readonly #printerResource = httpResource<PrinterOption[]>(() => '/api/v1/printers');
  readonly #spoolResource = httpResource<SpoolOption[]>(() => '/api/v1/inventory/spools');
  readonly products = computed(() => this.#productResource.hasValue() ? this.#productResource.value() : []);
  readonly printers = computed(() => this.#printerResource.hasValue() ? this.#printerResource.value() : []);
  readonly spools = computed(() => this.#spoolResource.hasValue() ? this.#spoolResource.value() : []);
  readonly selectedPrinterId = signal('');
  readonly selectedSpoolId = signal('');
  readonly selectedSpoolCostPerKg = computed(() => {
    const spool = this.spools().find((item) => item.id === this.selectedSpoolId());
    if (!spool || spool.initialGrams <= 0) return 0;
    return spool.purchaseCost * 1000 / spool.initialGrams;
  });
  readonly variations = computed(() => this.products().flatMap((product) => product.variations));
  readonly notice = signal('');
  readonly error = signal('');
  readonly selectedVariation = signal('');
  readonly selectedFile = signal<File | null>(null);
  readonly packagingCost = signal(5);
  readonly slicingLoading = signal(false);
  readonly pricingLoading = signal(false);
  readonly pricingSettingsSaving = signal(false);
  readonly pricingSettingsSaved = signal(false);
  readonly pricingResult = signal<PricingResult | null>(null);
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
    this.#api.get<PricingSettings>('pricing/settings').subscribe({
      next: (settings) => {
        this.pricingModel.update((current) => ({ ...current, ...settings }));
        this.packagingCost.set(settings.packagingCost);
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  create(value: ProductFormValue): void {
    this.notice.set('');
    this.error.set('');
    this.#api.create('products', value).subscribe({
      next: () => {
        this.notice.set('Produto cadastrado com sucesso.');
        this.formResetKey.update((key) => key + 1);
        this.reloadKey.update((key) => key + 1);
      },
      error: () => this.error.set('Não foi possível cadastrar o produto. Confira os dados e tente novamente.'),
    });
  }

  createVariation(value: VariationFormValue): void {
    this.notice.set('');
    this.error.set('');
    this.#api.create(`products/${value.productId}/variations`, { sku: value.sku, name: value.name }).subscribe({
      next: () => {
        this.notice.set('Variação cadastrada com sucesso.');
        this.reloadKey.update((key) => key + 1);
      },
      error: (error: HttpErrorResponse) => this.error.set(apiError(error)),
    });
  }

  selectVariation(event: Event): void {
    this.selectedVariation.set((event.target as HTMLSelectElement).value);
  }

  selectFile(event: Event): void {
    this.selectedFile.set((event.target as HTMLInputElement).files?.item(0) ?? null);
  }

  setPackagingCost(event: Event): void {
    const value = (event.target as HTMLInputElement).valueAsNumber;
    this.packagingCost.set(Number.isFinite(value) && value >= 0 ? value : 0);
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
        this.packagingCost.set(saved.packagingCost);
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
    const printer = this.printers().find((item) => item.id === this.selectedPrinterId());
    const printerPowerWatts = printer?.averagePowerWatts;
    if (printerPowerWatts === undefined || printerPowerWatts === null || printerPowerWatts <= 0) {
      this.error.set('Selecione uma impressora e cadastre seu consumo médio em Produção → Impressoras.');
      return;
    }
    void submit(this.pricingForm, {
      action: async () => {
        this.error.set('');
        this.pricingLoading.set(true);
        try {
          const result = await firstValueFrom(this.#api.create<PricingFormValue, PricingResult>(
            'pricing/calculate', {
              ...this.pricingModel(),
              printerPowerWatts,
            },
          ));
          this.pricingResult.set(result);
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
    this.pricingModel.update((current) => ({
      ...current,
      filamentCostPerKg: this.selectedSpoolCostPerKg(),
    }));
    this.pricingResult.set(null);
    this.error.set('');
  }

  inspectSlicing(event: SubmitEvent): void {
    event.preventDefault();
    const file = this.selectedFile();
    const variationId = this.selectedVariation();
    if (!file || !file.name.toLowerCase().endsWith('.3mf') || !variationId) {
      this.error.set('Selecione uma variação e um arquivo .3mf válido.');
      return;
    }

    this.notice.set('');
    this.error.set('');
    this.slicingLoading.set(true);
    const formData = new FormData();
    formData.append('file', file);
    formData.append('type', 'SLICING_PROJECT');
    this.#api.upload<UploadedAsset>('files', formData).pipe(
      switchMap((asset) => this.#api.get<SlicingMetadata>(`files/${asset.id}/slicing-metadata`)
        .pipe(switchMap((metadata) => {
          if (metadata.filamentGrams <= 0 || !metadata.estimatedPrintMinutes) {
            throw new Error('O projeto não contém peso e tempo suficientes para cadastrar o fatiamento.');
          }
          return this.#api.update(`products/variations/${variationId}/slicing`, {
            slicingFileKey: asset.storageKey,
            filamentGrams: metadata.filamentGrams,
            estimatedPrintMinutes: metadata.estimatedPrintMinutes,
            packagingCost: this.packagingCost(),
            filaments: metadata.filaments,
          });
        }))),
      finalize(() => this.slicingLoading.set(false)),
    ).subscribe({
      next: () => {
        this.notice.set('Projeto analisado e especificação de fatiamento salva.');
        this.selectedFile.set(null);
        this.reloadKey.update((key) => key + 1);
      },
      error: (error: HttpErrorResponse | Error) => this.error.set(
        error instanceof HttpErrorResponse ? apiError(error) : error.message),
    });
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
