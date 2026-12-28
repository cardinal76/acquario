import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  AlertController,
  IonBackButton,
  IonButton,
  IonButtons,
  IonContent,
  IonFooter,
  IonHeader,
  IonLabel,
  IonSegment,
  IonSegmentButton,
  IonSpinner,
  IonTitle,
  IonToolbar,
  ViewWillEnter,
} from '@ionic/angular/standalone';
import { GraficoComponent } from '../componenti/grafico.component';
import { StatoComponent } from '../componenti/stato.component';
import { Acquario, Misurazione, Parametro, Valutazione } from '../modelli';
import { conUnita, scriviNumero, testoIntervallo } from '../numeri';
import { ApiService, testoErrore } from '../servizi/api.service';

type Vista = 'acqua' | 'pesci' | 'storico';

@Component({
  imports: [
    DatePipe, FormsModule, GraficoComponent, IonBackButton, IonButton, IonButtons, IonContent, IonFooter,
    IonHeader, IonLabel, IonSegment, IonSegmentButton, IonSpinner, IonTitle, IonToolbar, RouterLink, StatoComponent,
  ],
  templateUrl: './acquario.page.html',
  styleUrl: './acquario.page.scss',
})
export class AcquarioPage implements ViewWillEnter {
  private readonly api = inject(ApiService);
  private readonly avvisi = inject(AlertController);

  readonly id = input.required<string>();
  protected readonly vista = signal<Vista>('acqua');
  protected readonly acquario = signal<Acquario | null>(null);
  protected readonly valutazione = signal<Valutazione | null>(null);
  protected readonly misure = signal<Misurazione[]>([]);
  protected readonly parametri = signal<Parametro[]>([]);
  protected readonly errore = signal<string | null>(null);
  protected readonly scelta = signal<string | null>(null);

  protected readonly testoIntervallo = testoIntervallo;
  protected readonly numero = scriviNumero;

  private readonly perCodice = computed(
    () => new Map(this.parametri().map((p) => [p.codice, p] as const)),
  );

  /** I parametri misurati almeno una volta, nell'ordine del modulo. */
  protected readonly misurati = computed(() =>
    this.parametri().filter((p) => this.misure().some((m) => m.valori[p.codice] != null)),
  );
  protected readonly nelGrafico = computed(
    () => this.misurati().find((p) => p.codice === this.scelta()) ?? this.misurati()[0],
  );
  protected readonly punti = computed(() => {
    const codice = this.nelGrafico()?.codice;
    return this.misure()
      .filter((m) => codice && m.valori[codice] != null)
      .map((m) => ({ data: m.data, valore: m.valori[codice!] }))
      .reverse();
  });
  protected readonly fascia = computed(
    () => this.valutazione()?.parametri.find((s) => s.parametro === this.nelGrafico()?.codice)?.obiettivo,
  );
  protected readonly gruppi = computed(() => {
    const pesci = this.valutazione()?.pesci ?? [];
    return [
      { titolo: 'In questo acquario', pesci: pesci.filter((p) => p.quantita > 0) },
      { titolo: 'Altri pesci della tua lista', pesci: pesci.filter((p) => p.quantita === 0) },
    ].filter((g) => g.pesci.length);
  });

  async ionViewWillEnter(): Promise<void> {
    this.errore.set(null);
    try {
      const [parametri, acquario, valutazione, misure] = await Promise.all([
        this.api.parametri(),
        this.api.acquario(this.id()),
        this.api.valutazione(this.id()),
        this.api.misurazioni(this.id()),
      ]);
      this.parametri.set(parametri);
      this.acquario.set(acquario);
      this.valutazione.set(valutazione);
      this.misure.set(misure);
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }

  protected parametro(codice: string): Parametro | undefined {
    return this.perCodice().get(codice);
  }

  protected nome(codice: string): string {
    return this.parametro(codice)?.etichetta ?? codice;
  }

  protected valore(codice: string, valore: number): string {
    return conUnita(valore, this.parametro(codice));
  }

  protected elenco(codici: string[]): string {
    return codici.map((c) => this.nome(c)).join(', ');
  }

  protected righe(misura: Misurazione): string {
    return this.parametri()
      .filter((p) => misura.valori[p.codice] != null)
      .map((p) => `${p.etichetta} ${conUnita(misura.valori[p.codice], p)}`)
      .join(' · ');
  }

  protected async elimina(misura: Misurazione): Promise<void> {
    const avviso = await this.avvisi.create({
      header: 'Eliminare questa misura?',
      message: this.righe(misura),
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
      await this.api.eliminaMisura(this.id(), misura.id);
      await this.ionViewWillEnter();
    } catch (errore) {
      this.errore.set(testoErrore(errore));
    }
  }
}
