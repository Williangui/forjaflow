import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type ErpRecord = Record<string, unknown>;

@Injectable({ providedIn: 'root' })
export class ErpApiService {
  readonly #http = inject(HttpClient);

  create<TBody extends object, TResponse = ErpRecord>(path: string, body: TBody): Observable<TResponse> {
    return this.#http.post<TResponse>(`/api/v1/${path}`, body);
  }

  get<TResponse>(path: string): Observable<TResponse> {
    return this.#http.get<TResponse>(`/api/v1/${path}`);
  }

  update<TBody extends object, TResponse = ErpRecord>(path: string, body: TBody): Observable<TResponse> {
    return this.#http.put<TResponse>(`/api/v1/${path}`, body);
  }

  upload<TResponse = ErpRecord>(path: string, data: FormData): Observable<TResponse> {
    return this.#http.post<TResponse>(`/api/v1/${path}`, data);
  }
}
