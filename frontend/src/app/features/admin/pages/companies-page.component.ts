import { Component, inject, signal } from '@angular/core';
import { concatMap, finalize, of } from 'rxjs';
import { Company, CompanyContextService, CompanySegment, CompanySettings } from '../../../core/company/company-context.service';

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
        <div class="panel-heading admin-form-heading">
          <span class="admin-heading-icon company-heading-icon">E</span>
          <div><h2>{{ editingCompanyId() ? 'Editar empresa' : 'Cadastrar empresa' }}</h2>
            <p>Organize operações por segmento e compartilhe acessos com sua equipe.</p></div>
          <span class="admin-count">{{ companies().length }} {{ companies().length === 1 ? 'empresa' : 'empresas' }}</span>
        </div>
        <form class="inline-form company-form company-settings-form" (submit)="create($event)">
          <label>Nome da empresa<input [value]="name()" (input)="name.set(inputValue($event))" maxlength="160" required></label>
          <label>Segmento<select [value]="segment()" (change)="segment.set(segmentValue($event))">
            <option value="IMPRESSAO_3D">Impressão 3D</option><option value="PERSONALIZADOS">Personalizados</option>
          </select></label>
          <label>E-mail<input type="email" [value]="email()" (input)="email.set(inputValue($event))" maxlength="200"></label>
          <label>WhatsApp<input type="tel" [value]="whatsapp()" (input)="whatsapp.set(inputValue($event))" maxlength="40"></label>
          <label>Instagram<input [value]="instagram()" (input)="instagram.set(inputValue($event))" maxlength="120"
            placeholder="@suaempresa"></label>
          <label>Logo da empresa<input type="file" accept="image/png,image/jpeg"
            (change)="selectLogo($event)">
            <small>{{ selectedLogo()?.name ?? (logoConfigured() ? 'Logo configurada' : 'PNG ou JPG, até 5 MB') }}</small>
          </label>
          <label>Prazo máximo padrão de entrega (dias)<input type="number" min="1" max="365"
            [value]="defaultDeliveryDays()" (input)="defaultDeliveryDays.set(numberValue($event))"></label>
          <label>Validade padrão do orçamento (dias)<input type="number" min="1" max="365"
            [value]="quoteValidityDays()" (input)="quoteValidityDays.set(numberValue($event))"></label>
          <label class="company-payment-conditions">Condições de pagamento<textarea rows="4" maxlength="2000"
            [value]="paymentConditions()" (input)="paymentConditions.set(inputValue($event))"
            placeholder="Informe formas, prazos e condições de pagamento"></textarea></label>
          <button class="primary-button" type="submit" [disabled]="pending()">
            {{ pending() ? 'Salvando…' : editingCompanyId() ? 'Salvar alterações' : 'Cadastrar empresa' }}
          </button>
          @if (editingCompanyId()) {
            <button class="secondary-button" type="button" (click)="cancelEdit()">Cancelar</button>
          }
        </form>
      </section>
      <section class="panel data-panel">
        <div class="panel-heading admin-list-heading"><div><p class="eyebrow">SEU ESPAÇO DE TRABALHO</p>
          <h2>Empresas vinculadas</h2>
          <p>Selecione a empresa ativa no menu superior. Cada segmento disponibiliza seus próprios módulos.</p></div>
          <span class="admin-count">{{ companies().length }} disponíveis</span></div>
        @if (companies().length) {
          <div class="admin-card-grid company-card-grid">
            @for (company of companies(); track company.id) {
              <article class="admin-record-card company-record-card">
                <div class="admin-record-top">
                  <span class="admin-record-avatar" [class.personalized-avatar]="company.segment === 'PERSONALIZADOS'">
                    {{ company.name.charAt(0).toUpperCase() }}
                  </span>
                  <span class="admin-status" [class.status-active]="company.id === context.activeCompanyId()">
                    <i></i>{{ company.id === context.activeCompanyId() ? 'Ativa agora' : 'Disponível' }}
                  </span>
                </div>
                <div class="admin-record-copy">
                  <h3>{{ company.name }}</h3>
                  <span class="segment-badge" [class.personalized-badge]="company.segment === 'PERSONALIZADOS'">
                    {{ segmentName(company.segment) }}
                  </span>
                </div>
                <div class="admin-record-footer">
                  <small>{{ company.id === context.activeCompanyId()
                    ? 'Empresa selecionada neste momento' : 'Vinculada à sua conta' }}</small>
                  <button class="secondary-button" type="button" (click)="edit(company)">Editar dados</button>
                </div>
              </article>
            }
          </div>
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
  readonly logoAssetId = signal<string | null>(null);
  readonly selectedLogo = signal<File | null>(null);
  readonly logoConfigured = signal(false);
  readonly email = signal('');
  readonly whatsapp = signal('');
  readonly instagram = signal('');
  readonly paymentConditions = signal('');
  readonly defaultDeliveryDays = signal(7);
  readonly quoteValidityDays = signal(7);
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
    const settings: CompanySettings = {
      logoAssetId: this.logoAssetId(),
      email: this.email().trim(),
      whatsapp: this.whatsapp().trim(),
      instagram: this.instagram().trim(),
      paymentConditions: this.paymentConditions().trim(),
      defaultDeliveryDays: this.defaultDeliveryDays(),
      quoteValidityDays: this.quoteValidityDays(),
    };
    const request = editingId
      ? this.context.update(editingId, { name, segment: this.segment(), active: true, ...settings })
      : this.context.create({ name, segment: this.segment(), ...settings });
    let companySaved = false;
    request.pipe(
      concatMap((company) => {
        this.editingCompanyId.set(company.id);
        companySaved = true;
        const logo = this.selectedLogo();
        return logo ? this.context.uploadLogo(company.id, logo) : of(company);
      }),
      finalize(() => this.pending.set(false)),
    ).subscribe({
      next: (company) => {
        this.resetForm();
        this.notice.set(`Empresa “${company.name}” salva com sucesso.`);
      },
      error: () => this.error.set(companySaved
        ? 'Os dados da empresa foram salvos, mas a logo não. Tente salvar novamente para reenviar.'
        : 'Não foi possível salvar a empresa. Verifique os dados e tente novamente.'),
    });
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  segmentValue(event: Event): CompanySegment {
    return (event.target as HTMLSelectElement).value as CompanySegment;
  }

  numberValue(event: Event): number {
    const value = Number((event.target as HTMLInputElement).value);
    return Number.isInteger(value) && value >= 1 && value <= 365 ? value : 1;
  }

  selectLogo(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.item(0);
    if (!file) return;
    if (!['image/png', 'image/jpeg'].includes(file.type) || file.size > 5_000_000) {
      this.error.set('Selecione uma imagem PNG ou JPG de até 5 MB.');
      return;
    }
    this.error.set('');
    this.selectedLogo.set(file);
  }

  segmentName(segment: Company['segment']): string {
    return segment === 'PERSONALIZADOS' ? 'Personalizados' : 'Impressão 3D';
  }

  edit(company: Company): void {
    this.name.set(company.name);
    this.segment.set(company.segment);
    this.logoAssetId.set(company.logoAssetId);
    this.selectedLogo.set(null);
    this.logoConfigured.set(company.hasLogo);
    this.email.set(company.email ?? '');
    this.whatsapp.set(company.whatsapp ?? '');
    this.instagram.set(company.instagram ?? '');
    this.paymentConditions.set(company.paymentConditions ?? '');
    this.defaultDeliveryDays.set(company.defaultDeliveryDays);
    this.quoteValidityDays.set(company.quoteValidityDays);
    this.editingCompanyId.set(company.id);
    this.notice.set('');
    this.error.set('');
  }

  cancelEdit(): void {
    this.resetForm();
  }

  private resetForm(): void {
    this.editingCompanyId.set(null);
    this.name.set('');
    this.segment.set('IMPRESSAO_3D');
    this.logoAssetId.set(null);
    this.selectedLogo.set(null);
    this.logoConfigured.set(false);
    this.email.set('');
    this.whatsapp.set('');
    this.instagram.set('');
    this.paymentConditions.set('');
    this.defaultDeliveryDays.set(7);
    this.quoteValidityDays.set(7);
  }
}
