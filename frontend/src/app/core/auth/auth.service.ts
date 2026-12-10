import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly #http = inject(HttpClient);
  readonly #accessToken = signal(this.readStoredToken());
  readonly authenticated = computed(() => this.#accessToken() !== null);

  token(): string | null {
    return this.#accessToken();
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.#http
      .post<LoginResponse>('/api/v1/auth/login', { username, password })
      .pipe(tap((response) => {
        sessionStorage.setItem('forjaflow.access-token', response.accessToken);
        this.#accessToken.set(response.accessToken);
      }));
  }

  logout(): void {
    sessionStorage.removeItem('forjaflow.access-token');
    this.#accessToken.set(null);
  }

  private readStoredToken(): string | null {
    if (typeof sessionStorage === 'undefined') {
      return null;
    }
    return sessionStorage.getItem('forjaflow.access-token');
  }
}
