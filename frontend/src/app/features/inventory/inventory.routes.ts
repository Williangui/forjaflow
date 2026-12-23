import { Routes } from '@angular/router';
import { threeDOnlyGuard } from '../../core/auth/auth.guard';

export const INVENTORY_ROUTES: Routes = [
  { path: 'spools', canActivate: [threeDOnlyGuard], loadComponent: () => import('./pages/spools-page.component').then((m) => m.SpoolsPageComponent) },
  { path: 'supplies', loadComponent: () => import('./pages/supplies-page.component').then((m) => m.SuppliesPageComponent) },
  { path: 'finished-goods', loadComponent: () => import('./pages/finished-goods-page.component').then((m) => m.FinishedGoodsPageComponent) },
  { path: '', pathMatch: 'full', redirectTo: 'spools' },
];
