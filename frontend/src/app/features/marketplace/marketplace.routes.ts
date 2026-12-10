import { Routes } from '@angular/router';

export const MARKETPLACE_ROUTES: Routes = [{
  path: '',
  loadComponent: () => import('./pages/channels-page.component').then((m) => m.ChannelsPageComponent),
}];
