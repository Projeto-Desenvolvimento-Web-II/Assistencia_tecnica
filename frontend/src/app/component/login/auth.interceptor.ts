import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (requisicao, proximo) => {
  const token = inject(AuthService).getToken();

  if (token === null) {
    return proximo(requisicao);
  }
  if (requisicao.url.includes('/api/auth/login')) {
    return proximo(requisicao);
  }
  const reqComToken = requisicao.clone({
    setHeaders: { Authorization: 'Bearer ' + token }
  });
  return proximo(reqComToken);
};
