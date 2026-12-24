import { Component, computed, effect, input, output, signal } from '@angular/core';
import { FormField, form, min, required, submit } from '@angular/forms/signals';

export interface SpoolFormValue {
  brand: string;
  material: string;
  color: string;
  initialGrams: number;
  minimumAlertGrams: number;
  purchaseCost: number;
}

@Component({
  selector: 'app-spool-form',
  standalone: true,
  imports: [FormField],
  template: `
    <section class="panel create-panel">
      <div class="panel-heading"><div>
        <h2>{{ editing() ? 'Editar bobina' : 'Adicionar bobina' }}</h2>
        <p>{{ editing()
          ? 'Corrija os dados cadastrados. Ao corrigir o peso inicial, o saldo é ajustado preservando o consumo registrado.'
          : 'Registre a bobina e o valor total da compra; valores acima de zero também entram como despesa de filamento no Financeiro.' }}</p>
      </div></div>
      <form class="inline-form spool-form" novalidate (submit)="submitForm($event)">
        @if (editing()) {
          <label>Código<input [value]="initialValue()?.code ?? ''" readonly></label>
        } @else {
          <div class="spool-code-note"><span>SKU automático</span><small>O código será gerado ao cadastrar a bobina.</small></div>
        }
        <label>Marca<input [formField]="spoolForm.brand">
          @if (spoolForm.brand().touched() && spoolForm.brand().invalid()) { <small class="field-error">Informe a marca.</small> }
        </label>
        <label>Material<select [formField]="spoolForm.material">
          <option>PLA</option><option>PETG</option><option>ABS</option><option>TPU</option><option>ASA</option>
        </select></label>
        <label>Cor<input [formField]="spoolForm.color">
          @if (spoolForm.color().touched() && spoolForm.color().invalid()) { <small class="field-error">Informe a cor.</small> }
        </label>
        <label>Peso inicial (g)<input type="number" [formField]="spoolForm.initialGrams">
          @if (spoolForm.initialGrams().touched() && spoolForm.initialGrams().invalid()) { <small class="field-error">Informe um peso maior que zero.</small> }
        </label>
        <label>Alerta mínimo (g)<input type="number" [formField]="spoolForm.minimumAlertGrams">
          @if (spoolForm.minimumAlertGrams().touched() && spoolForm.minimumAlertGrams().invalid()) { <small class="field-error">O alerta mínimo não pode ser negativo.</small> }
        </label>
        <label>Custo (R$)<input type="number" step="0.01" [formField]="spoolForm.purchaseCost">
          @if (spoolForm.purchaseCost().touched() && spoolForm.purchaseCost().invalid()) { <small class="field-error">O custo não pode ser negativo.</small> }
        </label>
        @if (editing()) {
          <div class="form-actions">
            <button class="primary-button" type="submit" [disabled]="saving()">
              {{ saving() ? 'Salvando…' : 'Salvar alterações' }}
            </button>
            <button class="secondary-button" type="button" (click)="cancelled.emit()">Cancelar</button>
          </div>
        } @else {
          <button class="primary-button" type="submit" [disabled]="saving()">
            {{ saving() ? 'Salvando…' : '+ Adicionar bobina' }}
          </button>
        }
      </form>
    </section>
  `,
})
export class SpoolFormComponent {
  readonly resetKey = input(0);
  readonly initialValue = input<(SpoolFormValue & { code: string }) | null>(null);
  readonly saving = input(false);
  readonly submitted = output<SpoolFormValue>();
  readonly cancelled = output<void>();
  readonly editing = computed(() => this.initialValue() !== null);
  readonly model = signal<SpoolFormValue>({
    brand: '', material: 'PLA', color: '', initialGrams: 1000,
    minimumAlertGrams: 100, purchaseCost: 0,
  });
  readonly #resetEffect = effect(() => {
    this.resetKey();
    const initialValue = this.initialValue();
    this.model.set(initialValue ? {
      brand: initialValue.brand,
      material: initialValue.material,
      color: initialValue.color,
      initialGrams: initialValue.initialGrams,
      minimumAlertGrams: initialValue.minimumAlertGrams,
      purchaseCost: initialValue.purchaseCost,
    } : {
      brand: '', material: 'PLA', color: '', initialGrams: 1000,
      minimumAlertGrams: 100, purchaseCost: 0,
    });
  });
  readonly spoolForm = form(this.model, (path) => {
    required(path.brand, { message: 'Informe a marca.' });
    required(path.material, { message: 'Informe o material.' });
    required(path.color, { message: 'Informe a cor.' });
    min(path.initialGrams, 1, { message: 'O peso inicial deve ser maior que zero.' });
    min(path.minimumAlertGrams, 0, { message: 'O alerta mínimo não pode ser negativo.' });
    min(path.purchaseCost, 0, { message: 'O custo não pode ser negativo.' });
  });

  submitForm(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.spoolForm, {
      action: async () => {
        const value = this.model();
        this.submitted.emit({
          ...value,
          brand: value.brand.trim(),
          color: value.color.trim(),
        });
        return undefined;
      },
    });
  }
}
