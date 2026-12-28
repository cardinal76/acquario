import { Intervallo } from '../modelli';

/**
 * L'asse verticale: comprende i valori e, se vicina, la fascia dei valori
 * buoni; le tacche cadono su numeri tondi.
 */
export function scala(valori: number[], fascia?: Intervallo): { min: number; max: number; tacche: number[] } {
  let min = Math.min(...valori);
  let max = Math.max(...valori);
  for (const estremo of [fascia?.min, fascia?.max]) {
    if (estremo != null) {
      min = Math.min(min, estremo);
      max = Math.max(max, estremo);
    }
  }
  if (min === max) {
    const agio = Math.abs(min) * 0.1 || 1;
    min -= agio;
    max += agio;
  }
  const grezzo = (max - min) / 3;
  const potenza = 10 ** Math.floor(Math.log10(grezzo));
  const passo = potenza * ([1, 2, 5, 10].find((m) => m * potenza >= grezzo - 1e-12) ?? 10);
  const basso = Math.floor(min / passo + 1e-9);
  const alto = Math.ceil(max / passo - 1e-9);
  const tacche: number[] = [];
  for (let i = basso; i <= alto; i++) {
    tacche.push(Number((i * passo).toPrecision(12)));
  }
  // Nessun parametro va sotto zero.
  const positive = Math.min(...valori) >= 0 ? tacche.filter((t) => t >= 0) : tacche;
  return { min: positive[0], max: positive[positive.length - 1], tacche: positive };
}
