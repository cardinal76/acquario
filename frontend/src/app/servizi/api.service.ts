import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import {
  Acquario,
  DatiAcquario,
  DatiPesce,
  EsitoImportazione,
  Misurazione,
  Parametro,
  Pesce,
  Valutazione,
} from '../modelli';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private elencoParametri: Promise<Parametro[]> | null = null;

  /** Non cambiano finché l'app è aperta: si chiedono una volta. */
  parametri(): Promise<Parametro[]> {
    this.elencoParametri ??= this.leggi<Parametro[]>('/api/parametri').catch((errore) => {
      this.elencoParametri = null;
      throw errore;
    });
    return this.elencoParametri;
  }

  acquari = () => this.leggi<Acquario[]>('/api/acquari');
  acquario = (id: string) => this.leggi<Acquario>(`/api/acquari/${id}`);
  valutazione = (id: string) => this.leggi<Valutazione>(`/api/acquari/${id}/valutazione`);
  misurazioni = (id: string) => this.leggi<Misurazione[]>(`/api/acquari/${id}/misurazioni`);

  salvaAcquario(id: string | null, dati: DatiAcquario): Promise<Acquario> {
    return firstValueFrom(
      id
        ? this.http.put<Acquario>(`/api/acquari/${id}`, dati)
        : this.http.post<Acquario>('/api/acquari', dati),
    );
  }

  eliminaAcquario = (id: string) => firstValueFrom(this.http.delete(`/api/acquari/${id}`));

  misura = (id: string, dati: { data?: string; valori: Record<string, number>; note?: string }) =>
    firstValueFrom(this.http.post<Misurazione>(`/api/acquari/${id}/misurazioni`, dati));

  eliminaMisura = (id: string, misuraId: string) =>
    firstValueFrom(this.http.delete(`/api/acquari/${id}/misurazioni/${misuraId}`));

  pesci = () => this.leggi<Pesce[]>('/api/specie');
  pesce = (id: string) => this.leggi<Pesce>(`/api/specie/${id}`);

  salvaPesce(id: string | null, dati: DatiPesce): Promise<Pesce> {
    return firstValueFrom(
      id
        ? this.http.put<Pesce>(`/api/specie/${id}`, dati)
        : this.http.post<Pesce>('/api/specie', dati),
    );
  }

  eliminaPesce = (id: string) => firstValueFrom(this.http.delete(`/api/specie/${id}`));

  importaPesci(file: File): Promise<EsitoImportazione> {
    const corpo = new FormData();
    corpo.append('file', file);
    return firstValueFrom(this.http.post<EsitoImportazione>('/api/specie/importa', corpo));
  }

  private leggi<T>(url: string): Promise<T> {
    return firstValueFrom(this.http.get<T>(url));
  }
}

/** Il messaggio del backend se c'è, altrimenti uno che dica cosa fare. */
export function testoErrore(errore: unknown): string {
  if (errore instanceof HttpErrorResponse) {
    if (typeof errore.error?.errore === 'string') {
      return errore.error.errore;
    }
    if (errore.status === 0 || errore.status === 504) {
      return navigator.onLine
        ? 'Il server non risponde. Riprova fra poco.'
        : 'Sei senza rete. Riprova quando torna la connessione.';
    }
  }
  return 'Qualcosa non ha funzionato. Riprova fra poco.';
}
