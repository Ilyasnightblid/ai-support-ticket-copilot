import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Metrics, NewUser, User } from './models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  metrics(): Observable<Metrics> {
    return this.http.get<Metrics>('/api/metrics');
  }

  users(): Observable<User[]> {
    return this.http.get<User[]>('/api/users');
  }

  staff(): Observable<User[]> {
    return this.http.get<User[]>('/api/users/staff');
  }

  createUser(user: NewUser): Observable<User> {
    return this.http.post<User>('/api/users', user);
  }

  setEnabled(id: number, enabled: boolean): Observable<User> {
    return this.http.put<User>(`/api/users/${id}/enabled`, { enabled });
  }
}
