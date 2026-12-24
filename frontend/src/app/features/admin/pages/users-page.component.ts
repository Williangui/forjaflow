import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { CompanyContextService } from '../../../core/company/company-context.service';

interface UserRecord {
  id: string;
  name: string;
  username: string;
  role: 'ADMIN' | 'OPERATOR';
  active: boolean;
  companyIds?: string[];
  companies?: Array<{ id: string; name: string }>;
}

@Component({
  selector: 'app-users-page',
  standalone: true,
  template: `
    <main class="page-content">
      <header class="page-heading">
        <div><p class="eyebrow">ADMINISTRAÇÃO</p><h1>Usuários</h1>
          <p class="muted">Gerencie os acessos da equipe e as empresas disponíveis para cada pessoa.</p></div>
      </header>

      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }

      <section class="panel create-panel">
        <div class="panel-heading admin-form-heading">
          <span class="admin-heading-icon user-heading-icon">U</span>
          <div><h2>{{ editingUserId() ? 'Editar usuário' : 'Adicionar à equipe' }}</h2>
            <p>{{ editingUserId() ? 'Atualize o perfil e as empresas vinculadas a esta pessoa.' : 'Crie um acesso e defina seu perfil e suas empresas.' }}</p></div>
          <span class="admin-count">{{ users().length }} {{ users().length === 1 ? 'pessoa' : 'pessoas' }}</span>
        </div>
        <form class="inline-form user-form" (submit)="create($event)">
          @if (!editingUserId()) {
            <label>Nome<input name="name" [value]="name()" (input)="name.set(inputValue($event))" maxlength="120"></label>
            <label>Usuário<input name="username" [value]="username()" (input)="username.set(inputValue($event))" minlength="3" maxlength="80"></label>
            <label>Senha (mínimo 12 caracteres)<input name="password" type="password" [value]="password()" (input)="password.set(inputValue($event))" minlength="12" maxlength="100"></label>
          }
          <label>Perfil<select [value]="role()" (change)="role.set(selectValue($event))">
            <option value="OPERATOR">Operador</option>
            <option value="ADMIN">Administrador</option>
          </select></label>
          <fieldset class="company-memberships">
            <legend>Empresas disponíveis para este usuário</legend>
            @for (company of companyContext.companies(); track company.id) {
              <label class="company-option">
                <input type="checkbox" [checked]="selectedCompanyIds().includes(company.id)"
                  (change)="toggleCompany(company.id, $event)">
                <span class="company-option-content">
                  <strong>{{ company.name }}</strong>
                  <small>{{ company.segment === 'PERSONALIZADOS' ? 'Personalizados' : 'Impressão 3D' }}</small>
                </span>
              </label>
            }
            @if (!companyContext.companies().length) {
              <small>Cadastre uma empresa antes de criar acessos vinculados.</small>
            }
          </fieldset>
          <button class="primary-button" type="submit" [disabled]="pending()">
            {{ pending() ? 'Salvando…' : editingUserId() ? 'Salvar alterações' : 'Criar usuário' }}
          </button>
          @if (editingUserId()) {
            <button class="secondary-button" type="button" (click)="cancelCompanyEdit()">Cancelar</button>
          }
        </form>
      </section>

      <section class="panel data-panel">
        <div class="panel-heading admin-list-heading"><div><p class="eyebrow">ACESSOS DO SISTEMA</p>
          <h2>Equipe cadastrada</h2><p>Perfis, empresas vinculadas e status de cada acesso.</p></div>
          <span class="admin-count">{{ users().length }} cadastrados</span></div>
        @if (users().length) {
          <div class="admin-card-grid user-card-grid">
            @for (user of users(); track user.id) {
              <article class="admin-record-card user-record-card">
                <div class="admin-record-top">
                  <span class="admin-record-avatar user-record-avatar">{{ user.name.charAt(0).toUpperCase() }}</span>
                  <span class="admin-status" [class.status-active]="user.active">
                    <i></i>{{ user.active ? 'Ativo' : 'Inativo' }}
                  </span>
                </div>
                <div class="admin-record-copy">
                  <h3>{{ user.name }}</h3><span class="admin-username">@{{ user.username }}</span>
                </div>
                <div class="user-meta">
                  <span class="role-badge" [class.admin-role-badge]="user.role === 'ADMIN'">
                    {{ user.role === 'ADMIN' ? 'Administrador' : 'Operador' }}
                  </span>
                </div>
                <div class="user-company-list">
                  <strong>Empresas vinculadas</strong>
                  <div class="company-chip-list">
                    @for (company of user.companies ?? companyRecords(user); track company.id) {
                      <span class="company-chip">{{ company.name }}</span>
                    } @empty {
                      <span class="muted">Nenhuma empresa vinculada</span>
                    }
                  </div>
                </div>
                <div class="admin-record-footer">
                  <small>Acesso e permissões</small>
                  <span class="record-actions">
                    <button class="secondary-button" type="button" (click)="editCompanies(user)">
                      Editar usuário</button>
                    <button class="danger-button" type="button" (click)="deleteUser(user)">Excluir</button>
                  </span>
                </div>
              </article>
            }
          </div>
        } @else {
          <div class="empty-state"><strong>Nenhum usuário cadastrado</strong>
            <p>Crie um acesso para incluir pessoas na equipe.</p></div>
        }
      </section>
    </main>
  `,
})
export class UsersPageComponent implements OnInit {
  readonly #http = inject(HttpClient);
  readonly companyContext = inject(CompanyContextService);
  readonly users = signal<UserRecord[]>([]);
  readonly name = signal('');
  readonly username = signal('');
  readonly password = signal('');
  readonly role = signal<'ADMIN' | 'OPERATOR'>('OPERATOR');
  readonly selectedCompanyIds = signal<string[]>([]);
  readonly editingUserId = signal<string | null>(null);
  readonly pending = signal(false);
  readonly notice = signal('');
  readonly error = signal('');

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    try {
      this.users.set(await firstValueFrom(this.#http.get<UserRecord[]>('/api/v1/users')));
    } catch {
      this.error.set('Não foi possível carregar os usuários.');
    }
  }

  async create(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    this.notice.set('');
    this.error.set('');
    const editingId = this.editingUserId();
    if (editingId) {
      if (!this.selectedCompanyIds().length) {
        this.error.set('Selecione ao menos uma empresa para o usuário.');
        return;
      }
      this.pending.set(true);
      try {
        const withCompanies = await firstValueFrom(this.#http.put<UserRecord>(
          `/api/v1/users/${editingId}/companies`,
          { companyIds: this.selectedCompanyIds() },
        ));
        const updated = await firstValueFrom(this.#http.put<UserRecord>(
          `/api/v1/users/${editingId}/role`,
          { role: this.role() },
        ));
        updated.companyIds = withCompanies.companyIds;
        updated.companies = withCompanies.companies;
        this.users.update((items) => items.map((user) => user.id === updated.id ? updated : user));
        this.notice.set('Usuário atualizado.');
        this.cancelCompanyEdit();
      } catch (exception: unknown) {
        this.error.set(this.extractError(exception));
      } finally {
        this.pending.set(false);
      }
      return;
    }
    if (!this.name().trim() || this.username().trim().length < 3 || this.password().length < 12
      || !this.selectedCompanyIds().length) {
      this.error.set('Informe nome, usuário, senha com pelo menos 12 caracteres e ao menos uma empresa.');
      return;
    }
    this.pending.set(true);
    try {
      const created = await firstValueFrom(this.#http.post<UserRecord>('/api/v1/users', {
        name: this.name().trim(),
        username: this.username().trim(),
        password: this.password(),
        role: this.role(),
        companyIds: this.selectedCompanyIds(),
      }));
      this.users.update((items) => [created, ...items]);
      this.name.set('');
      this.username.set('');
      this.password.set('');
      this.role.set('OPERATOR');
      this.selectedCompanyIds.set([]);
      this.notice.set('Usuário criado com sucesso.');
    } catch (exception: unknown) {
      this.error.set(this.extractError(exception));
    } finally {
      this.pending.set(false);
    }
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  selectValue(event: Event): 'ADMIN' | 'OPERATOR' {
    return (event.target as HTMLSelectElement).value as 'ADMIN' | 'OPERATOR';
  }

  toggleCompany(companyId: string, event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.selectedCompanyIds.update((ids) => checked
      ? [...new Set([...ids, companyId])]
      : ids.filter((id) => id !== companyId));
  }

  editCompanies(user: UserRecord): void {
    this.error.set('');
    this.notice.set('');
    this.editingUserId.set(user.id);
    this.role.set(user.role);
    this.selectedCompanyIds.set(user.companyIds ?? []);
  }

  async deleteUser(user: UserRecord): Promise<void> {
    if (!window.confirm(`Excluir o usuário ${user.name}? Esta ação não pode ser desfeita.`)) return;
    this.pending.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      await firstValueFrom(this.#http.delete(`/api/v1/users/${user.id}`));
      this.users.update((items) => items.filter((item) => item.id !== user.id));
      if (this.editingUserId() === user.id) this.cancelCompanyEdit();
      this.notice.set('Usuário excluído.');
    } catch (exception: unknown) {
      this.error.set(this.extractError(exception));
    } finally {
      this.pending.set(false);
    }
  }

  cancelCompanyEdit(): void {
    this.editingUserId.set(null);
    this.selectedCompanyIds.set([]);
  }

  companyNames(user: UserRecord): string {
    if (user.companies?.length) return user.companies.map((company) => company.name).join(', ');
    const names = this.companyContext.companies()
      .filter((company) => user.companyIds?.includes(company.id))
      .map((company) => company.name);
    return names.length ? names.join(', ') : `${user.companyIds?.length ?? 0} vinculada(s)`;
  }

  companyRecords(user: UserRecord): Array<{ id: string; name: string }> {
    return this.companyContext.companies()
      .filter((company) => user.companyIds?.includes(company.id))
      .map(({ id, name }) => ({ id, name }));
  }

  private extractError(exception: unknown): string {
    if (typeof exception === 'object' && exception !== null && 'error' in exception) {
      const body = (exception as { error?: { detail?: string } }).error;
      if (body?.detail) return body.detail;
    }
    return 'Não foi possível criar o usuário.';
  }
}
