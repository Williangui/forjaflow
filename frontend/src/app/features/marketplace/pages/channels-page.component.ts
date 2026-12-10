import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, max, maxLength, min, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface ChannelRecord {
  id: string;
  name: string;
  displayName: string;
  commissionPercent: number;
  fixedFee: number;
  freeShippingPercent: number;
  active: boolean;
}

interface ChannelFormValue {
  name: string;
  displayName: string;
  commissionPercent: number;
  fixedFee: number;
  freeShippingPercent: number;
}

@Component({
  selector: 'app-channels-page',
  standalone: true,
  imports: [FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Canais de venda" description="Configure canais e taxas para pedidos e conciliação." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div><h2>Cadastrar canal</h2>
          <p>As taxas são usadas no cálculo financeiro dos pedidos.</p></div></div>
        <form class="inline-form channel-form" novalidate (submit)="createChannel($event)">
          <label>Código<input [formField]="channelForm.name" placeholder="LOJA_PROPRIA"></label>
          <label>Nome de exibição<input [formField]="channelForm.displayName"></label>
          <label>Comissão (%)<input type="number" step="0.01" [formField]="channelForm.commissionPercent"></label>
          <label>Taxa fixa (R$)<input type="number" step="0.01" [formField]="channelForm.fixedFee"></label>
          <label>Frete grátis (%)<input type="number" step="0.01" [formField]="channelForm.freeShippingPercent"></label>
          <button class="primary-button" type="submit" [disabled]="saving()">
            {{ saving() ? 'Salvando…' : '+ Adicionar canal' }}
          </button>
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Canais configurados</h2><p>{{ channels().length }} canais</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando canais…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Não foi possível carregar os canais</strong><p>{{ loadError() }}</p></div> }
        @else if (!channels().length) { <div class="empty-state"><strong>Nenhum canal cadastrado</strong><p>Adicione um canal para associá-lo aos pedidos.</p></div> }
        @else {
          <div class="record-list">
            @for (channel of channels(); track channel.id) {
              <article class="record-row">
                <span class="record-symbol">⌁</span>
                <div class="record-main"><strong>{{ channel.displayName }}</strong>
                  <small>{{ channel.name }} · Comissão {{ channel.commissionPercent }}% · Taxa fixa R$ {{ channel.fixedFee }} · Frete grátis {{ channel.freeShippingPercent }}%</small></div>
                <span class="record-status">{{ channel.active ? 'Ativo' : 'Inativo' }}</span>
              </article>
            }
          </div>
        }
      </section>
    </section>
  `,
})
export class ChannelsPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #channels = httpResource<ChannelRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/channels';
  });
  readonly channels = computed(() => this.#channels.hasValue() ? this.#channels.value() : []);
  readonly loading = this.#channels.isLoading;
  readonly loadError = computed(() => this.#channels.error() ? 'Verifique a conexão com a API.' : '');
  readonly notice = signal('');
  readonly error = signal('');
  readonly saving = signal(false);
  readonly model = signal<ChannelFormValue>({
    name: '', displayName: '', commissionPercent: 0, fixedFee: 0, freeShippingPercent: 0,
  });
  readonly channelForm = form(this.model, (path) => {
    required(path.name);
    maxLength(path.name, 40);
    required(path.displayName);
    maxLength(path.displayName, 120);
    min(path.commissionPercent, 0);
    max(path.commissionPercent, 100);
    min(path.fixedFee, 0);
    min(path.freeShippingPercent, 0);
    max(path.freeShippingPercent, 100);
  });

  createChannel(event: SubmitEvent): void {
    event.preventDefault();
    void submit(this.channelForm, {
      action: async () => {
        const value = this.model();
        this.saving.set(true);
        this.error.set('');
        try {
          await firstValueFrom(this.#api.create('channels', {
            ...value,
            name: value.name.trim(),
            displayName: value.displayName.trim(),
          }));
          this.notice.set('Canal de venda cadastrado.');
          this.model.set({ name: '', displayName: '', commissionPercent: 0, fixedFee: 0, freeShippingPercent: 0 });
          this.reload();
        } catch (error) {
          if (error instanceof HttpErrorResponse) this.error.set(apiError(error));
          else throw error;
        } finally {
          this.saving.set(false);
        }
        return undefined;
      },
    });
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
