export interface Resource {
  id: number;
  name: string;
  type: string;
  description?: string;
  location: string;
  capacity: number;
  status: string;
}

export interface Reservation {
  id: number;
  resourceId: number;
  resourceName: string;
  userId: number;
  userName: string;
  startTime: string;
  endTime: string;
  status: string;
  purpose: string;
}

export interface AuthResponse {
  token: string;
  userId: number;
  email: string;
  fullName: string;
  role: string;
}

export type UserCategory = 'STUDENT' | 'STAFF' | 'ADMINISTRATION';

export interface Activity {
  reservationId: number;
  resourceName: string;
  userName: string;
  status: string;
  at: string;
}

/** A booking as the API shows it to the current viewer: bookedBy and purpose are null for other users. */
export interface BookingView {
  id: number;
  resourceId: number;
  resourceName: string;
  startTime: string;
  endTime: string;
  status: string;
  bookedBy: string | null;
  purpose: string | null;
  mine: boolean;
}