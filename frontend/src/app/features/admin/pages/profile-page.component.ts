import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';

interface ProfileRecord {
  id: string;
  name: string;
  username: string;
  role: 'ADMIN' | 'OPERATOR';
  active: boolean;
}

@Component({
  selector: 'app-profile-page',
  standalone: true,
  template: `
    <main class="page-content">
      <header class="page-heading">
        <div><p class="eyebrow">MINHA CONTA</p><h1>Dados pessoais</h1>
          <p class="muted">Atualize seu nome e sua senha de acesso.</p></div>
      </header>
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel profile-panel">
        <form class="profile-form" (submit)="save($event)">
          <label>Nome
            <input name="name" [value]="name()" (input)="name.set(inputValue($event))" minlength="1" maxlength="120">
          </label>
          <label>Usuário
            <input [value]="username()" disabled>
          </label>
          <label>Senha atual (necessária para trocar a senha)
            <input name="currentPassword" type="password" [value]="currentPassword()"
              (input)="currentPassword.set(inputValue($event))" maxlength="100" autocomplete="current-password">
          </label>
          <label>Nova senha (mínimo 12 caracteres)
            <input name="password" type="password" [value]="password()" (input)="password.set(inputValue($event))"
              minlength="12" maxlength="100" autocomplete="new-password"
              placeholder="Deixe em branco para não alterar">
          </label>
          <div class="form-actions">
            <button class="primary-button" type="submit" [disabled]="pending()">
              {{ pending() ? 'Salvando…' : 'Salvar dados' }}
            </button>
          </div>
        </form>
      </section>
    </main>
  `,
})
export class ProfilePageComponent implements OnInit {
  readonly #http = inject(HttpClient);
  readonly #auth = inject(AuthService);
  readonly name = signal('');
  readonly username = signal('');
  readonly currentPassword = signal('');
  readonly password = signal('');
  readonly pending = signal(false);
  readonly notice = signal('');
  readonly error = signal('');

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    try {
      const profile = await firstValueFrom(this.#http.get<ProfileRecord>('/api/v1/users/me'));
      this.name.set(profile.name);
      this.username.set(profile.username);
    } catch {
      this.error.set('Não foi possível carregar seus dados.');
    }
  }

  async save(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    this.notice.set('');
    this.error.set('');
    if (!this.name().trim()) {
      this.error.set('Informe seu nome.');
      return;
    }
    if (this.password() && this.password().length < 12) {
      this.error.set('A nova senha deve ter pelo menos 12 caracteres.');
      return;
    }
    if (this.password() && !this.currentPassword()) {
      this.error.set('Informe sua senha atual para definir uma nova senha.');
      return;
    }
    this.pending.set(true);
    try {
      const profile = await firstValueFrom(this.#http.patch<ProfileRecord>('/api/v1/users/me', {
        name: this.name().trim(),
        currentPassword: this.currentPassword() || null,
        password: this.password() || null,
      }));
      this.name.set(profile.name);
      this.currentPassword.set('');
      this.password.set('');
      this.#auth.displayName.set(profile.name);
      sessionStorage.setItem('forjaflow.display-name', profile.name);
      this.notice.set('Dados atualizados com sucesso.');
    } catch (exception: unknown) {
      this.error.set(this.extractError(exception));
    } finally {
      this.pending.set(false);
    }
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  private extractError(exception: unknown): string {
    if (typeof exception === 'object' && exception !== null && 'error' in exception) {
      const body = (exception as { error?: { detail?: string } }).error;
      if (body?.detail) return body.detail;
    }
    return 'Não foi possível atualizar seus dados.';
  }
}
