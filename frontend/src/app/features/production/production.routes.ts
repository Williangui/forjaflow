import { Routes } from '@angular/router';

export const PRODUCTION_ROUTES: Routes = [{
  path: '',
  loadComponent: () => import('./pages/production-page.component').then((m) => m.ProductionPageComponent),
  data: { title: 'Produção', description: 'Consulte as ordens e o fluxo de produção.', apiPath: 'production-orders' },
}];
