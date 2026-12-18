import { Routes } from '@angular/router';

export const DASHBOARD_ROUTES: Routes = [
  {
    path: 'my-work',
    loadComponent: () => import('./my-work').then((m) => m.MyWork),
  },
  {
    path: 'client',
    loadComponent: () =>
      import('./client-dashboard/client-dashboard').then((m) => m.ClientDashboard),
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'my-work',
  },
];
