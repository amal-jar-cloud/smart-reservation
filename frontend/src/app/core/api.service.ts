import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Reservation, Resource } from './models';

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

  book(body: { resourceId: number; startTime: string; endTime: string; purpose: string }) {
    return this.http.post<Reservation>('/api/reservations', body);
  }

  cancel(id: number) {
    return this.http.delete<Reservation>(`/api/reservations/${id}`);
  }
}
