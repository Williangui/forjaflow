import { DatePipe } from '@angular/common';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, min, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ErpApiService } from '../../../core/data-access/erp-api.service';
import { PageHeaderComponent } from '../../../shared/ui/page-header/page-header.component';

interface PrinterRecord {
  id: string;
  name: string;
  model: string | null;
  serialNumber: string | null;
  averagePowerWatts: number | null;
  accumulatedPrintMinutes: number;
  amsSlots: Array<{ slotNumber: number; material: string; color: string | null; spoolId: string | null }>;
}

interface SpoolOption {
  id: string;
  code: string;
  material: string;
  color: string | null;
  remainingGrams: number;
}

interface MaintenanceRecord {
  id: string;
  printerId: string;
  title: string;
  dueAt: string | null;
  status: string;
  completedAt: string | null;
}

interface PrinterFormValue {
  name: string;
  model: string;
  serialNumber: string;
  averagePowerWatts: number | null;
}

interface MaintenanceFormValue {
  title: string;
  description: string;
  intervalPrintMinutes: number | null;
  dueAt: string;
}

@Component({
  selector: 'app-printers-page',
  standalone: true,
  imports: [DatePipe, FormField, PageHeaderComponent],
  template: `
    <section class="page-content">
      <app-page-header title="Impressoras" description="Cadastre equipamentos, bobinas AMS e manutenções preventivas." />
      @if (notice()) { <div class="alert success-message" role="status">{{ notice() }}</div> }
      @if (error()) { <div class="alert error-message" role="alert">{{ error() }}</div> }
      <section class="panel create-panel">
        <div class="panel-heading"><div>
          <h2>{{ editingPrinterId() ? 'Editar impressora' : 'Cadastrar impressora' }}</h2>
          <p>Cadastre o equipamento e informe o consumo médio medido durante uma impressão.</p>
        </div></div>
        <form class="inline-form printer-form" novalidate (submit)="savePrinter($event)">
          <label>Nome<input [formField]="printerForm.name" placeholder="Bambu Lab A1"></label>
          <label>Modelo<input [formField]="printerForm.model"></label>
          <label>Número de série<input [formField]="printerForm.serialNumber"></label>
          <label>Consumo médio durante impressão (W)<input type="number" step="0.01"
            [formField]="printerForm.averagePowerWatts" placeholder="Ex.: 120">
            @if (printerForm.averagePowerWatts().touched() && printerForm.averagePowerWatts().invalid()) {
              <small class="field-error">O consumo médio não pode ser negativo.</small>
            }
          </label>
          <button class="primary-button" type="submit" [disabled]="saving()">
            {{ saving() ? 'Salvando…' : (editingPrinterId() ? 'Salvar alterações' : '+ Cadastrar impressora') }}
          </button>
          @if (editingPrinterId()) {
            <button class="secondary-button" type="button" (click)="cancelPrinterEdit()">Cancelar</button>
          }
        </form>
      </section>
      <section class="panel records-panel">
        <div class="panel-heading"><div><h2>Parque de impressoras</h2><p>{{ printers().length }} equipamentos</p></div>
          <button class="secondary-button" type="button" (click)="reload()">↻ Atualizar</button></div>
        @if (loading()) { <div class="empty-state"><span class="loader"></span><p>Carregando impressoras…</p></div> }
        @else if (loadError()) { <div class="empty-state" role="alert"><strong>Não foi possível carregar as impressoras</strong><p>{{ loadError() }}</p></div> }
        @else if (!printers().length) { <div class="empty-state"><strong>Nenhuma impressora cadastrada</strong><p>Cadastre o primeiro equipamento acima.</p></div> }
        @else {
          <div class="record-list">
            @for (printer of printers(); track printer.id) {
              <article class="record-row">
                <span class="record-symbol">▣</span>
                <div class="record-main"><strong>{{ printer.name }}{{ printer.model ? ' · ' + printer.model : '' }}</strong>
                  <small>{{ printer.serialNumber || 'Sem número de série' }} ·
                    {{ printer.averagePowerWatts !== null ? printer.averagePowerWatts + ' W médios' : 'Consumo médio não informado' }} ·
                    {{ Math.floor(printer.accumulatedPrintMinutes / 60) }} h acumuladas · {{ printer.amsSlots.length }} slots AMS</small></div>
                <div class="record-actions">
                  <button class="secondary-button" type="button" (click)="editPrinter(printer)">Editar dados</button>
                  <button class="secondary-button" type="button" (click)="selectPrinter(printer.id)">Configurar</button>
                </div>
              </article>
            }
          </div>
        }
      </section>
      @if (selectedPrinter()) {
        <section class="panel">
          <div class="panel-heading"><div><h2>Slots AMS</h2><p>{{ selectedPrinterName() }} · associe cada slot à bobina instalada.</p></div></div>
          <div class="inline-form ams-form">
            @for (slot of slots; track slot) {
              <label>Slot {{ slot }}<select [value]="amsSpool(slot)" (change)="setAmsSpool(slot, $event)">
                <option value="">Vazio</option>
                @for (spool of spools(); track spool.id) {
                  <option [value]="spool.id">{{ spool.code }} · {{ spool.material }} · {{ spool.remainingGrams }} g</option>
                }
              </select></label>
            }
            <button class="primary-button" type="button" [disabled]="saving()" (click)="saveAms()">
              Salvar configuração
            </button>
          </div>
        </section>
        <section class="panel create-panel">
          <div class="panel-heading"><div><h2>Programar manutenção</h2><p>Agende por prazo ou horas acumuladas.</p></div></div>
          <form class="inline-form maintenance-form" novalidate (submit)="createMaintenance($event)">
            <label>Manutenção<input [formField]="maintenanceForm.title" placeholder="Limpeza de bicos"></label>
            <label>Descrição<input [formField]="maintenanceForm.description"></label>
            <label>Intervalo (horas de impressão)<input type="number" step="1" [formField]="maintenanceForm.intervalPrintMinutes"></label>
            <label>Prazo<input type="datetime-local" [formField]="maintenanceForm.dueAt"></label>
            <button class="primary-button" type="submit" [disabled]="saving()">+ Programar</button>
          </form>
        </section>
        <section class="panel records-panel">
          <div class="panel-heading"><div><h2>Manutenção preventiva</h2><p>{{ maintenance().length }} tarefas</p></div>
            <button class="secondary-button" type="button" (click)="reloadMaintenance()">↻ Atualizar</button></div>
          @if (maintenanceLoading()) { <div class="empty-state"><span class="loader"></span><p>Carregando tarefas…</p></div> }
          @else if (maintenanceError()) { <div class="empty-state" role="alert"><p>Não foi possível carregar as tarefas.</p></div> }
          @else if (!maintenance().length) { <div class="empty-state"><p>Nenhuma manutenção cadastrada.</p></div> }
          @else {
            <div class="record-list">
              @for (task of maintenance(); track task.id) {
                <article class="record-row">
                  <span class="record-symbol">⚙</span>
                  <div class="record-main"><strong>{{ task.title }}</strong>
                    <small>{{ task.dueAt ? (task.dueAt | date:'short') : 'Sem prazo definido' }}</small></div>
                  <span class="record-status">{{ task.status === 'PENDING' ? 'Pendente' : 'Concluída' }}</span>
                  @if (task.status === 'PENDING') {
                    <button class="secondary-button" type="button" [disabled]="saving()" (click)="completeMaintenance(task.id)">
                      Concluir
                    </button>
                  }
                </article>
              }
            </div>
          }
        </section>
      }
    </section>
  `,
})
export class PrintersPageComponent {
  readonly #api = inject(ErpApiService);
  readonly #reloadKey = signal(0);
  readonly #maintenanceReloadKey = signal(0);
  readonly #printers = httpResource<PrinterRecord[]>(() => {
    this.#reloadKey();
    return '/api/v1/printers';
  });
  readonly #spools = httpResource<SpoolOption[]>(() => '/api/v1/inventory/spools');
  readonly selectedPrinter = signal('');
  readonly #maintenance = httpResource<MaintenanceRecord[]>(() => {
    this.#maintenanceReloadKey();
    const printerId = this.selectedPrinter();
    return printerId ? `/api/v1/printers/${printerId}/maintenance` : undefined;
  });
  readonly printers = computed(() => this.#printers.hasValue() ? this.#printers.value() : []);
  readonly spools = computed(() => this.#spools.hasValue() ? this.#spools.value() : []);
  readonly maintenance = computed(() => this.#maintenance.hasValue() ? this.#maintenance.value() : []);
  readonly loading = this.#printers.isLoading;
  readonly maintenanceLoading = this.#maintenance.isLoading;
  readonly loadError = computed(() => this.#printers.error() ? 'Verifique a conexão com a API.' : '');
  readonly maintenanceError = computed(() => this.#maintenance.error());
  readonly notice = signal('');
  readonly error = signal('');
  readonly saving = signal(false);
  readonly slots = [1, 2, 3, 4];
  readonly amsSpools = signal<Record<number, string>>({});
  readonly editingPrinterId = signal('');
  readonly printerModel = signal<PrinterFormValue>({
    name: '', model: '', serialNumber: '', averagePowerWatts: null,
  });
  readonly printerForm = form(this.printerModel, (path) => {
    required(path.name);
    min(path.averagePowerWatts, 0);
  });
  readonly maintenanceModel = signal<MaintenanceFormValue>({
    title: '', description: '', intervalPrintMinutes: null, dueAt: '',
  });
  readonly maintenanceForm = form(this.maintenanceModel, (path) => {
    required(path.title);
    min(path.intervalPrintMinutes, 1);
  });
  readonly Math = Math;

  async savePrinter(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    await submit(this.printerForm, {
      action: async () => {
        const value = this.printerModel();
        const request = {
          name: value.name.trim(),
          model: value.model.trim() || null,
          serialNumber: value.serialNumber.trim() || null,
          averagePowerWatts: value.averagePowerWatts,
        };
        const printerId = this.editingPrinterId();
        await this.perform(() => firstValueFrom(printerId
          ? this.#api.update(`printers/${printerId}`, request)
          : this.#api.create('printers', request)),
        printerId ? 'Dados da impressora atualizados.' : 'Impressora cadastrada.');
        if (!this.error()) {
          this.printerModel.set({ name: '', model: '', serialNumber: '', averagePowerWatts: null });
          this.editingPrinterId.set('');
          this.reload();
        }
        return undefined;
      },
    });
  }

  editPrinter(printer: PrinterRecord): void {
    this.editingPrinterId.set(printer.id);
    this.printerModel.set({
      name: printer.name,
      model: printer.model ?? '',
      serialNumber: printer.serialNumber ?? '',
      averagePowerWatts: printer.averagePowerWatts,
    });
    this.notice.set('');
    this.error.set('');
  }

  cancelPrinterEdit(): void {
    this.editingPrinterId.set('');
    this.printerModel.set({ name: '', model: '', serialNumber: '', averagePowerWatts: null });
  }

  selectPrinter(printerId: string): void {
    this.selectedPrinter.set(printerId);
    const printer = this.printers().find((item) => item.id === printerId);
    this.amsSpools.set(Object.fromEntries(
      (printer?.amsSlots ?? []).map((slot) => [slot.slotNumber, slot.spoolId ?? '']),
    ));
    this.maintenanceModel.set({ title: '', description: '', intervalPrintMinutes: null, dueAt: '' });
  }

  amsSpool(slot: number): string {
    return this.amsSpools()[slot] ?? '';
  }

  setAmsSpool(slot: number, event: Event): void {
    this.amsSpools.update((current) => ({
      ...current,
      [slot]: (event.target as HTMLSelectElement).value,
    }));
  }

  async saveAms(): Promise<void> {
    const slots = this.slots.flatMap((slotNumber) => {
      const spoolId = this.amsSpool(slotNumber);
      const spool = this.spools().find((item) => item.id === spoolId);
      return spool ? [{
        slotNumber,
        material: spool.material,
        color: spool.color,
        spoolId: spool.id,
      }] : [];
    });
    await this.perform(
      () => firstValueFrom(this.#api.update(`printers/${this.selectedPrinter()}/ams`, { slots })),
      'Configuração AMS salva.',
    );
    if (!this.error()) this.reload();
  }

  async createMaintenance(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    await submit(this.maintenanceForm, {
      action: async () => {
        const value = this.maintenanceModel();
        await this.perform(() => firstValueFrom(this.#api.create(
          `printers/${this.selectedPrinter()}/maintenance`,
          {
            title: value.title.trim(),
            description: value.description.trim() || null,
            intervalPrintMinutes: value.intervalPrintMinutes,
            dueAt: value.dueAt ? new Date(value.dueAt).toISOString() : null,
          },
        )), 'Manutenção programada.');
        if (!this.error()) {
          this.maintenanceModel.set({ title: '', description: '', intervalPrintMinutes: null, dueAt: '' });
          this.reloadMaintenance();
        }
        return undefined;
      },
    });
  }

  async completeMaintenance(taskId: string): Promise<void> {
    await this.perform(() => firstValueFrom(this.#api.update(`maintenance/${taskId}/complete`, {})),
      'Manutenção concluída.');
    if (!this.error()) this.reloadMaintenance();
  }

  selectedPrinterName(): string {
    return this.printers().find((printer) => printer.id === this.selectedPrinter())?.name ?? '';
  }

  reload(): void {
    this.#reloadKey.update((value) => value + 1);
  }

  reloadMaintenance(): void {
    this.#maintenanceReloadKey.update((value) => value + 1);
  }

  async perform(action: () => Promise<unknown>, successMessage: string): Promise<void> {
    this.error.set('');
    this.saving.set(true);
    try {
      await action();
      this.notice.set(successMessage);
    } catch (error) {
      if (error instanceof HttpErrorResponse) this.error.set(apiError(error));
      else throw error;
    } finally {
      this.saving.set(false);
    }
  }
}

function apiError(error: HttpErrorResponse): string {
  const detail = error.error?.detail;
  return typeof detail === 'string' ? detail : 'A operação não foi concluída. Verifique os dados e tente novamente.';
}
