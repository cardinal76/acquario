import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  AlertController,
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
import { Ospite, Parametro, Pesce, TipoAcqua } from '../modelli';
import { leggiNumero, leggiValori, scriviNumero } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';

/** Dell'acqua nuova servono solo i valori che entrano nei calcoli. */
const PER_I_CAMBI = ['PH', 'KH', 'GH', 'CONDUCIBILITA', 'NITRATI', 'NITRITI', 'AMMONIO', 'FOSFATI'];

@Component({
  imports: [FormsModule, IonBackButton, IonButton, IonButtons, IonContent, IonHeader, IonTitle, IonToolbar, RouterLink],
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-buttons slot="start">
          <ion-back-button [defaultHref]="id() ? '/acquari/' + id() : '/acquari'" text="" />
        </ion-buttons>
        <ion-title>{{ id() ? 'Modifica acquario' : 'Nuovo acquario' }}</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content>
      <form class="colonna" (ngSubmit)="salva()">
        <label class="campo">
          <span>Nome</span>
          <input name="nome" maxlength="100" autocomplete="off" placeholder="Salotto" [(ngModel)]="nome" />
        </label>
        <div class="griglia">
          <label class="campo">
            <span>Tipo di acqua</span>
            <select name="acqua" [ngModel]="acqua()" (ngModelChange)="acqua.set($event)">
              <option value="DOLCE">Dolce</option>
              <option value="MARINO">Marina</option>
            </select>
          </label>
          <label class="campo">
            <span>Litri netti</span>
            <input name="litri" inputmode="decimal" autocomplete="off" [(ngModel)]="litri" />
          </label>
        </div>
        <p class="secondario">
          Litri netti: l'acqua che c'è davvero, tolti fondo e arredi. Di solito l'85% di quelli dichiarati. Le dosi si calcolano su questi.
        </p>

        <h2>Pesci in vasca</h2>
        @if (adatti().length) {
          @for (p of adatti(); track p.id) {
            <label class="pesce">
              <span>{{ p.nome }}</span>
              <input
                type="number" inputmode="numeric" min="0" step="1" placeholder="0"
                [name]="'pesce-' + p.id" [(ngModel)]="quantita[p.id]" [attr.aria-label]="'Quanti ' + p.nome"
              />
            </label>
          }
        } @else {
          <p class="secondario">
            Nella tua lista non ci sono ancora pesci per questo tipo di acqua. <a routerLink="/pesci">Aggiungili qui</a>, poi torna a indicare quanti ne hai.
          </p>
        }

        <h2>Acqua per i cambi</h2>
        <p class="secondario">
          I valori dell'acqua nuova, di solito quella del rubinetto. Facoltativi: servono a calcolare quanta cambiarne.
        </p>
        <div class="griglia">
          @for (p of campi(); track p.codice) {
            <label class="campo">
              <span>{{ p.etichetta }}{{ p.unita ? ', ' + p.unita : '' }}</span>
              <input type="text" inputmode="decimal" autocomplete="off" [name]="p.codice" [(ngModel)]="testi[p.codice]" />
            </label>
          }
        </div>
        <label class="campo">
          <span>Note</span>
          <textarea name="note" rows="2" maxlength="2000" [(ngModel)]="note"></textarea>
        </label>

        @if (errore()) {
          <p class="errore" role="alert">{{ errore() }}</p>
        }
        <ion-button type="submit" expand="block" [disabled]="salvando() || !pronto()">Salva acquario</ion-button>
        @if (id()) {
          <ion-button type="button" expand="block" fill="clear" color="danger" (click)="elimina()">Elimina acquario</ion-button>
        }
      </form>
    </ion-content>
  `,
  styles: `
    .pesce { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 6px 0; border-bottom: 1px solid var(--bordo); }
    .pesce input {
      width: 84px; min-height: 44px; padding: 8px 12px; text-align: right; font: inherit; font-size: 1rem;
      color: inherit; background: var(--superficie); border: 1px solid var(--bordo); border-radius: 8px;
    }
  `,
})
export class AcquarioModuloPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  private readonly navigazione = inject(NavController);
  private readonly avvisi = inject(AlertController);

  readonly id = input<string>();
  protected readonly acqua = signal<TipoAcqua>('DOLCE');
  private readonly parametri = signal<Parametro[]>([]);
  private readonly pesci = signal<Pesce[]>([]);
  protected readonly campi = computed(() =>
    this.parametri().filter((p) => PER_I_CAMBI.includes(p.codice) && p.tipi.includes(this.acqua())),
  );
  protected readonly adatti = computed(() => this.pesci().filter((p) => p.acqua === this.acqua()));
  protected readonly errore = signal<string | null>(null);
  protected readonly salvando = signal(false);
  protected readonly pronto = signal(false);

  protected nome = '';
  protected litri = '';
  protected note = '';
  protected testi: Record<string, string> = {};
  protected quantita: Record<string, number | null> = {};

  async ionViewWillEnter(): Promise<void> {
    try {
      const id = this.id();
      const [parametri, pesci, acquario] = await Promise.all([
        this.api.parametri(),
        this.api.pesci(),
        id && !this.pronto() ? this.api.acquario(id) : null,
      ]);
      this.parametri.set(parametri);
      this.pesci.set(pesci);
      // Solo la prima volta: tornando dalla pagina dei pesci non si perde quello che si è scritto.
      if (acquario) {
        this.nome = acquario.nome;
        this.acqua.set(acquario.acqua);
        this.litri = scriviNumero(acquario.litri);
        this.note = acquario.note ?? '';
        for (const [codice, valore] of Object.entries(acquario.acquaCambi)) {
          this.testi[codice] = scriviNumero(valore);
        }
        for (const ospite of acquario.pesci) {
          this.quantita[ospite.specieId] = ospite.quantita;
        }
      }
      this.pronto.set(true);
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }

  protected async salva(): Promise<void> {
    if (this.salvando()) {
      return;
    }
    const litri = leggiNumero(this.litri);
    const { valori, errore } = leggiValori(this.testi, this.campi());
    const pesci: Ospite[] = this.adatti()
      .map((p) => ({ specieId: p.id, quantita: this.quantita[p.id] ?? 0 }))
      .filter((o) => o.quantita !== 0);
    const problema = !this.nome.trim()
      ? 'Scrivi il nome dell\'acquario'
      : !(litri! > 0)
        ? 'Scrivi i litri dell\'acquario'
        : pesci.some((o) => !Number.isInteger(o.quantita) || o.quantita < 0)
          ? 'Il numero di pesci deve essere intero'
          : errore;
    if (problema) {
      this.errore.set(problema);
      return;
    }
    this.errore.set(null);
    this.salvando.set(true);
    try {
      const salvato = await this.api.salvaAcquario(this.id() ?? null, {
        nome: this.nome,
        acqua: this.acqua(),
        litri: litri!,
        acquaCambi: valori,
        pesci,
        note: this.note.trim() || undefined,
      });
      await this.navigazione.navigateBack(['/acquari', salvato.id]);
    } catch (e) {
      this.errore.set(testoErrore(e));
    } finally {
      this.salvando.set(false);
    }
  }

  protected async elimina(): Promise<void> {
    const avviso = await this.avvisi.create({
      header: 'Eliminare l\'acquario?',
      message: 'Si cancellano anche tutte le sue misure. Non si può annullare.',
      buttons: [
        { text: 'Annulla', role: 'cancel' },
        { text: 'Elimina', role: 'destructive' },
      ],
    });
    await avviso.present();
    if ((await avviso.onDidDismiss()).role !== 'destructive') {
      return;
    }
    try {
      await this.api.eliminaAcquario(this.id()!);
      await this.navigazione.navigateRoot('/acquari');
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }
}
