import { Routes } from '@angular/router';
import { authGuard, adminGuard, threeDOnlyGuard } from './core/auth/auth.guard';
import { AppShellComponent } from './core/layout/app-shell.component';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/auth/pages/login-page.component').then((m) => m.LoginPageComponent) },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./features/dashboard/pages/dashboard-page.component').then((m) => m.DashboardPageComponent) },
      { path: 'catalog', loadChildren: () => import('./features/catalog/catalog.routes').then((m) => m.CATALOG_ROUTES) },
      { path: 'pricing', loadComponent: () => import('./features/catalog/pages/pricing-page.component').then((m) => m.PricingPageComponent) },
      { path: 'quotes', loadComponent: () => import('./features/quotes/pages/quotes-page.component').then((m) => m.QuotesPageComponent) },
      { path: 'inventory', loadChildren: () => import('./features/inventory/inventory.routes').then((m) => m.INVENTORY_ROUTES) },
      { path: 'orders', loadChildren: () => import('./features/orders/orders.routes').then((m) => m.ORDERS_ROUTES) },
      { path: 'production', loadChildren: () => import('./features/production/production.routes').then((m) => m.PRODUCTION_ROUTES) },
      { path: 'printers', canActivate: [threeDOnlyGuard], loadComponent: () => import('./features/production/pages/printers-page.component').then((m) => m.PrintersPageComponent) },
      { path: 'finance', loadChildren: () => import('./features/finance/finance.routes').then((m) => m.FINANCE_ROUTES) },
      { path: 'channels', loadChildren: () => import('./features/marketplace/marketplace.routes').then((m) => m.MARKETPLACE_ROUTES) },
      { path: 'users', canActivate: [adminGuard], loadComponent: () => import('./features/admin/pages/users-page.component').then((m) => m.UsersPageComponent) },
      { path: 'companies', canActivate: [adminGuard], loadComponent: () => import('./features/admin/pages/companies-page.component').then((m) => m.CompaniesPageComponent) },
      { path: 'profile', loadComponent: () => import('./features/admin/pages/profile-page.component').then((m) => m.ProfilePageComponent) },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
