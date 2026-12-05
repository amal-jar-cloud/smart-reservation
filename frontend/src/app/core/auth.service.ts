import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthResponse } from './models';

const KEY = 'srms.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private session = signal<AuthResponse | null>(this.load());

  readonly user = this.session.asReadonly();
  readonly isLoggedIn = computed(() => this.session() !== null);
  readonly isAdmin = computed(() => this.session()?.role === 'ADMIN');

  token(): string | null {
    return this.session()?.token ?? null;
  }

  login(email: string, password: string) {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password })
      .pipe(tap(r => this.save(r)));
  }

  register(fullName: string, email: string, password: string, category: string) {
    return this.http.post<AuthResponse>('/api/auth/register', { fullName, email, password, category })
      .pipe(tap(r => this.save(r)));
  }

  logout(redirect = true): void {
    localStorage.removeItem(KEY);
    this.session.set(null);
    if (redirect) this.router.navigateByUrl('/');
  }

  private save(r: AuthResponse): void {
    localStorage.setItem(KEY, JSON.stringify(r));
    this.session.set(r);
  }

  private load(): AuthResponse | null {
    try {
      return JSON.parse(localStorage.getItem(KEY) ?? 'null');
    } catch {
      return null;
    }
  }
}