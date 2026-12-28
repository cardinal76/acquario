import { DatePipe } from '@angular/common';
import { Component, ElementRef, computed, inject, input, signal } from '@angular/core';
import { Intervallo } from '../modelli';
import { scriviNumero } from '../numeri';
import { scala } from './scala';

export interface Punto {
  data: string;
  valore: number;
}

const ALTEZZA = 200;
const SOPRA = 12;
const SOTTO = 26;
const SINISTRA = 44;
const DESTRA = 14;

/** Un parametro nel tempo, con la fascia dei valori buoni dietro la linea. */
@Component({
  selector: 'app-grafico',
  imports: [DatePipe],
  template: `
    <div class="cornice">
      <svg
        [attr.viewBox]="'0 0 ' + larghezza() + ' ' + altezza"
        [attr.height]="altezza"
        role="img"
        [attr.aria-label]="'Andamento di ' + nome() + '; i valori sono nell\\'elenco sotto'"
        (pointermove)="scegli($event)"
        (pointerdown)="scegli($event)"
        (pointerleave)="scelto.set(null)"
      >
        @if (disegno(); as d) {
          @if (d.fascia; as f) {
            <rect class="fascia" [attr.x]="sinistra" [attr.y]="f.y" [attr.width]="d.destra - sinistra" [attr.height]="f.h" />
          }
          @for (t of d.tacche; track t.testo) {
            <line class="griglia-riga" [attr.x1]="sinistra" [attr.x2]="d.destra" [attr.y1]="t.y" [attr.y2]="t.y" />
            <text class="asse" [attr.x]="sinistra - 8" [attr.y]="t.y + 4" text-anchor="end">{{ t.testo }}</text>
          }
          <path class="linea" [attr.d]="d.percorso" />
          @for (p of d.punti; track $index) {
            <circle class="punto" [class.attivo]="scelto() === $index" [attr.cx]="p.x" [attr.cy]="p.y" [attr.r]="scelto() === $index ? 6 : 4" />
          }
          <text class="asse" [attr.x]="sinistra" [attr.y]="altezza - 6">{{ d.punti[0].data | date: 'd MMM' }}</text>
          @if (d.punti.length > 1) {
            <text class="asse" [attr.x]="d.destra" [attr.y]="altezza - 6" text-anchor="end">
              {{ d.punti[d.punti.length - 1].data | date: 'd MMM' }}
            </text>
          }
        }
      </svg>
      @if (evidenza(); as e) {
        <div class="etichetta" [style.left.px]="e.x" [class.verso-sinistra]="e.x > larghezza() / 2">
          <strong>{{ e.testo }} {{ unita() }}</strong>
          <span>{{ e.data | date: 'd MMM y, HH:mm' }}</span>
        </div>
      }
    </div>
    @if (fascia()) {
      <p class="secondario legenda"><span class="campione"></span>Valori buoni per questa vasca</p>
    }
  `,
  styles: `
    .cornice { position: relative; }
    svg { display: block; width: 100%; touch-action: pan-y; }
    .fascia { fill: var(--fascia); }
    .griglia-riga { stroke: var(--bordo); stroke-width: 1; }
    .asse { fill: var(--testo-2); font-size: 12px; }
    .linea { fill: none; stroke: var(--ion-color-primary); stroke-width: 2; stroke-linejoin: round; }
    .punto { fill: var(--ion-color-primary); stroke: var(--superficie); stroke-width: 2; }
    .etichetta {
      position: absolute; top: 0; margin-left: 10px; padding: 6px 10px; pointer-events: none;
      background: var(--superficie); border: 1px solid var(--bordo); border-radius: 8px;
      font-size: 0.8125rem; white-space: nowrap;
    }
    .etichetta strong, .etichetta span { display: block; }
    .etichetta span { color: var(--testo-2); }
    .verso-sinistra { transform: translateX(-100%); margin-left: -10px; }
    .legenda { display: flex; align-items: center; gap: 8px; margin: 8px 0 0; }
    .campione { width: 18px; height: 12px; border-radius: 3px; background: var(--fascia); }
  `,
})
export class GraficoComponent {
  readonly nome = input.required<string>();
  readonly unita = input('');
  /** Dal più vecchio al più nuovo. */
  readonly punti = input.required<Punto[]>();
  readonly fascia = input<Intervallo | undefined>();

  protected readonly altezza = ALTEZZA;
  protected readonly sinistra = SINISTRA;
  protected readonly larghezza = signal(320);
  protected readonly scelto = signal<number | null>(null);

  protected readonly disegno = computed(() => {
    const punti = this.punti();
    if (!punti.length) {
      return null;
    }
    const destra = this.larghezza() - DESTRA;
    const fascia = this.fascia();
    const s = scala(punti.map((p) => p.valore), fascia);
    const y = (v: number) =>
      SOPRA + ((s.max - v) / (s.max - s.min)) * (ALTEZZA - SOPRA - SOTTO);
    const tempi = punti.map((p) => Date.parse(p.data));
    const inizio = tempi[0];
    const durata = tempi[tempi.length - 1] - inizio;
    const x = (t: number) =>
      durata ? SINISTRA + 8 + ((t - inizio) / durata) * (destra - SINISTRA - 16) : (SINISTRA + destra) / 2;
    const disegnati = punti.map((p, i) => ({ ...p, x: x(tempi[i]), y: y(p.valore) }));
    const alto = y(fascia?.max ?? s.max);
    return {
      destra,
      tacche: s.tacche.map((t) => ({ y: y(t), testo: scriviNumero(t, 3) })),
      punti: disegnati,
      percorso: disegnati.map((p, i) => `${i ? 'L' : 'M'}${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(''),
      fascia: fascia && { y: alto, h: Math.max(2, y(fascia.min ?? s.min) - alto) },
    };
  });

  protected readonly evidenza = computed(() => {
    const p = this.disegno()?.punti[this.scelto() ?? -1];
    return p && { x: p.x, data: p.data, testo: scriviNumero(p.valore) };
  });

  constructor() {
    const elemento = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
    elemento.style.display = 'block';
    new ResizeObserver(([voce]) => {
      if (voce.contentRect.width) {
        this.larghezza.set(Math.round(voce.contentRect.width));
      }
    }).observe(elemento);
  }

  /** Il punto più vicino in orizzontale: non serve centrare il cerchietto col dito. */
  protected scegli(evento: PointerEvent): void {
    const punti = this.disegno()?.punti ?? [];
    const x = evento.clientX - (evento.currentTarget as Element).getBoundingClientRect().left;
    let vicino = 0;
    punti.forEach((p, i) => {
      if (Math.abs(p.x - x) < Math.abs(punti[vicino].x - x)) {
        vicino = i;
      }
    });
    this.scelto.set(punti.length ? vicino : null);
  }
}
