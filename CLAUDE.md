# Acquario

Vedi README.md per cosa fa, come si avvia e come giudica l'acqua.

- Nomi, commenti e testi in italiano. I testi per l'utente sono semplici e dicono cosa fare.
- **Il giudizio sull'acqua sta solo nel backend** (`valutazione`), senza Spring né Mongo: il
  frontend lo mostra e non lo ricalcola. Una soglia o una dose cambiata va con il suo test.
- Un parametro nuovo si aggiunge all'enum `Parametro`: moduli e CSV lo prendono da lì. Il
  compilatore segnala il `switch` di `Correttore` da completare.
- Ogni lettura e scrittura passa dal proprietario (`sub` del token): la roba di un altro dà 404.
- **Il repository è pubblico**: niente indirizzi di server, password o dati personali.
