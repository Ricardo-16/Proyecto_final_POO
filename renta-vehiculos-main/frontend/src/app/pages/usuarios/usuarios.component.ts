import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Usuario } from '../../models/operaciones.model';
import { NotificacionService } from '../../services/notificacion.service';
import { OperacionesService } from '../../services/operaciones.service';

@Component({
  selector: 'app-usuarios',
  imports: [ReactiveFormsModule, FormsModule, CurrencyPipe, RouterLink],
  template: `
    <section class="ui-page">
      <header class="ui-header">
        <div>
          <h2>Clientes</h2>
          <p class="ui-sub">Consulta el dinero disponible de cada cliente, su crédito a meses o paga sus multas por daños.</p>
        </div>
        <div class="ui-actions">
          <button type="button" class="ui-btn ui-btn-primary" (click)="abrirNuevo()">
            Nuevo cliente
          </button>
        </div>
      </header>

      @if (cargando()) {
        <div class="ui-empty">Cargando usuarios…</div>
      } @else if (usuarios().length === 0) {
        <div class="ui-empty">
          <p>No hay usuarios registrados todavía.</p>
          <button type="button" class="ui-btn ui-btn-primary" (click)="abrirNuevo()">
            Registrar primer usuario
          </button>
        </div>
      } @else {
        <div class="ui-grid">
          @for (u of usuarios(); track u.id) {
            <article class="ui-card">
              <div class="fila-top">
                <span class="licencia tabular">Licencia: {{ u.licencia }}</span>
                <span
                  class="ui-chip"
                  [class.ui-chip-ok]="!u.sancionado"
                  [class.ui-chip-danger]="u.sancionado"
                >
                  {{ u.sancionado ? 'Sancionado' : 'Habilitado' }}
                </span>
              </div>

              <h3 class="titulo">{{ u.nombre }}</h3>
              <p class="correo">{{ u.correo }}</p>

              <div class="metricas tabular">
                <div>
                  <span>Saldo (pago contado)</span>
                  <strong>{{ u.saldoCredito | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</strong>
                </div>
                <div>
                  <span>Crédito disp. (a meses)</span>
                  <strong>
                    {{ (u.creditoDisponible ?? 0) | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                  </strong>
                </div>
              </div>

              @if (u.sancionado) {
                <div class="sancion-box tabular">
                  <strong>Multa por pagar: {{ u.multaPendiente | currency: 'MXN' : 'symbol-narrow' }}</strong>
                  <span>Motivo: {{ u.motivoSancion || 'Daños al vehículo' }} · No puede rentar hasta pagarla.</span>
                </div>
              }

              <div class="acciones-card">
                <button
                  type="button"
                  class="ui-btn ui-btn-sm ui-btn-secondary"
                  [disabled]="procesandoId() === u.id"
                  (click)="abrirRecarga(u)"
                >
                  Recargar saldo
                </button>
                @if (u.sancionado) {
                  <button
                    type="button"
                    class="ui-btn ui-btn-sm ui-btn-warning"
                    [disabled]="procesandoId() === u.id"
                    (click)="pagarMulta(u)"
                  >
                    {{ procesandoId() === u.id ? 'Pagando…' : 'Pagar sanción' }}
                  </button>
                }
                <a
                  class="ui-btn ui-btn-sm ui-btn-ghost"
                  [routerLink]="['/rentas']"
                  [queryParams]="{ usuarioId: u.id }"
                >
                  Historial
                </a>
                <button
                  type="button"
                  class="ui-btn ui-btn-sm ui-btn-ghost"
                  (click)="abrirEditar(u)"
                >
                  Editar
                </button>
                <button
                  type="button"
                  class="ui-btn ui-btn-sm ui-btn-danger"
                  [disabled]="procesandoId() === u.id"
                  (click)="eliminar(u)"
                >
                  Eliminar
                </button>
              </div>
            </article>
          }
        </div>
      }
    </section>

    @if (modalAbierto()) {
      <div class="ui-overlay" (click)="cerrarModal()">
        <div class="ui-modal" (click)="$event.stopPropagation()">
          <h3>{{ editandoId() ? 'Editar usuario' : 'Nuevo usuario' }}</h3>
          <form [formGroup]="form" (ngSubmit)="guardar()" class="form-stack">
            <label class="ui-field">
              <span>Nombre completo</span>
              <input type="text" formControlName="nombre" placeholder="Ej. Sofía Ramírez" />
            </label>
            <label class="ui-field">
              <span>Correo electrónico</span>
              <input type="email" formControlName="correo" placeholder="sofia@correo.com" />
            </label>
            <label class="ui-field">
              <span>Número de licencia</span>
              <input type="text" formControlName="licencia" placeholder="MX-88421" />
            </label>
            <div class="dos-cols">
              <label class="ui-field">
                <span>Saldo inicial ($)</span>
                <input type="number" formControlName="saldoCredito" min="0" />
              </label>
              <label class="ui-field">
                <span>Límite de crédito ($)</span>
                <input type="number" formControlName="limiteCredito" min="0" />
              </label>
            </div>
            <div class="modal-pie">
              <button type="button" class="ui-btn ui-btn-ghost" (click)="cerrarModal()">
                Cancelar
              </button>
              <button type="submit" class="ui-btn ui-btn-primary" [disabled]="guardando()">
                {{ guardando() ? 'Guardando…' : 'Guardar' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    @if (usuarioARecargar(); as uRec) {
      <div class="ui-overlay" (click)="usuarioARecargar.set(null)">
        <div class="ui-modal" (click)="$event.stopPropagation()">
          <h3>Recargar saldo a {{ uRec.nombre }}</h3>
          <div class="form-stack">
            <label class="ui-field">
              <span>Monto a abonar ($)</span>
              <input type="number" [(ngModel)]="montoRecarga" min="100" step="100" />
            </label>
            <div class="modal-pie">
              <button type="button" class="ui-btn ui-btn-ghost" (click)="usuarioARecargar.set(null)">
                Cancelar
              </button>
              <button
                type="button"
                class="ui-btn ui-btn-primary"
                [disabled]="procesandoId() != null"
                (click)="confirmarRecarga()"
              >
                Abonar saldo
              </button>
            </div>
          </div>
        </div>
      </div>
    }
  `,
  styles: `
    .fila-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.5rem;
    }
    .licencia {
      font-size: 0.75rem;
      font-weight: 600;
      color: var(--texto-suave);
    }
    .titulo {
      margin: 0.2rem 0 0;
      font-size: 1.1rem;
    }
    .correo {
      margin: 0;
      font-size: 0.84rem;
      color: var(--texto-suave);
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .metricas {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0.75rem;
      padding: 0.65rem 0;
      border-top: 1px solid var(--borde);
      border-bottom: 1px solid var(--borde);
    }
    .metricas span {
      display: block;
      font-size: 0.72rem;
      text-transform: uppercase;
      color: var(--texto-suave);
    }
    .metricas strong {
      font-size: 0.98rem;
      color: var(--primario-oscuro);
    }
    .sancion-box {
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      padding: 0.55rem 0.7rem;
      border-radius: 0.55rem;
      background: var(--peligro-fondo);
      border: 1px solid var(--peligro-borde);
      color: var(--peligro-texto);
      font-size: 0.78rem;
    }
    .acciones-card {
      display: flex;
      flex-wrap: wrap;
      gap: 0.4rem;
      margin-top: auto;
      padding-top: 0.35rem;
    }
    .form-stack {
      display: flex;
      flex-direction: column;
      gap: 0.85rem;
      margin-top: 0.75rem;
    }
    .dos-cols {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0.75rem;
    }
    .modal-pie {
      display: flex;
      justify-content: flex-end;
      gap: 0.5rem;
      margin-top: 0.5rem;
    }
  `,
})
export class UsuariosComponent implements OnInit {
  private readonly ops = inject(OperacionesService);
  private readonly notif = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly usuarios = signal<Usuario[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly modalAbierto = signal(false);
  readonly editandoId = signal<number | null>(null);
  readonly procesandoId = signal<number | null>(null);
  readonly usuarioARecargar = signal<Usuario | null>(null);
  montoRecarga = 2000;

  readonly form = this.fb.group({
    nombre: ['', [Validators.required]],
    correo: ['', [Validators.required, Validators.email]],
    licencia: ['', [Validators.required, Validators.minLength(4)]],
    saldoCredito: [5000, [Validators.required, Validators.min(0)]],
    limiteCredito: [15000, [Validators.required, Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.ops.listarUsuarios().subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.cargando.set(false);
      },
      error: (err: Error) => {
        this.cargando.set(false);
        this.notif.mostrarError(err.message);
      },
    });
  }

  abrirNuevo(): void {
    this.editandoId.set(null);
    this.form.reset({
      nombre: '',
      correo: '',
      licencia: '',
      saldoCredito: 5000,
      limiteCredito: 15000,
    });
    this.modalAbierto.set(true);
  }

  abrirEditar(u: Usuario): void {
    if (u.id == null) return;
    this.editandoId.set(u.id);
    this.form.reset({
      nombre: u.nombre,
      correo: u.correo,
      licencia: u.licencia,
      saldoCredito: u.saldoCredito,
      limiteCredito: u.limiteCredito,
    });
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    this.modalAbierto.set(false);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const raw = this.form.getRawValue();
    const id = this.editandoId();
    const actual = id ? this.usuarios().find((x) => x.id === id) : undefined;
    const payload: Partial<Usuario> = {
      nombre: raw.nombre ?? '',
      correo: raw.correo ?? '',
      licencia: raw.licencia ?? '',
      saldoCredito: Number(raw.saldoCredito),
      limiteCredito: Number(raw.limiteCredito),
      creditoUsado: actual?.creditoUsado ?? 0,
      sancionado: actual?.sancionado ?? false,
      multaPendiente: actual?.multaPendiente ?? 0,
      motivoSancion: actual?.motivoSancion ?? null,
    };

    this.guardando.set(true);
    const req = id ? this.ops.actualizarUsuario(id, payload) : this.ops.crearUsuario(payload);
    req.subscribe({
      next: () => {
        this.guardando.set(false);
        this.modalAbierto.set(false);
        this.notif.mostrarExito(id ? 'Usuario actualizado.' : 'Usuario registrado.');
        this.cargar();
      },
      error: (err: Error) => {
        this.guardando.set(false);
        this.notif.mostrarError(err.message);
      },
    });
  }

  abrirRecarga(u: Usuario): void {
    this.montoRecarga = 2000;
    this.usuarioARecargar.set(u);
  }

  confirmarRecarga(): void {
    const u = this.usuarioARecargar();
    if (!u || u.id == null) return;
    this.procesandoId.set(u.id);
    this.ops.recargarSaldo(u.id, Number(this.montoRecarga)).subscribe({
      next: () => {
        this.procesandoId.set(null);
        this.usuarioARecargar.set(null);
        this.notif.mostrarExito('Saldo abonado correctamente.');
        this.cargar();
      },
      error: (err: Error) => {
        this.procesandoId.set(null);
        this.notif.mostrarError(err.message);
      },
    });
  }

  pagarMulta(u: Usuario): void {
    if (u.id == null) return;
    this.procesandoId.set(u.id);
    this.ops.pagarSancion(u.id).subscribe({
      next: () => {
        this.procesandoId.set(null);
        this.notif.mostrarExito('Sanción liquidada. El usuario vuelve a estar habilitado.');
        this.cargar();
      },
      error: (err: Error) => {
        this.procesandoId.set(null);
        this.notif.mostrarError(err.message);
      },
    });
  }

  eliminar(u: Usuario): void {
    if (u.id == null) return;
    this.procesandoId.set(u.id);
    this.ops.eliminarUsuario(u.id).subscribe({
      next: () => {
        this.procesandoId.set(null);
        this.notif.mostrarExito('Usuario eliminado.');
        this.cargar();
      },
      error: (err: Error) => {
        this.procesandoId.set(null);
        this.notif.mostrarError(err.message);
      },
    });
  }
}
