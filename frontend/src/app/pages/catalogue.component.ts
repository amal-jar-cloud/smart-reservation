import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/errors';
import { BookingView, Resource } from '../core/models';

const ICONS: Record<string, string> = {
  MEETING_ROOM: '\u{1F465}',
  LABORATORY: '\u{1F52C}',
  PROJECTOR: '\u{1F4FD}',
  COMPUTER: '\u{1F4BB}',
  OTHER: '\u{1F4E6}',
};

@Component({
  selector: 'app-catalogue',
  imports: [FormsModule, RouterLink, DatePipe],
  template: `
    <h1>Resources</h1>

    @if (message()) {
      <p [class.error-text]="isError()" [class.ok-text]="!isError()">{{ message() }}</p>
    }

    <div class="toolbar">
      <input class="search" type="search" placeholder="Search by name or location"
             [value]="query()" (input)="onSearch($event)" />
      <label class="switch">
        <input type="checkbox" [checked]="onlyActive()" (change)="toggleActive($event)" />
        Available only
      </label>
    </div>

    <div class="chips">
      <button class="chip" [class.on]="typeFilter() === 'ALL'" (click)="typeFilter.set('ALL')">
        All <span>{{ resources().length }}</span>
      </button>
      @for (t of types(); track t) {
        <button class="chip" [class.on]="typeFilter() === t" (click)="typeFilter.set(t)">
          {{ icon(t) }} {{ label(t) }} <span>{{ count(t) }}</span>
        </button>
      }
    </div>

    <p class="muted results">{{ visible().length }} of {{ resources().length }} resources</p>

    <div class="grid">
      @for (r of visible(); track r.id) {
        <div class="resource" [class.selected]="selected()?.id === r.id">
          <div class="res-top">
            <div class="icon">{{ icon(r.type) }}</div>
            <div class="res-info">
              <strong>{{ r.name }}</strong>
              <span class="muted">{{ label(r.type) }} &middot; {{ r.location }}</span>
            </div>
            <span class="badge" [class.green]="r.status === 'ACTIVE'" [class.gray]="r.status !== 'ACTIVE'">{{ r.status }}</span>
          </div>
          <div class="muted">Capacity: {{ r.capacity }} people</div>
          @if (auth.isLoggedIn()) {
            <button class="primary" [disabled]="r.status !== 'ACTIVE'" (click)="select(r)">Book</button>
          } @else {
            <a routerLink="/login">Log in to book</a>
          }
        </div>
      } @empty {
        <div class="card empty">
          <div class="big">&#128269;</div>
          <p>No resources match your filters.</p>
          <button class="primary" (click)="clearFilters()">Clear filters</button>
        </div>
      }
    </div>

    @if (selected(); as r) {
      <section class="card" id="booking">
        <h2>Book {{ r.name }}</h2>

        @if (freeNow() !== null) { <p class="muted">Seats free in the next hour: <strong>{{ freeNow() }}</strong></p> }
        <h3>Already booked (next 30 days)</h3>
        @if (slots().length === 0) {
          <p class="muted">Nothing booked yet. This resource is free.</p>
        } @else {
          <ul class="slots">
            @for (s of slots(); track s.id) {
              <li [class.mine]="s.mine">
                <span>{{ s.startTime | date:'EEE dd MMM, HH:mm' }} - {{ s.endTime | date:'HH:mm' }}</span>
                <span class="muted">{{ s.mine ? 'You' : (s.bookedBy ?? 'Booked') }}</span>
              </li>
            }
          </ul>
        }

        <div class="form-row">
          <label>From <input type="datetime-local" [(ngModel)]="start" /></label>
          <label>To <input type="datetime-local" [(ngModel)]="end" /></label>
          <label>Seats <input type="number" min="1" [(ngModel)]="seats" /></label>
          <label class="grow">Purpose <input [(ngModel)]="purpose" placeholder="e.g. Team meeting" /></label>
        </div>
        <button class="primary" [disabled]="busy()" (click)="book()">
          {{ busy() ? 'Booking...' : 'Reserve' }}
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
  slots = signal<BookingView[]>([]);
  freeNow = signal<number | null>(null);
  message = signal('');
  isError = signal(false);
  busy = signal(false);

  query = signal('');
  typeFilter = signal('ALL');
  onlyActive = signal(false);

  types = computed(() => [...new Set(this.resources().map(r => r.type))].sort());

  visible = computed(() => {
    const q = this.query().trim().toLowerCase();
    const type = this.typeFilter();
    const only = this.onlyActive();
    return this.resources().filter(r =>
      (type === 'ALL' || r.type === type) &&
      (!only || r.status === 'ACTIVE') &&
      (!q || r.name.toLowerCase().includes(q) || (r.location ?? '').toLowerCase().includes(q)),
    );
  });

  start = '';
  end = '';
  purpose = '';
  seats = 1;

  constructor() {
    timer(0, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        this.api.resources().subscribe({
          next: list => this.resources.set(list),
          error: e => this.say(errorText(e), true),
        });
        const current = this.selected();
        if (current) this.loadSlots(current.id);
      });
  }

  icon(type: string): string {
    return ICONS[type] ?? ICONS['OTHER'];
  }

  label(type: string): string {
    const text = type.split('_').join(' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  count(type: string): number {
    return this.resources().filter(r => r.type === type).length;
  }

  onSearch(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  toggleActive(event: Event): void {
    this.onlyActive.set((event.target as HTMLInputElement).checked);
  }

  clearFilters(): void {
    this.query.set('');
    this.typeFilter.set('ALL');
    this.onlyActive.set(false);
  }

  select(r: Resource): void {
    this.selected.set(r);
    this.slots.set([]);
    this.say('');
    this.loadSlots(r.id);
    setTimeout(() => document.getElementById('booking')?.scrollIntoView({ behavior: 'smooth', block: 'center' }), 50);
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
      seats: this.seats,
    }).subscribe({
      next: b => {
        this.busy.set(false);
        this.purpose = '';
        this.say(`Reservation #${b.id} confirmed for ${r.name}.`);
        this.loadSlots(r.id);
      },
      error: err => {
        this.busy.set(false);
        this.say(errorText(err), true);
      },
    });
  }

  private loadSlots(resourceId: number): void {
    const from = new Date();
    const to = new Date();
    to.setDate(to.getDate() + 30);
    const hourLater = new Date(from.getTime() + 3600000);
    this.api.freeSeats(resourceId, from.toISOString(), hourLater.toISOString()).subscribe({
      next: r => this.freeNow.set(r.freeSeats),
      error: () => this.freeNow.set(null),
    });
    this.api.resourceBookings(resourceId, from.toISOString(), to.toISOString()).subscribe({
      next: list => this.slots.set(list),
      error: () => this.slots.set([]),
    });
  }

  private say(text: string, error = false): void {
    this.message.set(text);
    this.isError.set(error);
  }
}