import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { errorText } from '../core/errors';
import { Reservation } from '../core/models';

@Component({
  selector: 'app-my-reservations',
  imports: [DatePipe, RouterLink],
  template: `
    <h1>My reservations</h1>
    @if (message()) { <p class="error-text">{{ message() }}</p> }

    <div class="stats">
      <div class="stat">
        <span class="stat-num">{{ stats().upcoming }}</span>
        <span class="muted">Upcoming</span>
      </div>
      <div class="stat">
        <span class="stat-num">{{ stats().month }}</span>
        <span class="muted">This month</span>
      </div>
      <div class="stat">
        <span class="stat-num">{{ stats().cancelled }}</span>
        <span class="muted">Cancelled</span>
      </div>
      <div class="stat wide">
        <span class="muted">Next booking</span>
        @if (stats().next; as n) {
          <strong>{{ n.resourceName }}</strong>
          <span class="muted">{{ n.startTime | date:'EEE dd MMM, HH:mm' }}</span>
        } @else {
          <strong>Nothing planned</strong>
        }
      </div>
    </div>

    @if (mine().length === 0) {
      <div class="card empty">
        <div class="big">&#128197;</div>
        <p>You have no reservations yet.</p>
        <a routerLink="/">Browse resources</a>
      </div>
    } @else {
      <table>
        <thead>
          <tr><th>#</th><th>Resource</th><th>From</th><th>To</th><th>Status</th><th></th></tr>
        </thead>
        <tbody>
          @for (b of mine(); track b.id) {
            <tr>
              <td>{{ b.id }}</td>
              <td>{{ b.resourceName }}</td>
              <td>{{ b.startTime | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ b.endTime | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>
                <span class="badge" [class.green]="b.status === 'CONFIRMED'" [class.red]="b.status !== 'CONFIRMED'">
                  {{ b.status }}
                </span>
              </td>
              <td>
                @if (b.status === 'CONFIRMED') {
                  <button class="danger" (click)="cancel(b)">Cancel</button>
                }
              </td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class MyReservationsComponent {
  private api = inject(ApiService);

  mine = signal<Reservation[]>([]);
  message = signal('');

  stats = computed(() => {
    const list = this.mine();
    const now = new Date();
    const upcoming = list
      .filter(b => b.status === 'CONFIRMED' && new Date(b.startTime) > now)
      .sort((a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime());
    const month = list.filter(b => {
      const d = new Date(b.startTime);
      return b.status === 'CONFIRMED' && d.getMonth() === now.getMonth() && d.getFullYear() === now.getFullYear();
    });
    return {
      upcoming: upcoming.length,
      month: month.length,
      cancelled: list.filter(b => b.status === 'CANCELLED').length,
      next: upcoming[0] ?? null,
    };
  });

  constructor() {
    timer(0, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.load());
  }

  load(): void {
    this.api.myReservations().subscribe({
      next: list => this.mine.set(list),
      error: e => this.message.set(errorText(e)),
    });
  }

  cancel(b: Reservation): void {
    if (!confirm(`Cancel reservation #${b.id} for ${b.resourceName}?`)) return;
    this.api.cancel(b.id).subscribe({
      next: () => this.load(),
      error: e => this.message.set(errorText(e)),
    });
  }
}