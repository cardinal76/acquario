import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import {
  IonApp,
  IonFooter,
  IonIcon,
  IonLabel,
  IonRouterOutlet,
  IonTabBar,
  IonTabButton,
  NavController,
} from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { cloudOfflineOutline, fishOutline, waterOutline } from 'ionicons/icons';
import { filter } from 'rxjs';
import { AutenticazioneService } from './servizi/autenticazione.service';

@Component({
  selector: 'app-root',
  imports: [IonApp, IonFooter, IonIcon, IonLabel, IonRouterOutlet, IonTabBar, IonTabButton],
  template: `
    <ion-app>
      <div class="pagine"><ion-router-outlet /></div>
      <ion-footer>
        @if (!autenticazione.inLinea()) {
          <p class="senza-rete" role="status">
            <ion-icon name="cloud-offline-outline" aria-hidden="true" />
            Senza rete: vedi gli ultimi dati, ma non puoi salvare
          </p>
        }
        <ion-tab-bar [selectedTab]="scheda()">
          <ion-tab-button tab="acquari" (click)="vai('/acquari')">
            <ion-icon name="water-outline" aria-hidden="true" />
            <ion-label>Acquari</ion-label>
          </ion-tab-button>
          <ion-tab-button tab="pesci" (click)="vai('/pesci')">
            <ion-icon name="fish-outline" aria-hidden="true" />
            <ion-label>Pesci</ion-label>
          </ion-tab-button>
        </ion-tab-bar>
      </ion-footer>
    </ion-app>
  `,
  styles: `
    .pagine {
      position: relative;
      flex: 1;
    }
    .senza-rete {
      margin: 0;
      padding: 8px 16px;
      text-align: center;
      font-size: 0.875rem;
      color: var(--attento);
      background: var(--attento-fondo);
    }
  `,
})
export class App {
  protected readonly autenticazione = inject(AutenticazioneService);
  private readonly navigazione = inject(NavController);
  private readonly url = signal('/');
  protected readonly scheda = computed(() => (this.url().startsWith('/pesci') ? 'pesci' : 'acquari'));

  constructor() {
    addIcons({ cloudOfflineOutline, fishOutline, waterOutline });
    inject(Router)
      .events.pipe(filter((e) => e instanceof NavigationEnd))
      .subscribe((e) => this.url.set(e.urlAfterRedirects));
  }

  protected vai(percorso: string): void {
    void this.navigazione.navigateRoot(percorso, { animated: false });
  }
}
