import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly url = 'http://localhost:8080/api/auth/login';
  private readonly chave = 'token';

  readonly logado = signal<boolean>(localStorage.getItem('token') !== null);

  login(email: string, senha: string) {
    return this.http.post<{ token: string }>(this.url, { email, senha }).pipe(
      tap(resposta => {
        localStorage.setItem(this.chave, resposta.token);
        this.logado.set(true);
      })
    );
  }

  logout() {
    localStorage.removeItem(this.chave);
    this.logado.set(false);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return localStorage.getItem(this.chave);
  }
}