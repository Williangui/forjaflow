import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { ProductFormComponent, ProductFormValue } from '../components/product-form.component';
import { ProductOption, VariationFormComponent, VariationFormValue } from '../components/variation-form.component';
import { ResourcePageComponent } from '../../resources/resource-page.component';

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
    </app-resource-page>
  `,
})
export class CatalogPageComponent {
  readonly #api = inject(ErpApiService);
  readonly reloadKey = signal(0);
  readonly formResetKey = signal(0);
  readonly #productResource = httpResource<ProductOption[]>(() => {
    this.reloadKey();
    return '/api/v1/products';
  });
  readonly products = computed(() => this.#productResource.hasValue() ? this.#productResource.value() : []);
  readonly notice = signal('');
  readonly error = signal('');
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

}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
