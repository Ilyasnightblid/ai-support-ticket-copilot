import { HttpInterceptorFn } from '@angular/common/http';
import { mockApiInterceptor } from './mock-api.interceptor';

export const demoMode = true;
export const demoInterceptors: HttpInterceptorFn[] = [mockApiInterceptor];
