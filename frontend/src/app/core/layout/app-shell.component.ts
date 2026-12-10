import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../auth/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app-shell.component.html',
})
export class AppShellComponent {
  readonly auth = inject(AuthService);
  readonly #router = inject(Router);

  readonly navigation = [
    { path: '/dashboard', label: 'Visão geral', icon: '◫' },
    { path: '/catalog', label: 'Catálogo', icon: '▦' },
    { path: '/inventory/spools', label: 'Bobinas', icon: '◉' },
    { path: '/inventory/supplies', label: 'Insumos', icon: '▤' },
    { path: '/inventory/finished-goods', label: 'Produtos prontos', icon: '▣' },
    { path: '/orders', label: 'Pedidos', icon: '⇄' },
    { path: '/production', label: 'Produção', icon: '▥' },
    { path: '/printers', label: 'Impressoras', icon: '▣' },
    { path: '/finance', label: 'Financeiro', icon: '◈' },
    { path: '/channels', label: 'Canais de venda', icon: '⌁' },
  ];

  signOut(): void {
    this.auth.logout();
    void this.#router.navigateByUrl('/login');
  }
}
