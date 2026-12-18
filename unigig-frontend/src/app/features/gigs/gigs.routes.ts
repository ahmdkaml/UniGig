import { Routes } from '@angular/router';

export const GIG_ROUTES: Routes = [
  { path: ':id/delivery', loadComponent: () => import('./delivery').then((m) => m.Delivery) },
  { path: 'new', loadComponent: () => import('./post-gig').then((m) => m.PostGig) },
];
