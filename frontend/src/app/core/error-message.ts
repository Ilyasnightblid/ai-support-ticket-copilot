import { HttpErrorResponse } from '@angular/common/http';

/** Turns the API's problem responses into one readable sentence. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0 || error.status >= 500) {
      return 'The server is unavailable. Try again in a moment.';
    }
    const fields = error.error?.errors;
    if (fields) {
      return Object.entries(fields).map(([field, message]) => `${field}: ${message}`).join(' · ');
    }
    if (error.error?.detail) {
      return error.error.detail;
    }
  }
  return 'Something went wrong.';
}
