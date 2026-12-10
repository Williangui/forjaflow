import { Component, input, output, signal } from '@angular/core';
import { FormField, form, maxLength, required, submit } from '@angular/forms/signals';

export interface ProductOption {
  id: string;
  sku: string;
  name: string;
}

export interface VariationFormValue {
  productId: string;
  sku: string;
  name: string;
}

@Component({
  selector: 'app-variation-form',
  standalone: true,
  imports: [FormField],
  template: `
    <section class="panel create-panel">
      <div class="panel-heading"><div><h2>Nova variação</h2>
        <p>Vincule uma apresentação comercial a um produto.</p></div></div>
      <form class="inline-form variation-form" novalidate (submit)="submitForm($event)">
        <label>Produto<select [formField]="variationForm.productId">
          <option value="">Selecione</option>
          @for (product of products(); track product.id) {
            <option [value]="product.id">{{ product.sku }} — {{ product.name }}</option>
          }
        </select></label>
        <label>SKU da variação<input [formField]="variationForm.sku"></label>
        <label>Nome<input [formField]="variationForm.name"></label>
        <button class="primary-button" type="submit">+ Adicionar variação</button>
      </form>
    </section>
  `,
})
export class VariationFormComponent {
  readonly products = input<ProductOption[]>([]);
  readonly resetKey = input(0);
  readonly submitted = output<VariationFormValue>();
  readonly model = signal<VariationFormValue>({ productId: '', sku: '', name: '' });
  readonly variationForm = form(this.model, (path) => {
    required(path.productId);
    required(path.sku);
    maxLength(path.sku, 80);
    required(path.name);
    maxLength(path.name, 200);
  });

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.variationForm, {
      action: async () => {
        const value = this.model();
        this.submitted.emit({ ...value, sku: value.sku.trim(), name: value.name.trim() });
        this.model.set({ ...value, sku: '', name: '' });
        return undefined;
      },
    });
  }
}
