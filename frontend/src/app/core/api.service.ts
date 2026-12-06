import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Activity, BookingView, Reservation, Resource } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  resources() {
    return this.http.get<Resource[]>('/api/resources');
  }

  createResource(body: Partial<Resource>) {
    return this.http.post<Resource>('/api/resources', body);
  }

  setResourceStatus(id: number, status: string) {
    return this.http.patch<Resource>(`/api/resources/${id}/status`, null, { params: { status } });
  }

  myReservations() {
    return this.http.get<Reservation[]>('/api/reservations/mine');
  }

  adminReservations(limit = 100) {
    return this.http.get<Reservation[]>('/api/admin/reservations', { params: { limit } });
  }

  activity(limit = 10) {
    return this.http.get<Activity[]>('/api/activity', { params: { limit } });
  }

  resourceBookings(id: number, from: string, to: string) {
    return this.http.get<BookingView[]>(`/api/reservations/by-resource/${id}`, { params: { from, to } });
  }

  book(body: { resourceId: number; startTime: string; endTime: string; purpose: string; seats?: number }) {
    return this.http.post<Reservation>('/api/reservations', body);
  }

  freeSeats(resourceId: number, start: string, end: string) {
    return this.http.get<{ freeSeats: number }>('/api/reservations/free-seats', { params: { resourceId, start, end } });
  }

  cancel(id: number) {
    return this.http.delete<Reservation>(`/api/reservations/${id}`);
  }
}