# Acquario

App web (PWA, si installa anche sul telefono) per tenere d'occhio l'acqua
dell'acquario:

- **registra i parametri** dei test: temperatura, pH, KH, GH, conducibilità,
  ammonio, nitriti, nitrati, fosfati, cloro; per il marino anche salinità,
  calcio e magnesio;
- **dice se l'acqua va bene per i tuoi pesci**, quelli in vasca e quelli che
  vorresti: li carichi tu, uno alla volta o da un file CSV;
- **dice cosa fare per correggere**, con dosi e litri calcolati sulla vasca.

Backend Spring Boot 3.5 / Java 21 / MongoDB in `backend`, frontend Angular 20 +
Ionic 8 in `frontend`, login con Keycloak. Ogni utente vede solo i suoi dati.

## Provarla in locale

```bash
docker compose up --build
```

Poi http://localhost:8088, utente `demo`, password `demo` (o ci si registra).
La console di Keycloak è su http://localhost:8085, `admin` / `admin`. Sono
credenziali solo per lo sviluppo.

Per sviluppare: `docker compose up -d mongo keycloak`, poi
`./mvnw spring-boot:run` in `backend` e `npm ci && npm start` in `frontend`
(http://localhost:4200).

## Test

```bash
cd backend && ./mvnw verify
cd frontend && npm test -- --watch=false --browsers=ChromeHeadlessCI
```

## Il file dei pesci

L'app fa scaricare un modello (`frontend/public/modello-pesci.csv`). Va bene il
CSV di Excel in italiano (`;` e virgola decimale) e quello con `,` e punto.

| Colonna | |
| --- | --- |
| `nome`, `acqua` | obbligatorie; `acqua` è `dolce` o `marino` |
| `<parametro>_min`, `<parametro>_max` | almeno una, per esempio `ph_min`, `temperatura_max`, `nitrati_max`; si può indicare anche un solo estremo |
| `nome_scientifico`, `litri_min`, `gruppo_min`, `note` | facoltative |

Un pesce con lo stesso nome viene aggiornato. Le righe sbagliate non entrano e
l'app dice quali e perché; le altre sì. I valori del modello sono indicativi.

## Come giudica

Il codice è in `backend/src/main/java/it/acquario/api/valutazione`: `Soglie` (i
valori generali), `Valutatore` (il giudizio), `Correttore` (cosa fare),
`Chimica` (le formule).

- Conta **l'ultima misura di ogni parametro**, anche se fatte in giorni diversi:
  vale 30 giorni, 7 per ammonio, nitriti e cloro. Poi va rifatta.
- **L'obiettivo è l'incrocio** di quello che vogliono i pesci in vasca. Se non si
  incrocia, l'app dice quali pesci sono incompatibili e non propone correzioni.
- Appena fuori dall'intervallo è "al limite" (per esempio 0,3 di pH), oltre è
  "non adatta".
- **Ammonio, nitriti e cloro valgono per tutti i pesci.** Dell'ammonio si
  calcola la parte tossica (NH₃) da pH e temperatura.
- Senza ammonio e nitriti misurati di recente l'app **non dice mai "adatta"**.
- Litri e gruppo minimo sono avvisi a parte: non riguardano l'acqua.

Soglie e dosi sono quelle comuni in acquariofilia: aiutano a decidere, non
sostituiscono un veterinario o il foglietto dei prodotti.

## Metterla in linea

`backend` e `frontend` hanno il loro `Dockerfile`. L'immagine del frontend serve
l'app e inoltra `/api` al backend; gli indirizzi si danno all'avvio, senza
ricostruire: `BACKEND_URL`, `KEYCLOAK_URL`, `KEYCLOAK_REALM`,
`KEYCLOAK_CLIENT_ID`. Il backend vuole `MONGODB_URI`, `KEYCLOAK_ISSUER`,
`KEYCLOAK_JWKS_URI`, `KEYCLOAK_CLIENT_ID`. Per installarla sul telefono serve
HTTPS. Il realm in `keycloak/` ha un utente dimostrativo: è solo per lo
sviluppo.
