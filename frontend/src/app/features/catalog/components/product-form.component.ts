import { Component, effect, input, output, signal } from '@angular/core';
import { FormField, form, required, submit } from '@angular/forms/signals';

export interface ProductFormValue {
  sku: string;
  name: string;
}

@Component({
  selector: 'app-product-form',
  standalone: true,
  imports: [FormField],
  template: `
    <section class="panel create-panel">
      <div class="panel-heading"><div><h2>Novo produto</h2><p>Cadastre um item no catálogo.</p></div></div>
      <form class="inline-form" novalidate (submit)="submitForm($event)">
        <label>SKU<input [formField]="productForm.sku">
          @if (productForm.sku().touched() && productForm.sku().invalid()) {
            <small class="field-error">Informe um SKU.</small>
          }
        </label>
        <label>Nome do produto<input [formField]="productForm.name">
          @if (productForm.name().touched() && productForm.name().invalid()) {
            <small class="field-error">Informe o nome.</small>
          }
        </label>
        <button class="primary-button" type="submit">+ Cadastrar produto</button>
      </form>
    </section>
  `,
})
export class ProductFormComponent {
  readonly resetKey = input(0);
  readonly submitted = output<ProductFormValue>();
  readonly model = signal<ProductFormValue>({ sku: '', name: '' });
  readonly #resetEffect = effect(() => {
    this.resetKey();
    this.model.set({ sku: '', name: '' });
  });
  readonly productForm = form(this.model, (path) => {
    required(path.sku, { message: 'Informe o SKU.' });
    required(path.name, { message: 'Informe o nome do produto.' });
  });

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.productForm, {
      action: async () => {
        const value = this.model();
        this.submitted.emit({ sku: value.sku.trim(), name: value.name.trim() });
        return undefined;
      },
    });
  }
}
