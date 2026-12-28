import { Component, computed, input } from '@angular/core';
import { IonIcon } from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { alertCircle, checkmarkCircle, helpCircle, warning } from 'ionicons/icons';
import { Esito, Livello } from '../modelli';

const TESTI: Record<Livello | Esito | 'IGNOTO', [testo: string, icona: string]> = {
  OK: ['Va bene', 'checkmark-circle'],
  ATTENZIONE: ['Attenzione', 'warning'],
  PERICOLO: ['Da correggere', 'alert-circle'],
  ADATTA: ['Adatta', 'checkmark-circle'],
  AL_LIMITE: ['Al limite', 'warning'],
  NON_ADATTA: ['Non adatta', 'alert-circle'],
  DA_COMPLETARE: ['Mancano misure', 'help-circle'],
  IGNOTO: ['Da misurare', 'help-circle'],
};

/** Colore, icona e parola insieme: lo stato si capisce anche senza i colori. */
@Component({
  selector: 'app-stato',
  imports: [IonIcon],
  template: `
    <span class="stato" [class]="stato()">
      <ion-icon [name]="voce()[1]" aria-hidden="true" />{{ voce()[0] }}
    </span>
  `,
})
export class StatoComponent {
  readonly stato = input.required<Livello | Esito | 'IGNOTO'>();
  protected readonly voce = computed(() => TESTI[this.stato()]);

  constructor() {
    addIcons({ alertCircle, checkmarkCircle, helpCircle, warning });
  }
}
