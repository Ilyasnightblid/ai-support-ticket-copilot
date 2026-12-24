import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, UrlTree, provideRouter } from '@angular/router';
import { signIn, user } from '../../testing/fixtures';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { authGuard, roleGuard } from './guards';

describe('authentication', () => {
  function setup() {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    return {
      auth: TestBed.inject(AuthService),
      http: TestBed.inject(HttpClient),
      backend: TestBed.inject(HttpTestingController),
      router: TestBed.inject(Router),
    };
  }

  const run = (guard: typeof authGuard) => TestBed.runInInjectionContext(() => guard({} as never, {} as never));

  beforeEach(() => sessionStorage.clear());

  it('keeps the session after login and drops it on logout', () => {
    const { auth, backend } = setup();

    auth.login('agent@test.local', 'secret').subscribe();
    backend.expectOne('/api/auth/login').flush({ token: 't', user: user('AGENT') });

    expect(auth.token()).toBe('t');
    expect(auth.isStaff()).toBeTrue();
    auth.logout();
    expect(auth.user()).toBeNull();
    expect(sessionStorage.length).toBe(0);
  });

  it('adds the token to API calls only', () => {
    signIn('AGENT');
    const { http, backend } = setup();

    http.get('/api/tickets').subscribe();
    http.get('https://elsewhere.example/data').subscribe();

    expect(backend.expectOne('/api/tickets').request.headers.get('Authorization')).toBe('Bearer test-token');
    expect(backend.expectOne('https://elsewhere.example/data').request.headers.has('Authorization')).toBeFalse();
  });

  it('signs out and goes to the login page on 401', () => {
    signIn('AGENT');
    const { auth, http, backend, router } = setup();
    const navigate = spyOn(router, 'navigate');

    http.get('/api/tickets').subscribe({ error: () => undefined });
    backend.expectOne('/api/tickets').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.user()).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('redirects anonymous visitors to the login page', () => {
    setup();

    expect(String(run(authGuard))).toBe('/login');
  });

  it('lets each role reach only its pages', () => {
    signIn('AGENT');
    setup();

    expect(run(authGuard)).toBeTrue();
    expect(run(roleGuard('AGENT', 'ADMIN'))).toBeTrue();
    const refused = run(roleGuard('ADMIN')) as UrlTree;
    expect(String(refused)).toBe('/tickets');
  });
});
