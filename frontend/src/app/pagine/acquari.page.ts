import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  IonButton,
  IonButtons,
  IonContent,
  IonHeader,
  IonSpinner,
  IonTitle,
  IonToolbar,
  ViewWillEnter,
} from '@ionic/angular/standalone';
import { StatoComponent } from '../componenti/stato.component';
import { Acquario, Valutazione } from '../modelli';
import { scriviNumero } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';
import { AutenticazioneService } from '../servizi/autenticazione.service';

@Component({
  imports: [IonButton, IonButtons, IonContent, IonHeader, IonSpinner, IonTitle, IonToolbar, RouterLink, StatoComponent],
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-title>I tuoi acquari</ion-title>
        <ion-buttons slot="end"><ion-button (click)="autenticazione.esci()">Esci</ion-button></ion-buttons>
      </ion-toolbar>
    </ion-header>
    <ion-content>
      <div class="colonna">
        @if (errore()) {
          <p class="errore" role="alert">{{ errore() }}</p>
        }
        @for (voce of voci(); track voce.acquario.id) {
          <a class="riquadro scheda" [routerLink]="['/acquari', voce.acquario.id]">
            <span class="testata">
              <h3>{{ voce.acquario.nome }}</h3>
              <app-stato [stato]="voce.valutazione?.livello ?? 'IGNOTO'" />
            </span>
            <span class="secondario">
              {{ voce.acquario.acqua === 'DOLCE' ? 'Acqua dolce' : 'Marino' }}, {{ numero(voce.acquario.litri) }} litri
            </span>
            @if (voce.valutazione?.correzioni?.length) {
              <span class="da-fare">{{ daFare(voce.valutazione!) }}</span>
            }
          </a>
        } @empty {
          @if (caricato()) {
            @if (!errore()) {
              <div class="vuoto">
                <h2>Aggiungi il tuo acquario</h2>
                <p>Bastano il nome e i litri. Poi inserisci i valori dei test e vedi se l'acqua va bene.</p>
                <ion-button routerLink="/acquari/nuovo">Aggiungi un acquario</ion-button>
              </div>
            }
          } @else {
            <div class="vuoto"><ion-spinner aria-label="Caricamento" /></div>
          }
        }
        @if (voci().length) {
          <ion-button fill="outline" expand="block" routerLink="/acquari/nuovo">Aggiungi un acquario</ion-button>
        }
      </div>
    </ion-content>
  `,
  styles: `
    .scheda { display: block; color: inherit; text-decoration: none; }
    .da-fare { display: block; margin-top: 8px; }
  `,
})
export class AcquariPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  protected readonly autenticazione = inject(AutenticazioneService);
  protected readonly voci = signal<{ acquario: Acquario; valutazione?: Valutazione }[]>([]);
  protected readonly caricato = signal(false);
  protected readonly errore = signal<string | null>(null);
  protected readonly numero = scriviNumero;

  async ionViewWillEnter(): Promise<void> {
    this.errore.set(null);
    try {
      const acquari = await this.api.acquari();
      const valutazioni = await Promise.all(
        acquari.map((a) => this.api.valutazione(a.id).catch(() => undefined)),
      );
      this.voci.set(acquari.map((acquario, i) => ({ acquario, valutazione: valutazioni[i] })));
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
    this.caricato.set(true);
  }

  protected daFare(v: Valutazione): string {
    const altre = v.correzioni.length - 1;
    const prima = v.correzioni[0].titolo;
    return altre === 0 ? prima : `${prima} e ${altre === 1 ? "un'altra correzione" : `altre ${altre} correzioni`}`;
  }
}
