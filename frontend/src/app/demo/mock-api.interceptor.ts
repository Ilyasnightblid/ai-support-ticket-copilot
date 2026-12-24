import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { delay, of, throwError } from 'rxjs';
import { MockApi } from './mock-api';

const api = new MockApi();

/** Answers every API call from memory, so that the front end runs without any server. */
export const mockApiInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/')) {
    return next(request);
  }
  const params: Record<string, string> = {};
  for (const key of request.params.keys()) {
    params[key] = request.params.get(key)!;
  }
  const { status, body } = api.handle({
    method: request.method,
    path: request.url,
    params,
    body: request.body,
    token: request.headers.get('Authorization')?.replace('Bearer ', '') ?? null,
  });
  return status < 400
    ? of(new HttpResponse({ status, body })).pipe(delay(100))
    : throwError(() => new HttpErrorResponse({ status, error: body, url: request.url }));
};
