import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'acquari' },
  {
    path: 'acquari',
    loadComponent: () => import('./pagine/acquari.page').then((m) => m.AcquariPage),
  },
  {
    path: 'acquari/nuovo',
    loadComponent: () => import('./pagine/acquario-modulo.page').then((m) => m.AcquarioModuloPage),
  },
  {
    path: 'acquari/:id',
    loadComponent: () => import('./pagine/acquario.page').then((m) => m.AcquarioPage),
  },
  {
    path: 'acquari/:id/modifica',
    loadComponent: () => import('./pagine/acquario-modulo.page').then((m) => m.AcquarioModuloPage),
  },
  {
    path: 'acquari/:id/misura',
    loadComponent: () => import('./pagine/misura.page').then((m) => m.MisuraPage),
  },
  { path: 'pesci', loadComponent: () => import('./pagine/pesci.page').then((m) => m.PesciPage) },
  {
    path: 'pesci/nuovo',
    loadComponent: () => import('./pagine/pesce-modulo.page').then((m) => m.PesceModuloPage),
  },
  {
    path: 'pesci/:id',
    loadComponent: () => import('./pagine/pesce-modulo.page').then((m) => m.PesceModuloPage),
  },
  { path: '**', redirectTo: 'acquari' },
];
