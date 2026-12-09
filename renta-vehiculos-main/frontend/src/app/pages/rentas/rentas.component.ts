import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  ModalidadPago,
  Oferta,
  Renta,
  SeveridadDano,
  SimulacionPlan,
  Usuario,
} from '../../models/operaciones.model';
import { Vehiculo } from '../../models/vehiculo.model';
import { NotificacionService } from '../../services/notificacion.service';
import { OperacionesService } from '../../services/operaciones.service';
import { VehiculoService } from '../../services/vehiculo.service';

@Component({
  selector: 'app-rentas',
  imports: [ReactiveFormsModule, FormsModule, CurrencyPipe, RouterLink],
  template: `
    <section class="ui-page">
      <header class="ui-header">
        <div>
          <h2>Rentar Vehículo e Historial</h2>
          <p class="ui-sub">
            Elige cliente y vehículo: el total se calcula solo. Al rentar, el vehículo queda ocupado hasta que avances los días arriba.
          </p>
        </div>
      </header>

      <!-- Formulario claro de renta -->
      <div class="ui-card panel-renta">
        <h3>1. Registrar nueva renta</h3>

        @if (usuarios().length === 0) {
          <div class="aviso-inline">
            Aún no hay clientes registrados. Primero crea uno en
            <a routerLink="/usuarios">Clientes</a>.
          </div>
        } @else if (vehiculosDisponibles().length === 0) {
          <div class="aviso-inline">
            Todos los vehículos están rentados o en taller. Usa el botón
            <strong>Avanzar</strong> en la barra superior para terminar rentas activas o revisa
            <a routerLink="/vehiculos">Vehículos</a>.
          </div>
        }

        <form [formGroup]="rentaForm" (ngSubmit)="contratar()" class="renta-layout">
          <div class="fila-principal">
            <label class="ui-field">
              <span>¿Quién renta? (Cliente)</span>
              <select formControlName="usuarioId" (change)="alCambiarCliente()">
                <option [ngValue]="0">-- Selecciona cliente --</option>
                @for (u of usuarios(); track u.id) {
                  <option [ngValue]="u.id">
                    {{ u.nombre }} — Saldo:
                    {{ u.saldoCredito | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                    {{ u.sancionado ? '⛔ Sancionado' : '' }}
                  </option>
                }
              </select>
            </label>

            <label class="ui-field">
              <span>¿Qué vehículo se lleva?</span>
              <select formControlName="vehiculoId" (change)="actualizarSimulacion()">
                <option [ngValue]="0">-- Selecciona vehículo disponible --</option>
                @for (v of vehiculosDisponibles(); track v.id) {
                  <option [ngValue]="v.id">
                    {{ v.marca }} {{ v.modelo }} —
                    {{ v.tarifaDiaria | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}/día
                    {{ v.danado ? '· Con daño estético' : '' }}
                  </option>
                }
              </select>
            </label>
          </div>

          <div class="fila-opciones">
            <label class="ui-field campo-dias">
              <span>¿Cuántos días?</span>
              <input
                type="number"
                formControlName="dias"
                min="1"
                max="90"
                (input)="actualizarSimulacion()"
              />
            </label>

            <label class="ui-field">
              <span>Cupón de descuento (opcional)</span>
              <select formControlName="ofertaCodigo" (change)="actualizarSimulacion()">
                <option value="">Sin cupón</option>
                @for (o of ofertasActivas(); track o.id) {
                  <option [value]="o.codigo">
                    {{ o.codigo }} (-{{ o.porcentajeDescuento }}% · mín. {{ o.diasMinimos }} día{{
                      o.diasMinimos > 1 ? 's' : ''
                    }})
                  </option>
                }
              </select>
            </label>

            <label class="ui-field">
              <span>¿Cómo desea pagar?</span>
              <select formControlName="modalidadPago" (change)="actualizarSimulacion()">
                <option value="CONTADO">De contado (usa su saldo)</option>
                <option value="CREDITO">A crédito en mensualidades (+10% anual)</option>
              </select>
            </label>

            @if (rentaForm.controls.modalidadPago.value === 'CREDITO') {
              <label class="ui-field campo-plazo">
                <span>Mensualidades</span>
                <select formControlName="plazosMeses" (change)="actualizarSimulacion()">
                  <option [ngValue]="3">3 meses</option>
                  <option [ngValue]="6">6 meses</option>
                  <option [ngValue]="12">12 meses</option>
                </select>
              </label>
            }
          </div>
        </form>

        @if (clienteSeleccionadoSancionado(); as sancionado) {
          <div class="alerta-bloqueo">
            <strong>{{ sancionado.nombre }} no puede rentar porque está sancionado.</strong>
            <span>
              Multa pendiente:
              {{ sancionado.multaPendiente | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }} ({{
                sancionado.motivoSancion
              }}). Ve a <a routerLink="/usuarios">Clientes</a> para liquidarla.
            </span>
          </div>
        }

        @if (avisoCupon()) {
          <div class="aviso-inline">{{ avisoCupon() }}</div>
        }

        <!-- Resumen automático + único botón de confirmar -->
        <div class="barra-confirmacion">
          @if (simulacion(); as sim) {
            <div class="resumen-sim tabular">
              <div>
                <span>Costo renta ({{ sim.dias }}d)</span>
                <strong>{{ sim.costoBase | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</strong>
                @if (sim.descuentoAplicado > 0) {
                  <small class="verde">Incluye -{{ sim.descuentoAplicado }}% de cupón</small>
                }
              </div>
              @if (sim.modalidadPago === 'CREDITO') {
                <div>
                  <span>Total con interés</span>
                  <strong>
                    {{ sim.totalConInteres | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                  </strong>
                </div>
                <div>
                  <span>Pagará {{ sim.plazosMeses }} meses de</span>
                  <strong class="destacado">
                    {{ sim.cuotaMensual | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                  </strong>
                </div>
              } @else {
                <div>
                  <span>Total a descontar de su saldo</span>
                  <strong class="destacado">
                    {{ sim.costoBase | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                  </strong>
                </div>
              }
            </div>
          } @else {
            <p class="texto-guia">Selecciona un vehículo y días válidos para ver el total.</p>
          }

          <button
            type="button"
            class="ui-btn ui-btn-primary btn-grande"
            [disabled]="contratando() || !simulacion() || !!clienteSeleccionadoSancionado()"
            (click)="contratar()"
          >
            {{ contratando() ? 'Registrando…' : 'Confirmar renta' }}
          </button>
        </div>
      </div>

      <!-- Historial de rentas -->
      <div class="historial-top">
        <div>
          <h3>2. Historial de rentas</h3>
          <p class="ui-sub">Aquí puedes ver las rentas activas, las terminadas o reportar si entregaron un vehículo dañado.</p>
        </div>
        <div class="filtros">
          <select [(ngModel)]="filtroUsuarioId" (change)="cargarRentas()" aria-label="Filtrar por cliente">
            <option [ngValue]="0">Ver todos los clientes</option>
            @for (u of usuarios(); track u.id) {
              <option [ngValue]="u.id">{{ u.nombre }}</option>
            }
          </select>
        </div>
      </div>

      @if (cargando()) {
        <div class="ui-empty">Cargando historial…</div>
      } @else if (rentas().length === 0) {
        <div class="ui-empty">
          <p>Todavía no hay rentas registradas.</p>
        </div>
      } @else {
        <div class="ui-grid">
          @for (r of rentas(); track r.id) {
            <article class="ui-card">
              <div class="fila-top">
                <span class="folio tabular">
                  Renta #{{ r.id }} · Del Día {{ r.diaInicio }} al Día {{ r.diaFin }}
                </span>
                <span
                  class="ui-chip"
                  [class.ui-chip-info]="r.estado === 'ACTIVA'"
                  [class.ui-chip-ok]="r.estado === 'FINALIZADA'"
                  [class.ui-chip-danger]="r.estado === 'CON_DANOS'"
                >
                  {{ etiquetaEstado(r.estado) }}
                </span>
              </div>

              <h4 class="vehiculo-titulo">{{ r.vehiculoResumen }}</h4>
              <p class="cliente-sub">Cliente: <strong>{{ r.usuarioNombre }}</strong></p>

              @if (r.estado === 'ACTIVA') {
                <div class="nota-tiempo tabular">
                  Vehículo ocupado: faltan
                  <strong>{{ diasRestantes(r) }} día(s)</strong> para que se libere solo (usa
                  <strong>Avanzar</strong> arriba).
                </div>
              }

              <div class="detalles-pago tabular">
                <div>
                  <span>Total ({{ r.modalidadPago === 'CREDITO' ? 'Crédito' : 'Contado' }})</span>
                  <strong>{{ r.totalConInteres | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</strong>
                </div>
                <div>
                  <span>
                    {{ r.modalidadPago === 'CREDITO' ? r.plazosMeses + ' pagos de' : 'Duración' }}
                  </span>
                  <strong>
                    @if (r.modalidadPago === 'CREDITO') {
                      {{ r.cuotaMensual | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}
                    } @else {
                      {{ r.diasContratados }} día(s)
                    }
                  </strong>
                </div>
              </div>

              @if (r.ofertaCodigo) {
                <small class="cupon-tag">
                  Cupón usado: {{ r.ofertaCodigo }} (-{{ r.descuentoAplicado }}%)
                </small>
              }

              @if (r.estado === 'CON_DANOS') {
                <div class="dano-detalle tabular">
                  <strong>
                    Daño {{ r.severidadDano }} · Multa aplicada:
                    {{ r.montoSancion | currency: 'MXN' : 'symbol-narrow' }}
                  </strong>
                  <span>{{ r.reporteDanos }}</span>
                </div>
              } @else {
                <div class="acciones-renta">
                  <button
                    type="button"
                    class="ui-btn ui-btn-sm ui-btn-danger"
                    (click)="abrirModalDano(r)"
                  >
                    Reportar daño al vehículo
                  </button>
                </div>
              }
            </article>
          }
        </div>
      }
    </section>

    <!-- Modal para reportar daños y sancionar al usuario -->
    @if (rentaADanar(); as rDano) {
      <div class="ui-overlay" (click)="rentaADanar.set(null)">
        <div class="ui-modal" (click)="$event.stopPropagation()">
          <h3>Reportar daño · Renta #{{ rDano.id }}</h3>
          <p class="modal-info">
            Vehículo: <strong>{{ rDano.vehiculoResumen }}</strong><br />
            Se sancionará a: <strong>{{ rDano.usuarioNombre }}</strong> (no podrá rentar hasta pagar la multa)
          </p>

          <form [formGroup]="danoForm" (ngSubmit)="confirmarDano()" class="stack-modal">
            <label class="ui-field">
              <span>¿Qué daño sufrió el vehículo?</span>
              <textarea
                rows="2"
                formControlName="descripcion"
                placeholder="Ej. Golpe en defensa trasera o espejo roto"
              ></textarea>
            </label>

            <div class="dos-cols">
              <label class="ui-field">
                <span>Gravedad del daño</span>
                <select formControlName="severidad">
                  <option value="LEVE">Leve (multa $800)</option>
                  <option value="MODERADO">Moderado (multa $2,500)</option>
                  <option value="GRAVE">Grave (multa $6,000)</option>
                </select>
              </label>

              <label class="ui-field">
                <span>Otro monto ($) <em>opcional</em></span>
                <input type="number" formControlName="montoMulta" min="1" placeholder="Usar automático" />
              </label>
            </div>

            <label class="ui-field">
              <span>¿Qué hacer con el vehículo?</span>
              <select formControlName="destinoVehiculo">
                <option value="TALLER">
                  Mandar a taller (queda No disponible hasta repararlo en Vehículos)
                </option>
                <option value="DISPONIBLE_CON_AVISO">
                  Dejar disponible para rentar (mostrando aviso de daño)
                </option>
              </select>
            </label>

            <div class="pie-modal">
              <button type="button" class="ui-btn ui-btn-ghost" (click)="rentaADanar.set(null)">
                Cancelar
              </button>
              <button type="submit" class="ui-btn ui-btn-danger" [disabled]="guardandoDano()">
                {{ guardandoDano() ? 'Guardando…' : 'Aplicar multa y guardar' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }
  `,
  styles: `
    .panel-renta {
      gap: 0.9rem;
    }
    .panel-renta h3,
    .historial-top h3 {
      margin: 0;
      font-size: 1.15rem;
    }
    .aviso-inline {
      padding: 0.65rem 0.85rem;
      background: var(--alerta-fondo);
      border: 1px solid var(--alerta-borde);
      border-radius: 0.55rem;
      color: var(--alerta-texto);
      font-size: 0.84rem;
    }
    .alerta-bloqueo {
      display: flex;
      flex-direction: column;
      gap: 0.2rem;
      padding: 0.7rem 0.9rem;
      background: var(--peligro-fondo);
      border: 1px solid var(--peligro-borde);
      border-radius: 0.6rem;
      color: var(--peligro-texto);
      font-size: 0.84rem;
    }
    .alerta-bloqueo a {
      color: var(--peligro-texto);
      font-weight: 700;
    }
    .renta-layout {
      display: flex;
      flex-direction: column;
      gap: 0.9rem;
    }
    .fila-principal {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
      gap: 0.9rem;
    }
    .fila-opciones {
      display: grid;
      grid-template-columns: 150px repeat(auto-fit, minmax(240px, 1fr));
      gap: 0.9rem;
      align-items: end;
    }
    @media (max-width: 680px) {
      .fila-principal,
      .fila-opciones {
        grid-template-columns: 1fr;
      }
    }
    .barra-confirmacion {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 0.9rem 1rem;
      border-radius: 0.8rem;
      background: var(--fondo);
      border: 1px solid var(--borde);
    }
    .resumen-sim {
      display: flex;
      flex-wrap: wrap;
      gap: 1.5rem;
    }
    .resumen-sim span {
      display: block;
      font-size: 0.75rem;
      color: var(--texto-suave);
    }
    .resumen-sim strong {
      font-size: 1.05rem;
      color: var(--texto);
    }
    .resumen-sim strong.destacado {
      color: var(--primario-oscuro);
      font-size: 1.2rem;
    }
    .verde {
      display: block;
      font-size: 0.72rem;
      color: var(--exito-texto);
      font-weight: 600;
    }
    .texto-guia {
      margin: 0;
      font-size: 0.85rem;
      color: var(--texto-suave);
    }
    .btn-grande {
      padding: 0.7rem 1.4rem;
      font-size: 0.92rem;
    }
    .historial-top {
      display: flex;
      justify-content: space-between;
      align-items: flex-end;
      flex-wrap: wrap;
      gap: 0.75rem;
    }
    .filtros select {
      padding: 0.5rem 0.75rem;
      border-radius: 0.55rem;
      border: 1px solid var(--borde);
      background: var(--superficie);
      font-size: 0.86rem;
    }
    .fila-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.5rem;
    }
    .folio {
      font-size: 0.76rem;
      font-weight: 600;
      color: var(--texto-suave);
    }
    .vehiculo-titulo {
      margin: 0.15rem 0 0;
      font-size: 1.05rem;
    }
    .cliente-sub {
      margin: 0;
      font-size: 0.84rem;
      color: var(--texto-suave);
    }
    .nota-tiempo {
      padding: 0.45rem 0.65rem;
      border-radius: 0.5rem;
      background: var(--acento-suave);
      border: 1px solid var(--acento-borde);
      color: var(--acento-oscuro);
      font-size: 0.78rem;
    }
    .detalles-pago {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0.6rem;
      padding: 0.6rem 0;
      border-top: 1px solid var(--borde);
      border-bottom: 1px solid var(--borde);
    }
    .detalles-pago span {
      display: block;
      font-size: 0.72rem;
      color: var(--texto-suave);
    }
    .cupon-tag {
      font-size: 0.78rem;
      color: var(--primario-oscuro);
      font-weight: 600;
    }
    .dano-detalle {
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
    .acciones-renta {
      margin-top: auto;
      padding-top: 0.4rem;
      display: flex;
      justify-content: flex-end;
    }
    .modal-info {
      margin: 0.25rem 0 0.85rem;
      font-size: 0.84rem;
      color: var(--texto-suave);
      line-height: 1.5;
    }
    .stack-modal {
      display: flex;
      flex-direction: column;
      gap: 0.85rem;
    }
    .dos-cols {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0.75rem;
    }
    .pie-modal {
      display: flex;
      justify-content: flex-end;
      gap: 0.5rem;
      margin-top: 0.35rem;
    }
  `,
})
export class RentasComponent implements OnInit {
  private readonly ops = inject(OperacionesService);
  private readonly vehiculosSrv = inject(VehiculoService);
  private readonly notif = inject(NotificacionService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  readonly usuarios = signal<Usuario[]>([]);
  readonly vehiculosDisponibles = signal<Vehiculo[]>([]);
  readonly ofertasActivas = signal<Oferta[]>([]);
  readonly rentas = signal<Renta[]>([]);
  readonly simulacion = signal<SimulacionPlan | null>(null);
  readonly avisoCupon = signal<string | null>(null);
  readonly clienteIdActual = signal<number>(0);

  readonly clienteSeleccionadoSancionado = computed(() => {
    const id = this.clienteIdActual();
    const u = this.usuarios().find((item) => item.id === id);
    return u && u.sancionado ? u : null;
  });

  readonly cargando = signal(false);
  readonly contratando = signal(false);
  readonly rentaADanar = signal<Renta | null>(null);
  readonly guardandoDano = signal(false);

  filtroUsuarioId = 0;

  readonly rentaForm = this.fb.group({
    usuarioId: [0, [Validators.required, Validators.min(1)]],
    vehiculoId: [0, [Validators.required, Validators.min(1)]],
    dias: [3, [Validators.required, Validators.min(1)]],
    ofertaCodigo: [''],
    modalidadPago: ['CONTADO' as ModalidadPago, [Validators.required]],
    plazosMeses: [3],
  });

  readonly danoForm = this.fb.group({
    descripcion: ['', [Validators.required]],
    severidad: ['LEVE' as SeveridadDano, [Validators.required]],
    montoMulta: [null as number | null],
    destinoVehiculo: ['TALLER'],
  });

  constructor() {
    effect(() => {
      if (this.ops.versionReloj() > 0) {
        this.cargarTodo();
      }
    });
  }

  ngOnInit(): void {
    const qVehiculo = Number(this.route.snapshot.queryParamMap.get('vehiculoId') || 0);
    const qUsuario = Number(this.route.snapshot.queryParamMap.get('usuarioId') || 0);
    if (qVehiculo > 0) {
      this.rentaForm.patchValue({ vehiculoId: qVehiculo });
    }
    if (qUsuario > 0) {
      this.filtroUsuarioId = qUsuario;
      this.rentaForm.patchValue({ usuarioId: qUsuario });
      this.clienteIdActual.set(qUsuario);
    }
    this.cargarTodo();
  }

  alCambiarCliente(): void {
    this.clienteIdActual.set(Number(this.rentaForm.controls.usuarioId.value || 0));
  }

  diasRestantes(r: Renta): number {
    return Math.max(1, r.diaFin - this.ops.diaActual());
  }

  cargarTodo(): void {
    this.ops.listarUsuarios().subscribe({
      next: (u) => {
        this.usuarios.set(u);
        const sel = Number(this.rentaForm.controls.usuarioId.value || 0);
        if (sel === 0 && u.length > 0) {
          const preferido = u.find((c) => !c.sancionado) ?? u[0];
          if (preferido.id) {
            this.rentaForm.patchValue({ usuarioId: preferido.id });
            this.clienteIdActual.set(preferido.id);
          }
        } else {
          this.clienteIdActual.set(sel);
        }
      },
      error: (e: Error) => this.notif.mostrarError(e.message),
    });

    this.vehiculosSrv.listarDisponibles().subscribe({
      next: (v) => {
        this.vehiculosDisponibles.set(v);
        const actual = Number(this.rentaForm.controls.vehiculoId.value || 0);
        const sigueDisp = v.some((item) => item.id === actual);
        if (!sigueDisp) {
          this.rentaForm.patchValue({ vehiculoId: v[0]?.id ?? 0 });
        }
        this.actualizarSimulacion();
      },
      error: (e: Error) => this.notif.mostrarError(e.message),
    });

    this.ops.listarOfertas().subscribe({
      next: (o) => this.ofertasActivas.set(o.filter((item) => item.activa)),
      error: () => {},
    });

    this.cargarRentas();
  }

  cargarRentas(): void {
    this.cargando.set(true);
    const uid = this.filtroUsuarioId > 0 ? this.filtroUsuarioId : undefined;
    this.ops.listarRentas(uid).subscribe({
      next: (lista) => {
        this.rentas.set(lista);
        this.cargando.set(false);
      },
      error: (err: Error) => {
        this.cargando.set(false);
        this.notif.mostrarError(err.message);
      },
    });
  }

  actualizarSimulacion(): void {
    const raw = this.rentaForm.getRawValue();
    const vehiculoId = Number(raw.vehiculoId);
    const dias = Number(raw.dias);
    this.avisoCupon.set(null);
    if (!vehiculoId || dias < 1) {
      this.simulacion.set(null);
      return;
    }
    this.ops
      .simularRenta(
        vehiculoId,
        dias,
        raw.ofertaCodigo || undefined,
        (raw.modalidadPago as ModalidadPago) || 'CONTADO',
        Number(raw.plazosMeses || 3)
      )
      .subscribe({
        next: (sim) => this.simulacion.set(sim),
        error: (err: Error) => {
          this.simulacion.set(null);
          this.avisoCupon.set(err.message);
        },
      });
  }

  contratar(): void {
    const raw = this.rentaForm.getRawValue();
    if (!raw.usuarioId || raw.usuarioId < 1) {
      this.notif.mostrarError('Selecciona un cliente.');
      return;
    }
    if (!raw.vehiculoId || raw.vehiculoId < 1) {
      this.notif.mostrarError('Selecciona un vehículo disponible.');
      return;
    }
    this.contratando.set(true);
    this.ops
      .crearRenta({
        usuarioId: Number(raw.usuarioId),
        vehiculoId: Number(raw.vehiculoId),
        dias: Number(raw.dias),
        ofertaCodigo: raw.ofertaCodigo || undefined,
        modalidadPago: (raw.modalidadPago as ModalidadPago) || 'CONTADO',
        plazosMeses: Number(raw.plazosMeses || 3),
      })
      .subscribe({
        next: (creada) => {
          this.contratando.set(false);
          this.notif.mostrarExito(
            `¡Listo! Renta #${creada.id} registrada hasta el Día ${creada.diaFin}.`
          );
          this.cargarTodo();
        },
        error: (err: Error) => {
          this.contratando.set(false);
          this.notif.mostrarError(err.message);
        },
      });
  }

  etiquetaEstado(estado: Renta['estado']): string {
    if (estado === 'ACTIVA') return 'En curso (ocupado)';
    if (estado === 'FINALIZADA') return 'Terminada';
    return 'Entregado con daños';
  }

  abrirModalDano(r: Renta): void {
    this.danoForm.reset({
      descripcion: '',
      severidad: 'LEVE',
      montoMulta: null,
      destinoVehiculo: 'TALLER',
    });
    this.rentaADanar.set(r);
  }

  confirmarDano(): void {
    const r = this.rentaADanar();
    if (!r) return;
    if (this.danoForm.invalid) {
      this.danoForm.markAllAsTouched();
      return;
    }
    const raw = this.danoForm.getRawValue();
    this.guardandoDano.set(true);
    this.ops
      .reportarDanos(r.id, {
        descripcion: raw.descripcion ?? '',
        severidad: (raw.severidad as SeveridadDano) || 'LEVE',
        montoMulta: raw.montoMulta ? Number(raw.montoMulta) : null,
        enTaller: raw.destinoVehiculo === 'TALLER',
      })
      .subscribe({
        next: (actualizada) => {
          this.guardandoDano.set(false);
          this.rentaADanar.set(null);
          this.notif.mostrarExito(
            `Daño guardado. Se aplicó multa de $${actualizada.montoSancion} a ${actualizada.usuarioNombre}.`
          );
          this.cargarTodo();
        },
        error: (err: Error) => {
          this.guardandoDano.set(false);
          this.notif.mostrarError(err.message);
        },
      });
  }
}
