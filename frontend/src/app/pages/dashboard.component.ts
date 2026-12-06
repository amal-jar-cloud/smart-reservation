import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/errors';
import { Activity, Reservation, Resource } from '../core/models';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, RouterLink],
  template: `
    <div class="dash-head">
      <div>
        <h1>Dashboard</h1>
        <p class="muted">
          Welcome back, {{ firstName() }}.
          {{ auth.isAdmin() ? "Today's overview of all bookings and resources." : "Today's overview of your bookings." }}
        </p>
      </div>
      <a routerLink="/"><button class="primary">Browse resources</button></a>
    </div>

    @if (error()) { <p class="error-text">{{ error() }}</p> }

    <div class="tiles">
      <div class="tile accent">
        @if (auth.isAdmin()) {
          <span class="tile-label">Bookings today</span>
          <span class="tile-num">{{ stats().today }}</span>
          <span class="tile-sub">across all resources</span>
        } @else {
          <span class="tile-label">Next booking</span>
          @if (stats().next; as n) {
            <span class="tile-num small">{{ n.resourceName }}</span>
            <span class="tile-sub">{{ n.startTime | date:'EEE dd MMM, HH:mm' }}</span>
          } @else {
            <span class="tile-num small">Nothing planned</span>
            <span class="tile-sub">Book a resource to get started</span>
          }
        }
      </div>
      <div class="tile">
        <span class="tile-label">Upcoming</span>
        <span class="tile-num">{{ stats().upcoming }}</span>
        <span class="muted tile-sub">confirmed bookings ahead</span>
      </div>
      <div class="tile">
        <span class="tile-label">This month</span>
        <span class="tile-num">{{ stats().month }}</span>
        <span class="muted tile-sub">bookings starting this month</span>
      </div>
      <div class="tile dark">
        <span class="tile-label">Available now</span>
        <span class="tile-num">{{ stats().active }}</span>
        <span class="tile-sub">of {{ stats().total }} resources are active</span>
      </div>
    </div>

    <div class="dash-grid">
      <section class="card">
        <div class="card-head">
          <h2>Bookings, next 7 days</h2>
          <span class="muted">Today is highlighted</span>
        </div>
        <div class="chart">
          @for (d of week(); track $index) {
            <div class="bar-col">
              <span class="bar-count">{{ d.count }}</span>
              <div class="bar" [class.today]="d.today" [class.top]="d.top" [style.height.%]="d.height"></div>
              <span class="muted">{{ d.label }}</span>
            </div>
          }
        </div>
      </section>

      <section class="card">
        <div class="card-head"><h2>Recent activity</h2></div>
        @if (activity().length === 0) {
          <p class="muted">No activity yet.</p>
        } @else {
          <ul class="activity">
            @for (a of activity(); track $index) {
              <li>
                <span class="avatar">{{ who(a).charAt(0).toUpperCase() }}</span>
                <div>
                  <strong>{{ who(a) }}</strong>
                  <span class="muted">{{ a.status === 'CONFIRMED' ? 'booked' : 'cancelled' }} {{ a.resourceName }}</span>
                </div>
                <span class="muted when">{{ ago(a.at) }}</span>
              </li>
            }
          </ul>
        }
      </section>
    </div>

    <section class="card">
      <div class="card-head">
        <h2>Recent bookings</h2>
        <a routerLink="/reservations">View all</a>
      </div>
      @if (recent().length === 0) {
        <p class="muted">No bookings yet.</p>
      } @else {
        <table>
          <thead>
            <tr>
              @if (auth.isAdmin()) { <th>Member</th> }
              <th>Resource</th><th>From</th><th>To</th><th>Status</th>
            </tr>
          </thead>
          <tbody>
            @for (b of recent(); track b.id) {
              <tr>
                @if (auth.isAdmin()) { <td>{{ b.userName }}</td> }
                <td>{{ b.resourceName }}</td>
                <td>{{ b.startTime | date:'dd MMM yyyy, HH:mm' }}</td>
                <td>{{ b.endTime | date:'dd MMM yyyy, HH:mm' }}</td>
                <td>
                  <span class="badge" [class.green]="b.status === 'CONFIRMED'" [class.red]="b.status !== 'CONFIRMED'">
                    {{ b.status }}
                  </span>
                </td>
              </tr>
            }
          </tbody>
        </table>
      }
    </section>
  `,
})
export class DashboardComponent {
  private api = inject(ApiService);
  readonly auth = inject(AuthService);

  resources = signal<Resource[]>([]);
  reservations = signal<Reservation[]>([]);
  activity = signal<Activity[]>([]);
  error = signal('');

  firstName = computed(() => (this.auth.user()?.fullName ?? '').split(' ')[0]);

  stats = computed(() => {
    const confirmed = this.reservations().filter(b => b.status === 'CONFIRMED');
    const now = new Date();
    const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const endOfToday = new Date(startOfToday);
    endOfToday.setDate(endOfToday.getDate() + 1);

    const upcoming = confirmed
      .filter(b => new Date(b.startTime) > now)
      .sort((a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime());
    const today = confirmed.filter(b => {
      const s = new Date(b.startTime);
      return s >= startOfToday && s < endOfToday;
    });
    const month = confirmed.filter(b => {
      const s = new Date(b.startTime);
      return s.getMonth() === now.getMonth() && s.getFullYear() === now.getFullYear();
    });
    return {
      upcoming: upcoming.length,
      today: today.length,
      month: month.length,
      next: upcoming[0] ?? null,
      active: this.resources().filter(r => r.status === 'ACTIVE').length,
      total: this.resources().length,
    };
  });

  week = computed(() => {
    const confirmed = this.reservations().filter(b => b.status === 'CONFIRMED');
    const base = new Date();
    base.setHours(0, 0, 0, 0);
    const days: { label: string; count: number; today: boolean }[] = [];
    for (let i = 0; i < 7; i++) {
      const from = new Date(base);
      from.setDate(base.getDate() + i);
      const to = new Date(from);
      to.setDate(from.getDate() + 1);
      const count = confirmed.filter(b => {
        const s = new Date(b.startTime);
        return s >= from && s < to;
      }).length;
      days.push({ label: from.toLocaleDateString('en-GB', { weekday: 'short' }), count, today: i === 0 });
    }
    const max = Math.max(1, ...days.map(d => d.count));
    return days.map(d => ({
      ...d,
      height: Math.max(8, Math.round((d.count / max) * 100)),
      top: d.count > 0 && d.count === max,
    }));
  });

  recent = computed(() =>
    [...this.reservations()]
      .sort((a, b) => new Date(b.startTime).getTime() - new Date(a.startTime).getTime())
      .slice(0, 6),
  );

  constructor() {
    timer(0, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.load());
  }

  who(a: Activity): string {
    return this.auth.isAdmin() ? a.userName : 'You';
  }

  ago(iso: string): string {
    const seconds = Math.max(0, Math.floor((Date.now() - new Date(iso).getTime()) / 1000));
    if (seconds < 60) return 'just now';
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes} min ago`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} h ago`;
    return `${Math.floor(hours / 24)} d ago`;
  }

  private load(): void {
    this.api.resources().subscribe({
      next: list => this.resources.set(list),
      error: e => this.error.set(errorText(e)),
    });
    const source = this.auth.isAdmin() ? this.api.adminReservations(200) : this.api.myReservations();
    source.subscribe({
      next: list => {
        this.reservations.set(list);
        this.error.set('');
      },
      error: e => this.error.set(errorText(e)),
    });
    this.api.activity(8).subscribe({
      next: list => this.activity.set(list),
      error: () => this.activity.set([]),
    });
  }
}