import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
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
import { Intervallo, Parametro, TipoAcqua } from '../modelli';
import { leggiNumero, leggiValori, scriviNumero } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';

/** I veleni devono essere a zero per tutti: non si chiedono pesce per pesce. */
const UGUALI_PER_TUTTI = ['AMMONIO', 'NITRITI', 'CLORO', 'FOSFATI'];

@Component({
  imports: [FormsModule, IonBackButton, IonButton, IonButtons, IonContent, IonHeader, IonTitle, IonToolbar],
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-buttons slot="start"><ion-back-button defaultHref="/pesci" text="" /></ion-buttons>
        <ion-title>{{ id() ? 'Modifica pesce' : 'Nuovo pesce' }}</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content>
      <form class="colonna" (ngSubmit)="salva()">
        <label class="campo">
          <span>Nome</span>
          <input name="nome" maxlength="100" autocomplete="off" [(ngModel)]="nome" />
        </label>
        <label class="campo">
          <span>Nome scientifico (facoltativo)</span>
          <input name="scientifico" maxlength="150" autocomplete="off" autocapitalize="off" [(ngModel)]="nomeScientifico" />
        </label>
        <label class="campo">
          <span>Tipo di acqua</span>
          <select name="acqua" [ngModel]="acqua()" (ngModelChange)="acqua.set($event)">
            <option value="DOLCE">Dolce</option>
            <option value="MARINO">Marina</option>
          </select>
        </label>

        <h2>L'acqua che vuole</h2>
        <p class="secondario">Lascia vuoto quello che non sai. Ammonio, nitriti e cloro devono essere a zero per tutti: li controlla l'app.</p>
        @for (p of campi(); track p.codice) {
          <fieldset class="estremi">
            <legend>{{ p.etichetta }}{{ p.unita ? ', ' + p.unita : '' }}</legend>
            <input type="text" inputmode="decimal" autocomplete="off" placeholder="da" [name]="p.codice + '-min'" [(ngModel)]="min[p.codice]" [attr.aria-label]="p.etichetta + ', minimo'" />
            <input type="text" inputmode="decimal" autocomplete="off" placeholder="a" [name]="p.codice + '-max'" [(ngModel)]="max[p.codice]" [attr.aria-label]="p.etichetta + ', massimo'" />
          </fieldset>
        }

        <h2>La vasca</h2>
        <div class="griglia">
          <label class="campo">
            <span>Litri minimi</span>
            <input name="litri" inputmode="numeric" autocomplete="off" [(ngModel)]="litri" />
          </label>
          <label class="campo">
            <span>Gruppo minimo</span>
            <input name="gruppo" inputmode="numeric" autocomplete="off" [(ngModel)]="gruppo" />
          </label>
        </div>
        <label class="campo">
          <span>Note</span>
          <textarea name="note" rows="2" maxlength="2000" [(ngModel)]="note"></textarea>
        </label>

        @if (errore()) {
          <p class="errore" role="alert">{{ errore() }}</p>
        }
        <ion-button type="submit" expand="block" [disabled]="salvando() || !pronto()">Salva pesce</ion-button>
        @if (id()) {
          <ion-button type="button" expand="block" fill="clear" color="danger" (click)="elimina()">Elimina pesce</ion-button>
        }
      </form>
    </ion-content>
  `,
  styles: `
    .estremi { display: grid; grid-template-columns: 1fr 1fr; gap: 0 12px; border: 0; margin: 0 0 14px; padding: 0; min-width: 0; }
    .estremi legend { font-size: 0.875rem; font-weight: 550; margin-bottom: 4px; padding: 0; }
  `,
})
export class PesceModuloPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  private readonly navigazione = inject(NavController);
  private readonly avvisi = inject(AlertController);

  readonly id = input<string>();
  protected readonly acqua = signal<TipoAcqua>('DOLCE');
  private readonly parametri = signal<Parametro[]>([]);
  protected readonly campi = computed(() =>
    this.parametri().filter((p) => !UGUALI_PER_TUTTI.includes(p.codice) && p.tipi.includes(this.acqua())),
  );
  protected readonly errore = signal<string | null>(null);
  protected readonly salvando = signal(false);
  protected readonly pronto = signal(false);

  protected nome = '';
  protected nomeScientifico = '';
  protected litri = '';
  protected gruppo = '';
  protected note = '';
  protected min: Record<string, string> = {};
  protected max: Record<string, string> = {};
  /** Arrivati da un file, qui non si vedono: si conservano come sono. */
  private nascosti: Record<string, Intervallo> = {};

  async ionViewWillEnter(): Promise<void> {
    try {
      const id = this.id();
      const [parametri, pesce] = await Promise.all([this.api.parametri(), id ? this.api.pesce(id) : null]);
      this.parametri.set(parametri);
      if (pesce) {
        this.nome = pesce.nome;
        this.nomeScientifico = pesce.nomeScientifico ?? '';
        this.acqua.set(pesce.acqua);
        this.litri = scriviNumero(pesce.litriMinimi);
        this.gruppo = scriviNumero(pesce.gruppoMinimo);
        this.note = pesce.note ?? '';
        for (const [codice, intervallo] of Object.entries(pesce.intervalli)) {
          if (UGUALI_PER_TUTTI.includes(codice)) {
            this.nascosti[codice] = intervallo;
          }
          this.min[codice] = scriviNumero(intervallo.min);
          this.max[codice] = scriviNumero(intervallo.max);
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
    const minimi = leggiValori(this.min, this.campi());
    const massimi = leggiValori(this.max, this.campi());
    const litri = leggiNumero(this.litri);
    const gruppo = leggiNumero(this.gruppo);
    const intervalli: Record<string, Intervallo> = { ...this.nascosti };
    for (const { codice } of this.campi()) {
      const min = minimi.valori[codice];
      const max = massimi.valori[codice];
      if (min != null || max != null) {
        intervalli[codice] = { min, max };
      }
    }
    const intero = (n: number | null) => n === null || (Number.isInteger(n) && n > 0);
    const problema = !this.nome.trim()
      ? 'Scrivi il nome del pesce'
      : (minimi.errore ??
        massimi.errore ??
        (!intero(litri) || !intero(gruppo)
          ? 'Litri minimi e gruppo minimo devono essere numeri interi'
          : undefined));
    if (problema) {
      this.errore.set(problema);
      return;
    }
    this.errore.set(null);
    this.salvando.set(true);
    try {
      await this.api.salvaPesce(this.id() ?? null, {
        nome: this.nome,
        nomeScientifico: this.nomeScientifico,
        acqua: this.acqua(),
        intervalli,
        litriMinimi: litri,
        gruppoMinimo: gruppo,
        note: this.note,
      });
      await this.navigazione.navigateBack('/pesci');
    } catch (e) {
      this.errore.set(testoErrore(e));
    } finally {
      this.salvando.set(false);
    }
  }

  protected async elimina(): Promise<void> {
    const avviso = await this.avvisi.create({
      header: `Eliminare ${this.nome}?`,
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
      await this.api.eliminaPesce(this.id()!);
      await this.navigazione.navigateBack('/pesci');
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }
}
