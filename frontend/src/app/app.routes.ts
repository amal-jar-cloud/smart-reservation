import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./pages/catalogue.component').then(m => m.CatalogueComponent) },
  { path: 'login', loadComponent: () => import('./pages/login.component').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('./pages/register.component').then(m => m.RegisterComponent) },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/dashboard.component').then(m => m.DashboardComponent),
  },
  {
    path: 'reservations',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/my-reservations.component').then(m => m.MyReservationsComponent),
  },
  {
    path: 'admin',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./pages/admin.component').then(m => m.AdminComponent),
  },
  { path: '**', redirectTo: '' },
];