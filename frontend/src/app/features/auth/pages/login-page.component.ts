import { Component, inject, signal } from '@angular/core';
import { FormField, form, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [FormField],
  template: `
    <main class="login-shell">
      <section class="login-card">
        <a class="brand brand-login" href="/" aria-label="ForjaFlow">
          <span class="brand-mark">F</span><span>Forja<span class="brand-light">Flow</span></span>
        </a>
        <p class="eyebrow">GESTÃO DE PRODUÇÃO</p>
        <h1>Entre na sua operação</h1>
        <p class="muted">Acesse o painel para acompanhar pedidos, estoque e produção.</p>
        <form novalidate (submit)="signIn($event)">
          <label for="username">Usuário</label>
          <input id="username" autocomplete="username" [formField]="loginForm.username">
          @if (loginForm.username().touched() && loginForm.username().invalid()) {
            <small class="field-error">Informe o usuário.</small>
          }
          <label for="password">Senha</label>
          <input id="password" type="password" autocomplete="current-password"
                 [formField]="loginForm.password">
          @if (loginForm.password().touched() && loginForm.password().invalid()) {
            <small class="field-error">Informe a senha.</small>
          }
          @if (error()) { <p class="error-message" role="alert">{{ error() }}</p> }
          <button class="primary-button login-button" type="submit" [disabled]="pending()">
            {{ pending() ? 'Entrando…' : 'Entrar no ForjaFlow' }}
          </button>
        </form>
        <p class="login-footnote">Acesso protegido por token de sessão.</p>
      </section>
      <div class="login-aside">
        <div class="aside-grid"></div>
        <div class="aside-copy"><span class="eyebrow">DO PEDIDO À PEÇA PRONTA</span>
          <h2>Produção organizada.<br>Operação em movimento.</h2>
          <p>Uma visão clara de cada etapa da sua fábrica digital.</p></div>
        <span class="aside-version">FORJAFLOW · ERP DE MANUFATURA</span>
      </div>
    </main>
  `,
})
export class LoginPageComponent {
  readonly #auth = inject(AuthService);
  readonly #router = inject(Router);
  readonly model = signal({ username: '', password: '' });
  readonly loginForm = form(this.model, (path) => {
    required(path.username, { message: 'Informe o usuário.' });
    required(path.password, { message: 'Informe a senha.' });
  });
  readonly pending = signal(false);
  readonly error = signal('');

  async signIn(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    if (this.pending()) return;
    this.error.set('');
    await submit(this.loginForm, {
      action: async () => {
        this.pending.set(true);
        try {
          const credentials = this.model();
          await firstValueFrom(this.#auth.login(credentials.username, credentials.password));
          this.model.update((current) => ({ ...current, password: '' }));
          await this.#router.navigateByUrl('/dashboard');
        } catch {
          this.error.set('Usuário ou senha inválidos.');
        } finally {
          this.pending.set(false);
        }
        return undefined;
      },
    });
  }
}
