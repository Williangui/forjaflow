import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Observable, switchMap, tap } from 'rxjs';
import { AuthService } from '../auth/auth.service';

export type CompanySegment = 'IMPRESSAO_3D' | 'PERSONALIZADOS';

export interface Company {
  id: string;
  name: string;
  segment: CompanySegment;
  active: boolean;
  logoAssetId: string | null;
  hasLogo: boolean;
  email: string | null;
  whatsapp: string | null;
  instagram: string | null;
  paymentConditions: string | null;
  defaultDeliveryDays: number;
  quoteValidityDays: number;
}

export interface CompanySettings {
  logoAssetId: string | null;
  email: string;
  whatsapp: string;
  instagram: string;
  paymentConditions: string;
  defaultDeliveryDays: number;
  quoteValidityDays: number;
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
  readonly ready = signal(false);
  readonly loadError = signal(false);
  readonly selectionError = signal(false);
  readonly activeCompany = computed(() =>
    this.companies().find((company) => company.id === this.activeCompanyId()) ?? null,
  );
  readonly isThreeD = computed(() => this.activeCompany()?.segment === 'IMPRESSAO_3D');
  readonly isPersonalized = computed(() => this.activeCompany()?.segment === 'PERSONALIZADOS');

  load(): void {
    this.ready.set(false);
    this.loadError.set(false);
    this.selectionError.set(false);
    this.#http.get<Company[]>('/api/v1/companies/available').subscribe({
      next: (available) => {
        const companies = available.filter((company) => company.active);
        this.#http.get<Company>('/api/v1/companies/current').subscribe({
          next: (current) => this.restorePreferredCompany(companies, current),
          error: () => this.loadError.set(true),
        });
      },
      error: () => this.loadError.set(true),
    });
  }

  private restorePreferredCompany(companies: Company[], current: Company): void {
    const preferredId = this.readPreferredCompanyId();
    const preferredIsAvailable = preferredId && companies.some((company) => company.id === preferredId);
    if (!preferredIsAvailable || preferredId === current.id) {
      this.finishLoad(companies, current, current.id);
      return;
    }

    this.#http.post<CompanySelectionResponse>('/api/v1/companies/select', { companyId: preferredId }).pipe(
      tap((response) => {
        if (response.companyId !== preferredId) {
          throw new Error('A empresa ativada não corresponde à seleção solicitada.');
        }
        this.#auth.updateCompanySession(response);
      }),
      switchMap(() => this.#http.get<Company>('/api/v1/companies/current')),
    ).subscribe({
      next: (selectedCompany) => this.finishLoad(companies, selectedCompany, preferredId),
      error: () => this.loadError.set(true),
    });
  }

  private finishLoad(companies: Company[], current: Company, expectedId: string): void {
    if (current.id !== expectedId || !companies.some((company) => company.id === current.id)) {
      this.loadError.set(true);
      return;
    }
    this.companies.set([
      current,
      ...companies.filter((company) => company.id !== current.id),
    ]);
    this.setActiveCompany(current.id, false);
    this.ready.set(true);
  }

  create(value: { name: string; segment: CompanySegment } & CompanySettings): Observable<Company> {
    return this.#http.post<Company>('/api/v1/companies', value).pipe(
      tap((company) => {
        this.companies.update((companies) => [...companies, company]);
        if (!this.activeCompanyId()) this.selectCompany(company.id);
      }),
    );
  }

  update(id: string, value: { name: string; segment: CompanySegment; active: boolean } & CompanySettings): Observable<Company> {
    return this.#http.put<Company>(`/api/v1/companies/${id}`, value).pipe(
      tap((updated) => this.companies.update((companies) =>
        companies.map((company) => company.id === updated.id ? updated : company))),
    );
  }

  uploadLogo(id: string, file: File): Observable<Company> {
    const body = new FormData();
    body.append('file', file);
    return this.#http.put<Company>(`/api/v1/companies/${id}/logo`, body).pipe(
      tap((updated) => this.companies.update((companies) =>
        companies.map((company) => company.id === updated.id ? updated : company))),
    );
  }

  selectCompany(id: string): void {
    if (!id || id === this.activeCompanyId()) return;
    this.selectionError.set(false);
    this.activate(id);
  }

  private activate(id: string): void {
    this.#http.post<CompanySelectionResponse>('/api/v1/companies/select', { companyId: id }).subscribe({
      next: (response) => {
        if (response.companyId !== id) {
          this.selectionError.set(true);
          return;
        }
        this.#auth.updateCompanySession(response);
        this.setActiveCompany(response.companyId, true);
      },
      error: () => this.selectionError.set(true),
    });
  }

  private setActiveCompany(id: string | null, reload: boolean): void {
    this.activeCompanyId.set(id);
    if (typeof sessionStorage !== 'undefined') {
      if (id) sessionStorage.setItem('forjaflow.last-company-id', id);
      else sessionStorage.removeItem('forjaflow.last-company-id');
    }
    if (reload && typeof window !== 'undefined') window.location.reload();
  }

  private readActiveCompanyId(): string | null {
    return typeof sessionStorage === 'undefined'
      ? null
      : sessionStorage.getItem('forjaflow.company-id');
  }

  private readPreferredCompanyId(): string | null {
    return typeof sessionStorage === 'undefined'
      ? null
      : sessionStorage.getItem('forjaflow.last-company-id');
  }
}
