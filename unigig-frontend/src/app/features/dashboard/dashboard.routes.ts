import { Routes } from '@angular/router';

export const DASHBOARD_ROUTES: Routes = [
  {
    path: 'my-work',
    loadComponent: () => import('./my-work').then((m) => m.MyWork),
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'my-work',
  },
];
