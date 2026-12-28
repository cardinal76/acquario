import { scala } from './scala';

describe('scala del grafico', () => {
  it('contiene valori e fascia, con tacche tonde', () => {
    const s = scala([6.8, 7.3], { min: 6, max: 7.5 });
    expect(s.min).toBeLessThanOrEqual(6);
    expect(s.max).toBeGreaterThanOrEqual(7.5);
    expect(s.tacche.length).toBeGreaterThan(2);
    expect(s.tacche.length).toBeLessThan(7);
  });

  it('regge valori tutti uguali e tutti a zero, senza andare sotto zero', () => {
    for (const v of [0, 7, 1300]) {
      const s = scala([v, v]);
      expect(s.max).withContext(`${v}`).toBeGreaterThan(s.min);
      expect(s.min).toBeGreaterThanOrEqual(0);
      expect(s.min).toBeLessThanOrEqual(v);
      expect(s.max).toBeGreaterThanOrEqual(v);
    }
  });
});
