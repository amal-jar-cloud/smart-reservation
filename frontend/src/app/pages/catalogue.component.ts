import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/errors';
import { Resource } from '../core/models';

@Component({
  selector: 'app-catalogue',
  imports: [FormsModule, RouterLink],
  template: `
    <h1>Resources</h1>
    @if (message()) {
      <p [class.error-text]="isError()" [class.ok-text]="!isError()">{{ message() }}</p>
    }

    <div class="grid">
      @for (r of resources(); track r.id) {
        <div class="resource" [class.selected]="selected()?.id === r.id">
          <div class="res-head">
            <strong>{{ r.name }}</strong>
            <span class="badge" [class.green]="r.status === 'ACTIVE'" [class.gray]="r.status !== 'ACTIVE'">{{ r.status }}</span>
          </div>
          <div class="muted">{{ r.type.replace('_', ' ') }} · {{ r.location }}</div>
          <div class="muted">Capacity {{ r.capacity }}</div>
          @if (auth.isLoggedIn()) {
            <button class="primary" [disabled]="r.status !== 'ACTIVE'" (click)="select(r)">Book</button>
          } @else {
            <a routerLink="/login">Log in to book</a>
          }
        </div>
      } @empty {
        <p class="muted">No resources yet.</p>
      }
    </div>

    @if (selected(); as r) {
      <section class="card">
        <h2>Book {{ r.name }}</h2>
        <div class="form-row">
          <label>From <input type="datetime-local" [(ngModel)]="start" /></label>
          <label>To <input type="datetime-local" [(ngModel)]="end" /></label>
          <label class="grow">Purpose <input [(ngModel)]="purpose" placeholder="e.g. Team meeting" /></label>
        </div>
        <button class="primary" [disabled]="busy()" (click)="book()">
          {{ busy() ? 'Booking…' : 'Reserve' }}
        </button>
      </section>
    }
  `,
})
export class CatalogueComponent {
  private api = inject(ApiService);
  readonly auth = inject(AuthService);

  resources = signal<Resource[]>([]);
  selected = signal<Resource | null>(null);
  message = signal('');
  isError = signal(false);
  busy = signal(false);

  start = '';
  end = '';
  purpose = '';

  constructor() {
    timer(0, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() =>
        this.api.resources().subscribe({
          next: list => this.resources.set(list),
          error: e => this.say(errorText(e), true),
        }),
      );
  }

  select(r: Resource): void {
    this.selected.set(r);
    this.say('');
  }

  book(): void {
    const r = this.selected();
    if (!r) return;
    if (!this.start || !this.end) return this.say('Choose both a start and an end time.', true);
    const s = new Date(this.start);
    const e = new Date(this.end);
    if (e <= s) return this.say('The end time must be after the start time.', true);
    if (s < new Date()) return this.say('The start time must be in the future.', true);

    this.busy.set(true);
    this.api.book({
      resourceId: r.id,
      startTime: s.toISOString(),
      endTime: e.toISOString(),
      purpose: this.purpose,
    }).subscribe({
      next: b => {
        this.busy.set(false);
        this.purpose = '';
        this.say(`Reservation #${b.id} confirmed for ${r.name}.`);
      },
      error: err => {
        this.busy.set(false);
        this.say(errorText(err), true);
      },
    });
  }

  private say(text: string, error = false): void {
    this.message.set(text);
    this.isError.set(error);
  }
}
