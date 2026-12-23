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
        <div><p class="eyebrow">ADMINISTRAÇÃO</p><h1>Usuários</h1></div>
      </header>

      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }

      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Novo usuário</h2><p>Cadastre um acesso para a equipe.</p></div></div>
        <form class="inline-form" (submit)="create($event)">
          @if (!editingUserId()) {
            <label>Nome<input name="name" [value]="name()" (input)="name.set(inputValue($event))" maxlength="120"></label>
            <label>Usuário<input name="username" [value]="username()" (input)="username.set(inputValue($event))" minlength="3" maxlength="80"></label>
            <label>Senha<input name="password" type="password" [value]="password()" (input)="password.set(inputValue($event))" minlength="8" maxlength="100"></label>
            <label>Perfil<select [value]="role()" (change)="role.set(selectValue($event))">
              <option value="OPERATOR">Operador</option>
              <option value="ADMIN">Administrador</option>
            </select></label>
          }
          <fieldset class="company-memberships">
            <legend>Empresas vinculadas</legend>
            @for (company of companyContext.companies(); track company.id) {
              <label class="company-option">
                <input type="checkbox" [checked]="selectedCompanyIds().includes(company.id)"
                  (change)="toggleCompany(company.id, $event)">
                <span>{{ company.name }}</span>
              </label>
            }
            @if (!companyContext.companies().length) {
              <small>Cadastre uma empresa antes de criar acessos vinculados.</small>
            }
          </fieldset>
          <button class="primary-button" type="submit" [disabled]="pending()">
            {{ pending() ? 'Salvando…' : editingUserId() ? 'Salvar empresas' : 'Criar usuário' }}
          </button>
          @if (editingUserId()) {
            <button class="secondary-button" type="button" (click)="cancelCompanyEdit()">Cancelar</button>
          }
        </form>
      </section>

      <section class="panel data-panel">
        <div class="panel-heading"><div><h2>Equipe cadastrada</h2><p>{{ users().length }} usuário(s)</p></div></div>
        <div class="table-wrap"><table>
          <thead><tr><th>Nome</th><th>Usuário</th><th>Perfil</th><th>Empresas</th><th>Status</th><th></th></tr></thead>
          <tbody>
            @for (user of users(); track user.id) {
              <tr><td>{{ user.name }}</td><td><strong>{{ user.username }}</strong></td>
                <td>{{ user.role === 'ADMIN' ? 'Administrador' : 'Operador' }}</td>
                <td>{{ companyNames(user) }}</td>
                <td>{{ user.active ? 'Ativo' : 'Inativo' }}</td>
                <td><button class="secondary-button" type="button" (click)="editCompanies(user)">
                  Vincular empresas</button></td></tr>
            }
          </tbody>
        </table></div>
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
        const updated = await firstValueFrom(this.#http.put<UserRecord>(
          `/api/v1/users/${editingId}/companies`,
          { companyIds: this.selectedCompanyIds() },
        ));
        this.users.update((items) => items.map((user) => user.id === updated.id ? updated : user));
        this.notice.set('Empresas vinculadas ao usuário atualizadas.');
        this.cancelCompanyEdit();
      } catch (exception: unknown) {
        this.error.set(this.extractError(exception));
      } finally {
        this.pending.set(false);
      }
      return;
    }
    if (!this.name().trim() || this.username().trim().length < 3 || this.password().length < 8
      || !this.selectedCompanyIds().length) {
      this.error.set('Informe nome, usuário, senha e ao menos uma empresa para vincular.');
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
    this.selectedCompanyIds.set(user.companyIds ?? []);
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

  private extractError(exception: unknown): string {
    if (typeof exception === 'object' && exception !== null && 'error' in exception) {
      const body = (exception as { error?: { detail?: string } }).error;
      if (body?.detail) return body.detail;
    }
    return 'Não foi possível criar o usuário.';
  }
}
