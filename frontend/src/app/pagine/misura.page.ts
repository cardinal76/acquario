import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  IonBackButton,
  IonButton,
  IonButtons,
  IonContent,
  IonHeader,
  IonTitle,
  IonToolbar,
  NavController,
  ViewWillEnter,
} from '@ionic/angular/standalone';
import { Acquario, Parametro } from '../modelli';
import { leggiValori } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';

/** Data e ora di adesso come le vuole un input datetime-local, nell'ora del telefono. */
function adesso(): string {
  const ora = new Date();
  return new Date(ora.getTime() - ora.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

@Component({
  imports: [FormsModule, IonBackButton, IonButton, IonButtons, IonContent, IonHeader, IonTitle, IonToolbar],
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-buttons slot="start"><ion-back-button [defaultHref]="'/acquari/' + id()" text="" /></ion-buttons>
        <ion-title>Nuova misura</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content>
      <form class="colonna" (ngSubmit)="salva()">
        <p class="secondario">Compila solo i valori che hai misurato.</p>
        <div class="griglia">
          @for (p of campi(); track p.codice) {
            <label class="campo">
              <span>{{ p.etichetta }}{{ p.unita ? ', ' + p.unita : '' }}</span>
              <input type="text" inputmode="decimal" autocomplete="off" [name]="p.codice" [(ngModel)]="testi[p.codice]" />
            </label>
          }
        </div>
        <label class="campo">
          <span>Quando</span>
          <input type="datetime-local" name="quando" [max]="massimo" [(ngModel)]="quando" />
        </label>
        <label class="campo">
          <span>Note</span>
          <textarea name="note" rows="2" maxlength="2000" [(ngModel)]="note"></textarea>
        </label>
        @if (errore()) {
          <p class="errore" role="alert">{{ errore() }}</p>
        }
        <ion-button type="submit" expand="block" [disabled]="salvando() || !acquario()">Salva misura</ion-button>
      </form>
    </ion-content>
  `,
})
export class MisuraPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  private readonly navigazione = inject(NavController);

  readonly id = input.required<string>();
  protected readonly acquario = signal<Acquario | null>(null);
  private readonly parametri = signal<Parametro[]>([]);
  protected readonly campi = computed(() =>
    this.parametri().filter((p) => p.tipi.includes(this.acquario()?.acqua ?? 'DOLCE')),
  );
  protected readonly errore = signal<string | null>(null);
  protected readonly salvando = signal(false);

  protected testi: Record<string, string> = {};
  protected note = '';
  protected readonly massimo = adesso();
  protected quando = this.massimo;

  async ionViewWillEnter(): Promise<void> {
    try {
      const [parametri, acquario] = await Promise.all([this.api.parametri(), this.api.acquario(this.id())]);
      this.parametri.set(parametri);
      this.acquario.set(acquario);
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }

  protected async salva(): Promise<void> {
    if (this.salvando()) {
      return;
    }
    const { valori, errore } = leggiValori(this.testi, this.campi());
    if (errore || !Object.keys(valori).length) {
      this.errore.set(errore ?? 'Inserisci almeno un valore');
      return;
    }
    this.errore.set(null);
    this.salvando.set(true);
    try {
      await this.api.misura(this.id(), {
        // Non toccata, vuol dire adesso: l'ora esatta la mette il server.
        data: this.quando && this.quando !== this.massimo ? new Date(this.quando).toISOString() : undefined,
        valori,
        note: this.note.trim() || undefined,
      });
      await this.navigazione.navigateBack(['/acquari', this.id()]);
    } catch (e) {
      this.errore.set(testoErrore(e));
    } finally {
      this.salvando.set(false);
    }
  }
}
