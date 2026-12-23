import { Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { Company, CompanyContextService, CompanySegment } from '../../../core/company/company-context.service';

@Component({
  selector: 'app-companies-page',
  standalone: true,
  template: `
    <main class="page-content">
      <header class="page-heading">
        <div><p class="eyebrow">ADMINISTRAÇÃO</p><h1>Empresas</h1>
          <p class="muted">Configure cada operação e escolha o segmento que define seus módulos.</p></div>
      </header>
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>{{ editingCompanyId() ? 'Editar empresa' : 'Cadastrar empresa' }}</h2>
          <p>As empresas podem operar com fluxos diferentes na mesma conta de usuário.</p></div></div>
        <form class="inline-form company-form" (submit)="create($event)">
          <label>Nome da empresa<input [value]="name()" (input)="name.set(inputValue($event))"
            maxlength="160" required></label>
          <label>Segmento<select [value]="segment()" (change)="segment.set(segmentValue($event))">
            <option value="IMPRESSAO_3D">Impressão 3D</option>
            <option value="PERSONALIZADOS">Personalizados</option>
          </select></label>
          <button class="primary-button" type="submit" [disabled]="pending()">
            {{ pending() ? 'Salvando…' : editingCompanyId() ? 'Salvar alterações' : 'Cadastrar empresa' }}
          </button>
          @if (editingCompanyId()) {
            <button class="secondary-button" type="button" (click)="cancelEdit()">Cancelar</button>
          }
        </form>
      </section>
      <section class="panel data-panel">
        <div class="panel-heading"><div><h2>Empresas vinculadas</h2>
          <p>{{ companies().length }} empresa(s) disponíveis para esta conta</p></div></div>
        @if (companies().length) {
          <div class="table-wrap"><table>
            <thead><tr><th>Empresa</th><th>Segmento</th><th>Acesso</th><th></th></tr></thead>
            <tbody>@for (company of companies(); track company.id) {
              <tr><td><strong>{{ company.name }}</strong></td>
                <td>{{ segmentName(company.segment) }}</td>
                <td>{{ company.id === context.activeCompanyId() ? 'Ativa' : 'Disponível' }}</td>
                <td><button class="secondary-button" type="button" (click)="edit(company)">Editar</button></td></tr>
            }</tbody>
          </table></div>
        } @else {
          <div class="empty-state"><strong>Nenhuma empresa disponível</strong>
            <p>Cadastre uma empresa ou peça ao administrador para vincular seu usuário.</p></div>
        }
      </section>
    </main>
  `,
})
export class CompaniesPageComponent {
  readonly context = inject(CompanyContextService);
  readonly companies = this.context.companies;
  readonly name = signal('');
  readonly segment = signal<CompanySegment>('IMPRESSAO_3D');
  readonly pending = signal(false);
  readonly notice = signal('');
  readonly error = signal('');
  readonly editingCompanyId = signal<string | null>(null);

  create(event: SubmitEvent): void {
    event.preventDefault();
    const name = this.name().trim();
    if (!name || this.pending()) return;
    this.pending.set(true);
    this.notice.set('');
    this.error.set('');
    const editingId = this.editingCompanyId();
    const request = editingId
      ? this.context.update(editingId, { name, segment: this.segment(), active: true })
      : this.context.create({ name, segment: this.segment() });
    request.pipe(finalize(() => this.pending.set(false))).subscribe({
      next: (company) => {
        this.name.set('');
        this.editingCompanyId.set(null);
        this.notice.set(`Empresa “${company.name}” cadastrada com sucesso.`);
      },
      error: () => this.error.set('Não foi possível salvar a empresa. Verifique os dados e tente novamente.'),
    });
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  segmentValue(event: Event): CompanySegment {
    return (event.target as HTMLSelectElement).value as CompanySegment;
  }

  segmentName(segment: Company['segment']): string {
    return segment === 'PERSONALIZADOS' ? 'Personalizados' : 'Impressão 3D';
  }

  edit(company: Company): void {
    this.name.set(company.name);
    this.segment.set(company.segment);
    this.editingCompanyId.set(company.id);
    this.notice.set('');
    this.error.set('');
  }

  cancelEdit(): void {
    this.editingCompanyId.set(null);
    this.name.set('');
    this.segment.set('IMPRESSAO_3D');
  }
}
