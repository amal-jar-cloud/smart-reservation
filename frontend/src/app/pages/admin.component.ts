import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { errorText } from '../core/errors';
import { Reservation, Resource } from '../core/models';

@Component({
  selector: 'app-admin',
  imports: [FormsModule, DatePipe],
  template: `
    <h1>Admin</h1>
    @if (message()) { <p [class.error-text]="isError()" [class.ok-text]="!isError()">{{ message() }}</p> }

    <section class="card">
      <div class="card-head"><h2>All reservations</h2><span class="muted">{{ bookings().length }} shown, newest first</span></div>
      @if (bookings().length === 0) {
        <p class="muted">No reservations yet.</p>
      } @else {
        <table>
          <thead>
            <tr><th>#</th><th>Member</th><th>Resource</th><th>From</th><th>To</th><th>Purpose</th><th>Status</th></tr>
          </thead>
          <tbody>
            @for (b of bookings(); track b.id) {
              <tr>
                <td>{{ b.id }}</td>
                <td>{{ b.userName }}</td>
                <td>{{ b.resourceName }}</td>
                <td>{{ b.startTime | date:'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ b.endTime | date:'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ b.purpose }}</td>
                <td><span class="badge" [class.green]="b.status === 'CONFIRMED'" [class.red]="b.status !== 'CONFIRMED'">{{ b.status }}</span></td>
              </tr>
            }
          </tbody>
        </table>
      }
    </section>

    <section class="card">
      <h2>Resources</h2>
      <table>
        <thead>
          <tr><th>Name</th><th>Type</th><th>Location</th><th>Capacity</th><th>Status</th><th>Change status</th></tr>
        </thead>
        <tbody>
          @for (r of resources(); track r.id) {
            <tr>
              <td>{{ r.name }}</td>
              <td>{{ r.type.replace('_', ' ') }}</td>
              <td>{{ r.location }}</td>
              <td>{{ r.capacity }}</td>
              <td><span class="badge" [class.green]="r.status === 'ACTIVE'" [class.gray]="r.status !== 'ACTIVE'">{{ r.status }}</span></td>
              <td>
                <button [disabled]="r.status === 'ACTIVE'" (click)="setStatus(r, 'ACTIVE')">Activate</button>
                <button [disabled]="r.status === 'MAINTENANCE'" (click)="setStatus(r, 'MAINTENANCE')">Maintenance</button>
                <button class="danger" [disabled]="r.status === 'RETIRED'" (click)="setStatus(r, 'RETIRED')">Retire</button>
              </td>
            </tr>
          }
        </tbody>
      </table>
    </section>

    <section class="card">
      <h2>Add a resource</h2>
      <div class="form-row">
        <label>Name <input [(ngModel)]="name" /></label>
        <label>Type
          <select [(ngModel)]="type">
            <option value="MEETING_ROOM">Meeting room</option>
            <option value="LABORATORY">Laboratory</option>
            <option value="PROJECTOR">Projector</option>
            <option value="COMPUTER">Computer</option>
            <option value="OTHER">Other</option>
          </select>
        </label>
        <label>Location <input [(ngModel)]="location" /></label>
        <label>Capacity <input type="number" min="1" [(ngModel)]="capacity" /></label>
      </div>
      <button class="primary" (click)="create()">Add resource</button>
    </section>
  `,
})
export class AdminComponent {
  private api = inject(ApiService);
  private http = inject(HttpClient);

  resources = signal<Resource[]>([]);
  bookings = signal<Reservation[]>([]);
  message = signal('');
  isError = signal(false);

  name = '';
  type = 'MEETING_ROOM';
  location = '';
  capacity = 1;

  constructor() {
    timer(0, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.load());
  }

  load(): void {
    this.api.resources().subscribe({
      next: list => this.resources.set(list),
      error: e => this.say(errorText(e), true),
    });
    this.http.get<Reservation[]>('/api/admin/reservations', { params: { limit: 100 } }).subscribe({
      next: list => this.bookings.set(list),
      error: e => this.say(errorText(e), true),
    });
  }

  setStatus(r: Resource, status: string): void {
    this.api.setResourceStatus(r.id, status).subscribe({
      next: () => this.load(),
      error: e => this.say(errorText(e), true),
    });
  }

  create(): void {
    if (!this.name.trim()) return this.say('Name is required.', true);
    this.api.createResource({
      name: this.name.trim(),
      type: this.type as Resource['type'],
      description: '',
      location: this.location.trim(),
      capacity: Number(this.capacity),
      status: 'ACTIVE',
    }).subscribe({
      next: () => {
        this.name = '';
        this.location = '';
        this.capacity = 1;
        this.say('Resource added.');
        this.load();
      },
      error: e => this.say(errorText(e), true),
    });
  }

  private say(text: string, error = false): void {
    this.message.set(text);
    this.isError.set(error);
  }
}