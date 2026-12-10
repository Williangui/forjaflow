import { Routes } from '@angular/router';

export const FINANCE_ROUTES: Routes = [{
  path: '',
  loadComponent: () => import('./pages/finance-page.component').then((m) => m.FinancePageComponent),
}];
