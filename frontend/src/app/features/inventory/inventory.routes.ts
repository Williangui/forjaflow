import { Routes } from '@angular/router';

export const INVENTORY_ROUTES: Routes = [
  { path: 'spools', loadComponent: () => import('./pages/spools-page.component').then((m) => m.SpoolsPageComponent) },
  { path: 'supplies', loadComponent: () => import('./pages/supplies-page.component').then((m) => m.SuppliesPageComponent) },
  { path: 'finished-goods', loadComponent: () => import('./pages/finished-goods-page.component').then((m) => m.FinishedGoodsPageComponent) },
  { path: '', pathMatch: 'full', redirectTo: 'spools' },
];
