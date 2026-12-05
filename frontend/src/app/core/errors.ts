import { HttpErrorResponse } from '@angular/common/http';

/** Turns a failed HTTP call into the message the backend sent, or a plain fallback. */
export function errorText(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) return 'Cannot reach the server. Is the backend running?';
    return err.error?.message ?? `Request failed (HTTP ${err.status})`;
  }
  return 'Something went wrong.';
}
