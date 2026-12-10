import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';

declare global {
  interface Window {
    FORJAFLOW_API_URL?: string;
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const isApiRequest = request.url.startsWith('/api/');
  const apiUrl =
    typeof window === 'undefined' ? '' : window.FORJAFLOW_API_URL?.replace(/\/+$/, '') ?? '';
  if (isApiRequest && apiUrl) {
    request = request.clone({ url: `${apiUrl}${request.url}` });
  }
  const token = auth.token();
  if (!token || !isApiRequest) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        auth.logout();
        void router.navigateByUrl('/login');
      }
      return throwError(() => error);
    }),
  );
};
