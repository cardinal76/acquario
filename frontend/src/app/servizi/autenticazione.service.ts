import { Injectable, signal } from '@angular/core';
import Keycloak, { KeycloakConfig } from 'keycloak-js';

/**
 * Login con Keycloak. Con la rete il login è obbligatorio; senza rete l'app si
 * apre lo stesso e mostra gli ultimi dati visti, che il service worker tiene
 * in cache (vedi ngsw-config.json).
 */
@Injectable({ providedIn: 'root' })
export class AutenticazioneService {
  private keycloak: Keycloak | null = null;

  readonly nome = signal<string | null>(null);
  readonly inLinea = signal(navigator.onLine);

  constructor() {
    window.addEventListener('online', () => {
      this.inLinea.set(true);
      // Aperta senza rete: non c'è mai stato un login, si fa adesso.
      if (!this.keycloak?.authenticated) {
        window.location.reload();
      }
    });
    window.addEventListener('offline', () => this.inLinea.set(false));
  }

  async avvia(): Promise<void> {
    if (!navigator.onLine) {
      return;
    }
    const risposta = await fetch('config.json');
    const config = (await risposta.json()) as { keycloak: KeycloakConfig };
    this.keycloak = new Keycloak(config.keycloak);
    await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      // L'iframe vuole cookie di terze parti, che i browser bloccano.
      checkLoginIframe: false,
    });
    const profilo = this.keycloak.tokenParsed as { name?: string; preferred_username?: string };
    this.nome.set(profilo?.name || profilo?.preferred_username || null);
  }

  /** Il token per una chiamata, o `null` se si è senza rete. */
  async token(): Promise<string | null> {
    const keycloak = this.keycloak;
    if (!keycloak) {
      return null;
    }
    try {
      await keycloak.updateToken(30);
    } catch {
      // Sessione finita: si rientra. Rete caduta: si va avanti con la cache.
      if (navigator.onLine && !keycloak.authenticated) {
        await keycloak.login();
      }
      return null;
    }
    return keycloak.token ?? null;
  }

  async esci(): Promise<void> {
    // I dati in cache sono di chi esce: il prossimo su questo telefono non li deve vedere.
    // Si tolgono le voci e non le cache intere: il service worker le tiene aperte, e una
    // cache eliminata per lui continua a esistere.
    if ('caches' in window) {
      for (const nome of await caches.keys()) {
        const cache = await caches.open(nome);
        for (const richiesta of await cache.keys()) {
          if (new URL(richiesta.url).pathname.startsWith('/api/')) {
            await cache.delete(richiesta);
          }
        }
      }
    }
    await this.keycloak?.logout({ redirectUri: `${window.location.origin}/` });
  }
}
