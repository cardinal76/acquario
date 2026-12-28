import { Parametro } from './modelli';
import { leggiNumero, leggiValori, scriviNumero, testoIntervallo } from './numeri';

const PH: Parametro = {
  codice: 'PH', etichetta: 'pH', unita: '', minimo: 3, massimo: 11, passo: 0.1, tipi: ['DOLCE'],
};

describe('numeri', () => {
  it('legge la virgola e il punto', () => {
    expect(leggiNumero('7,2')).toBe(7.2);
    expect(leggiNumero(' 7.2 ')).toBe(7.2);
    expect(leggiNumero(',5')).toBe(0.5);
    expect(leggiNumero('0')).toBe(0);
  });

  it('distingue il vuoto da quello che non è un numero', () => {
    expect(leggiNumero('')).toBeNull();
    expect(leggiNumero(undefined)).toBeNull();
    for (const testo of ['sette', '7,2,1', '-', '1e3', '.']) {
      expect(leggiNumero(testo)).withContext(testo).toBeNaN();
    }
  });

  it('scrive numeri che sa rileggere', () => {
    for (const n of [0, 0.05, 7.2, 1300]) {
      expect(leggiNumero(scriviNumero(n))).toBe(n);
    }
  });

  it('scrive gli intervalli aperti', () => {
    expect(testoIntervallo({ min: 6, max: 7.5 })).toBe('6–7,5');
    expect(testoIntervallo({ max: 25 }, 'mg/l')).toBe('max 25 mg/l');
    expect(testoIntervallo({ min: 0 })).toBe('min 0');
  });

  it('salta i vuoti e ferma i valori impossibili', () => {
    expect(leggiValori({ PH: '' }, [PH])).toEqual({ valori: {} });
    expect(leggiValori({ PH: '7,2' }, [PH])).toEqual({ valori: { PH: 7.2 } });
    expect(leggiValori({ PH: '72' }, [PH]).errore).toContain('fra 3 e 11');
    expect(leggiValori({ PH: 'boh' }, [PH]).errore).toContain('pH');
  });
});
