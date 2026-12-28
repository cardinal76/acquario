import { bootstrapApplication } from '@angular/platform-browser';
import { App } from './app/app';
import { appConfig } from './app/app.config';

bootstrapApplication(App, appConfig).catch((errore) => {
  console.error(errore);
  // Succede se config.json o Keycloak non rispondono: meglio dirlo che una pagina bianca.
  const avviso = document.createElement('p');
  avviso.style.cssText = 'font-family:system-ui;padding:24px';
  avviso.textContent = 'Non riesco a collegarmi al server. Riprova fra poco ricaricando la pagina.';
  document.body.replaceChildren(avviso);
});
