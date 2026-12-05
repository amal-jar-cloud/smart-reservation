import { Component, inject, signal } from '@angular/core';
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

    @if (mine().length === 0) {
      <p class="muted">No reservations yet. <a routerLink="/">Browse resources</a></p>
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
