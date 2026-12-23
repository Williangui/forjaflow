import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { finalize, switchMap } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { ProductFormComponent, ProductFormValue } from '../components/product-form.component';
import { ProductOption, VariationFormComponent, VariationFormValue } from '../components/variation-form.component';
import { ResourcePageComponent } from '../../resources/resource-page.component';
import { CompanyContextService } from '../../../core/company/company-context.service';

interface ProductRecord extends ProductOption {
  variations: Array<{ id: string; sku: string; name: string }>;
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

@Component({
  selector: 'app-catalog-page',
  standalone: true,
  imports: [ProductFormComponent, ResourcePageComponent, VariationFormComponent],
  template: `
    <app-resource-page title="Catálogo"
      description="Produtos e variações cadastrados para produção."
      apiPath="products" [reloadKey]="reloadKey()">
      @if (notice()) { <div resource-feedback class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div resource-feedback class="alert error-message" role="alert">{{ error() }}</div> }
      <app-product-form resource-actions [resetKey]="formResetKey()" (submitted)="create($event)" />
      <app-variation-form resource-actions [products]="products()" [resetKey]="formResetKey()"
        (submitted)="createVariation($event)" />
      @if (companyContext.isThreeD()) {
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
      }
    </app-resource-page>
  `,
})
export class CatalogPageComponent {
  readonly #api = inject(ErpApiService);
  readonly companyContext = inject(CompanyContextService);
  readonly reloadKey = signal(0);
  readonly formResetKey = signal(0);
  readonly #productResource = httpResource<ProductRecord[]>(() => {
    this.reloadKey();
    return '/api/v1/products';
  });
  readonly products = computed(() => this.#productResource.hasValue() ? this.#productResource.value() : []);
  readonly variations = computed(() => this.products().flatMap((product) => product.variations));
  readonly notice = signal('');
  readonly error = signal('');
  readonly selectedVariation = signal('');
  readonly selectedFile = signal<File | null>(null);
  readonly packagingCost = signal(5);
  readonly slicingLoading = signal(false);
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
    this.#api.create(`products/${value.productId}/variations`, { name: value.name }).subscribe({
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
