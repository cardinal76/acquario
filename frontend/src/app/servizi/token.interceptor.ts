import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AutenticazioneService } from './autenticazione.service';

/** Il token va solo alle nostre API, mai ad altri indirizzi. */
export const tokenInterceptor: HttpInterceptorFn = (richiesta, prosegui) => {
  if (!richiesta.url.startsWith('/api/')) {
    return prosegui(richiesta);
  }
  return from(inject(AutenticazioneService).token()).pipe(
    switchMap((token) =>
      prosegui(
        token ? richiesta.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : richiesta,
      ),
    ),
  );
};
