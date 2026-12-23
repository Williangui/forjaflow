import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

interface LoginResponse {
  accessToken: string;
  tokenType?: string;
  expiresAt: string;
  username: string;
  displayName: string;
  role: 'ADMIN' | 'OPERATOR';
  companyId?: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly #http = inject(HttpClient);
  readonly #accessToken = signal(this.readStoredToken());
  readonly companyId = signal(this.readStoredCompanyId());
  readonly role = signal(this.readStoredRole());
  readonly username = signal(this.readStoredValue('forjaflow.username') ?? '');
  readonly displayName = signal(
    this.readStoredValue('forjaflow.display-name') ?? this.readStoredValue('forjaflow.username') ?? '',
  );
  readonly authenticated = computed(() => this.#accessToken() !== null);
  readonly isAdmin = computed(() => this.role() === 'ADMIN');

  token(): string | null {
    return this.#accessToken();
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.#http
      .post<LoginResponse>('/api/v1/auth/login', { username, password })
      .pipe(tap((response) => {
        sessionStorage.setItem('forjaflow.access-token', response.accessToken);
        sessionStorage.setItem('forjaflow.username', response.username);
        sessionStorage.setItem('forjaflow.display-name', response.displayName);
        sessionStorage.setItem('forjaflow.role', response.role);
        this.displayName.set(response.displayName);
        if (response.companyId) sessionStorage.setItem('forjaflow.company-id', response.companyId);
        this.username.set(response.username);
        this.role.set(response.role);
        this.companyId.set(response.companyId ?? null);
        this.#accessToken.set(response.accessToken);
      }));
  }

  updateCompanySession(response: LoginResponse): void {
    sessionStorage.setItem('forjaflow.access-token', response.accessToken);
    sessionStorage.setItem('forjaflow.username', response.username);
    sessionStorage.setItem('forjaflow.display-name', response.displayName);
    sessionStorage.setItem('forjaflow.role', response.role);
    this.displayName.set(response.displayName);
    if (response.companyId) sessionStorage.setItem('forjaflow.company-id', response.companyId);
    this.username.set(response.username);
    this.role.set(response.role);
    this.companyId.set(response.companyId ?? null);
    this.#accessToken.set(response.accessToken);
  }

  logout(): void {
    sessionStorage.removeItem('forjaflow.access-token');
    sessionStorage.removeItem('forjaflow.username');
    sessionStorage.removeItem('forjaflow.display-name');
    sessionStorage.removeItem('forjaflow.role');
    sessionStorage.removeItem('forjaflow.company-id');
    this.username.set('');
    this.displayName.set('');
    this.role.set(null);
    this.#accessToken.set(null);
    this.companyId.set(null);
  }

  private readStoredToken(): string | null {
    if (typeof sessionStorage === 'undefined') {
      return null;
    }
    return sessionStorage.getItem('forjaflow.access-token');
  }

  private readStoredCompanyId(): string | null {
    return typeof sessionStorage === 'undefined'
      ? null
      : sessionStorage.getItem('forjaflow.company-id');
  }

  private readStoredValue(key: string): string | null {
    return typeof sessionStorage === 'undefined' ? null : sessionStorage.getItem(key);
  }

  private readStoredRole(): LoginResponse['role'] | null {
    const role = this.readStoredValue('forjaflow.role');
    return role === 'ADMIN' || role === 'OPERATOR' ? role : null;
  }
}
