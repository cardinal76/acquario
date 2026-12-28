import { Intervallo, Parametro } from './modelli';

/**
 * Un numero scritto a mano, con la virgola o con il punto. Vuoto è `null`,
 * qualcosa che non è un numero è `NaN`.
 */
export function leggiNumero(testo: string | number | null | undefined): number | null {
  const pulito = String(testo ?? '').trim().replace(',', '.');
  if (pulito === '') {
    return null;
  }
  return /^-?\d*\.?\d+$|^-?\d+\.$/.test(pulito) ? Number(pulito) : NaN;
}

export function scriviNumero(valore: number | null | undefined, decimali = 2): string {
  return valore == null
    ? ''
    : valore.toLocaleString('it-IT', { maximumFractionDigits: decimali, useGrouping: false });
}

export function conUnita(valore: number, parametro?: Parametro): string {
  return `${scriviNumero(valore)} ${parametro?.unita ?? ''}`.trim();
}

export function testoIntervallo(intervallo: Intervallo, unita = ''): string {
  const { min, max } = intervallo;
  const testo =
    min == null
      ? `max ${scriviNumero(max)}`
      : max == null
        ? `min ${scriviNumero(min)}`
        : `${scriviNumero(min)}–${scriviNumero(max)}`;
  return `${testo} ${unita}`.trim();
}

/**
 * I valori di un modulo, tolti i vuoti. Se uno non è un numero o non è
 * possibile, l'errore dice quale.
 */
export function leggiValori(
  testi: Record<string, string>,
  parametri: Parametro[],
): { valori: Record<string, number>; errore?: string } {
  const valori: Record<string, number> = {};
  for (const p of parametri) {
    const valore = leggiNumero(testi[p.codice]);
    if (valore === null) {
      continue;
    }
    if (!(valore >= p.minimo && valore <= p.massimo)) {
      return {
        valori,
        errore: `${p.etichetta}: scrivi un numero fra ${scriviNumero(p.minimo)} e ${scriviNumero(p.massimo)}`,
      };
    }
    valori[p.codice] = valore;
  }
  return { valori };
}
