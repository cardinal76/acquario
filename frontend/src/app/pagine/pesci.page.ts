import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  IonButton,
  IonContent,
  IonHeader,
  IonSpinner,
  IonTitle,
  IonToolbar,
  ViewWillEnter,
} from '@ionic/angular/standalone';
import { EsitoImportazione, Parametro, Pesce } from '../modelli';
import { testoIntervallo } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';

@Component({
  imports: [FormsModule, IonButton, IonContent, IonHeader, IonSpinner, IonTitle, IonToolbar, RouterLink],
  template: `
    <ion-header><ion-toolbar><ion-title>I tuoi pesci</ion-title></ion-toolbar></ion-header>
    <ion-content>
      <div class="colonna">
        @if (errore()) {
          <p class="errore" role="alert">{{ errore() }}</p>
        }
        @if (esito(); as e) {
          <div class="riquadro" role="status">
            <h3>{{ riassunto(e) }}</h3>
            @if (e.errori.length) {
              <p>Queste righe non sono entrate. Correggile nel file e ricaricalo: i pesci già presenti si aggiornano.</p>
              <ul>
                @for (testo of e.errori; track testo) {
                  <li>{{ testo }}</li>
                }
              </ul>
            }
          </div>
        }

        <div class="azioni">
          <ion-button routerLink="/pesci/nuovo">Aggiungi un pesce</ion-button>
          <ion-button fill="outline" [disabled]="importando()" (click)="file.click()">
            {{ importando() ? 'Carico…' : 'Carica da file' }}
          </ion-button>
          <input #file type="file" accept=".csv,text/csv" hidden (change)="importa(file)" />
        </div>
        <p class="secondario">
          Per caricarne molti usa un file CSV: <a href="modello-pesci.csv" download>scarica il modello</a>, compilalo con Excel e caricalo.
          I valori di esempio sono indicativi: controllali per i tuoi pesci.
        </p>

        @if (pesci().length > 8) {
          <label class="campo">
            <span>Cerca</span>
            <input type="search" [ngModel]="cerca()" (ngModelChange)="cerca.set($event)" />
          </label>
        }
        @for (p of trovati(); track p.id) {
          <a class="riquadro scheda" [routerLink]="['/pesci', p.id]">
            <h3>{{ p.nome }}</h3>
            <span class="secondario">{{ p.acqua === 'DOLCE' ? 'Acqua dolce' : 'Marino' }}</span>
            <span class="valori">{{ riga(p) }}</span>
          </a>
        } @empty {
          @if (!caricato()) {
            <div class="vuoto"><ion-spinner aria-label="Caricamento" /></div>
          } @else if (pesci().length) {
            <p>Nessun pesce con questo nome.</p>
          } @else if (!errore()) {
            <div class="vuoto">
              <h2>La lista è vuota</h2>
              <p>Per ogni pesce indica i valori dell'acqua che vuole. In ogni acquario vedrai se vanno bene.</p>
            </div>
          }
        }
      </div>
    </ion-content>
  `,
  styles: `
    .azioni { display: flex; flex-wrap: wrap; gap: 8px; }
    .scheda { display: block; color: inherit; text-decoration: none; }
    .valori { display: block; margin-top: 4px; }
  `,
})
export class PesciPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  private readonly parametri = signal<Parametro[]>([]);
  protected readonly pesci = signal<Pesce[]>([]);
  protected readonly caricato = signal(false);
  protected readonly errore = signal<string | null>(null);
  protected readonly esito = signal<EsitoImportazione | null>(null);
  protected readonly importando = signal(false);
  protected readonly cerca = signal('');
  protected readonly trovati = computed(() => {
    const testo = this.cerca().trim().toLowerCase();
    return this.pesci().filter((p) => `${p.nome} ${p.nomeScientifico ?? ''}`.toLowerCase().includes(testo));
  });

  async ionViewWillEnter(): Promise<void> {
    this.esito.set(null);
    this.errore.set(null);
    await this.carica();
  }

  protected async importa(campo: HTMLInputElement): Promise<void> {
    const file = campo.files?.[0];
    // Svuotato subito, così ricaricare lo stesso file corretto fa scattare di nuovo l'evento.
    campo.value = '';
    if (!file) {
      return;
    }
    this.importando.set(true);
    this.errore.set(null);
    this.esito.set(null);
    try {
      this.esito.set(await this.api.importaPesci(file));
      await this.carica();
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    } finally {
      this.importando.set(false);
    }
  }

  protected riassunto(e: EsitoImportazione): string {
    const parti = [
      e.nuovi && (e.nuovi === 1 ? '1 pesce aggiunto' : `${e.nuovi} pesci aggiunti`),
      e.aggiornati && (e.aggiornati === 1 ? '1 aggiornato' : `${e.aggiornati} aggiornati`),
    ].filter(Boolean);
    return parti.join(', ') || 'Nessun pesce caricato';
  }

  protected riga(p: Pesce): string {
    return this.parametri()
      .filter((d) => p.intervalli[d.codice])
      .map((d) => `${d.etichetta} ${testoIntervallo(p.intervalli[d.codice], d.unita)}`)
      .join(' · ');
  }

  private async carica(): Promise<void> {
    try {
      const [parametri, pesci] = await Promise.all([this.api.parametri(), this.api.pesci()]);
      this.parametri.set(parametri);
      this.pesci.set(pesci);
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
    this.caricato.set(true);
  }
}
