import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { AuthService } from '../auth/auth.service';

export type CompanySegment = 'IMPRESSAO_3D' | 'PERSONALIZADOS';

export interface Company {
  id: string;
  name: string;
  segment: CompanySegment;
  active: boolean;
}

interface CompanySelectionResponse {
  accessToken: string;
  expiresAt: string;
  username: string;
  displayName: string;
  role: 'ADMIN' | 'OPERATOR';
  companyId: string;
}

@Injectable({ providedIn: 'root' })
export class CompanyContextService {
  readonly #http = inject(HttpClient);
  readonly #auth = inject(AuthService);
  readonly companies = signal<Company[]>([]);
  readonly activeCompanyId = signal(this.readActiveCompanyId());
  readonly activeCompany = computed(() =>
    this.companies().find((company) => company.id === this.activeCompanyId()) ?? null,
  );
  readonly isThreeD = computed(() => this.activeCompany()?.segment === 'IMPRESSAO_3D');
  readonly isPersonalized = computed(() => this.activeCompany()?.segment === 'PERSONALIZADOS');

  load(): void {
    this.#http.get<Company[]>('/api/v1/companies/available').subscribe({
      next: (companies) => {
        const activeCompanies = companies.filter((company) => company.active);
        this.companies.set(activeCompanies);
        const selected = this.activeCompanyId();
        const activeCompanyId = activeCompanies.some((company) => company.id === selected)
          ? selected
          : activeCompanies[0]?.id ?? null;
        if (activeCompanyId && activeCompanyId !== this.#auth.companyId()) {
          this.activate(activeCompanyId);
        } else {
          this.setActiveCompany(activeCompanyId, false);
        }
      },
    });
  }

  create(value: { name: string; segment: CompanySegment }): Observable<Company> {
    return this.#http.post<Company>('/api/v1/companies', value).pipe(
      tap((company) => {
        this.companies.update((companies) => [...companies, company]);
        if (!this.activeCompanyId()) this.selectCompany(company.id);
      }),
    );
  }

  update(id: string, value: { name: string; segment: CompanySegment; active: boolean }): Observable<Company> {
    return this.#http.put<Company>(`/api/v1/companies/${id}`, value).pipe(
      tap((updated) => this.companies.update((companies) =>
        companies.map((company) => company.id === updated.id ? updated : company))),
    );
  }

  selectCompany(id: string): void {
    if (!id || id === this.activeCompanyId()) return;
    this.activate(id);
  }

  private activate(id: string): void {
    this.#http.post<CompanySelectionResponse>('/api/v1/companies/select', { companyId: id }).subscribe({
      next: (response) => {
        this.#auth.updateCompanySession(response);
        this.setActiveCompany(response.companyId, true);
      },
    });
  }

  private setActiveCompany(id: string | null, reload: boolean): void {
    this.activeCompanyId.set(id);
    if (typeof sessionStorage !== 'undefined') {
      if (id) sessionStorage.setItem('forjaflow.company-id', id);
      else sessionStorage.removeItem('forjaflow.company-id');
    }
    if (reload && typeof window !== 'undefined') window.location.reload();
  }

  private readActiveCompanyId(): string | null {
    return typeof sessionStorage === 'undefined'
      ? null
      : sessionStorage.getItem('forjaflow.company-id');
  }
}
