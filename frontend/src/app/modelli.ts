export type TipoAcqua = 'DOLCE' | 'MARINO';
export type Livello = 'OK' | 'ATTENZIONE' | 'PERICOLO';
export type Esito = 'ADATTA' | 'AL_LIMITE' | 'NON_ADATTA' | 'DA_COMPLETARE';
/** Il codice di un parametro (PH, KH, ...): l'elenco lo dà il backend. */
export type Codice = string;

export interface Parametro {
  codice: Codice;
  etichetta: string;
  unita: string;
  minimo: number;
  massimo: number;
  passo: number;
  tipi: TipoAcqua[];
}

export interface Intervallo {
  min?: number | null;
  max?: number | null;
}

export interface Ospite {
  specieId: string;
  quantita: number;
}

export interface DatiAcquario {
  nome: string;
  acqua: TipoAcqua;
  litri: number;
  acquaCambi: Record<Codice, number>;
  pesci: Ospite[];
  note?: string;
}

export interface Acquario extends DatiAcquario {
  id: string;
}

export interface Misurazione {
  id: string;
  data: string;
  valori: Record<Codice, number>;
  note?: string;
}

export interface DatiPesce {
  nome: string;
  nomeScientifico?: string;
  acqua: TipoAcqua;
  intervalli: Record<Codice, Intervallo>;
  litriMinimi?: number | null;
  gruppoMinimo?: number | null;
  note?: string;
}

export interface Pesce extends DatiPesce {
  id: string;
}

export interface StatoParametro {
  parametro: Codice;
  valore: number;
  data: string;
  scaduto: boolean;
  livello: Livello;
  messaggio: string;
  obiettivo?: Intervallo;
}

export interface GiudizioPesce {
  specieId: string;
  nome: string;
  nomeScientifico?: string;
  quantita: number;
  esito: Esito;
  motivi: string[];
  mancanti: Codice[];
  avvisiVasca: string[];
}

export interface Correzione {
  parametro: Codice;
  urgente: boolean;
  titolo: string;
  perche: string;
  passi: string[];
  avvertenze: string[];
}

export interface Valutazione {
  livello?: Livello;
  parametri: StatoParametro[];
  ammoniacaLibera?: number;
  co2?: number;
  pesci: GiudizioPesce[];
  incompatibilita: string[];
  correzioni: Correzione[];
}

export interface EsitoImportazione {
  nuovi: number;
  aggiornati: number;
  errori: string[];
}
