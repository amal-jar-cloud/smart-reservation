import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { errorText } from '../core/errors';
import { Resource } from '../core/models';

@Component({
  selector: 'app-admin',
  imports: [FormsModule],
  template: `
    <h1>Admin: resources</h1>
    @if (message()) { <p class="error-text">{{ message() }}</p> }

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

    <p class="muted">The API has no endpoint that lists all reservations yet, so this page manages resources only.</p>
  `,
})
export class AdminComponent {
  private api = inject(ApiService);

  resources = signal<Resource[]>([]);
  message = signal('');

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
      error: e => this.message.set(errorText(e)),
    });
  }

  setStatus(r: Resource, status: string): void {
    this.api.setResourceStatus(r.id, status).subscribe({
      next: () => this.load(),
      error: e => this.message.set(errorText(e)),
    });
  }

  create(): void {
    if (!this.name.trim()) return this.message.set('Name is required.');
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
        this.message.set('');
        this.load();
      },
      error: e => this.message.set(errorText(e)),
    });
  }
}
