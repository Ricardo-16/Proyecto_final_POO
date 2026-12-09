import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Oferta } from '../../models/operaciones.model';
import { NotificacionService } from '../../services/notificacion.service';
import { OperacionesService } from '../../services/operaciones.service';

@Component({
  selector: 'app-ofertas',
  imports: [ReactiveFormsModule],
  template: `
    <section class="ui-page">
      <header class="ui-header">
        <div>
          <h2>Ofertas y Descuentos</h2>
          <p class="ui-sub">Cupones aplicables al cálculo polimórfico de rentas (1% a 50%).</p>
        </div>
        <div class="ui-actions">
          <button type="button" class="ui-btn ui-btn-primary" (click)="modalAbierto.set(true)">
            Nueva oferta
          </button>
        </div>
      </header>

      @if (cargando()) {
        <div class="ui-empty">Cargando ofertas…</div>
      } @else if (ofertas().length === 0) {
        <div class="ui-empty">
          <p>No hay ofertas configuradas.</p>
        </div>
      } @else {
        <div class="ui-grid">
          @for (o of ofertas(); track o.id) {
            <article class="ui-card">
              <div class="top-row">
                <span class="codigo tabular">{{ o.codigo }}</span>
                <span
                  class="ui-chip"
                  [class.ui-chip-ok]="o.activa"
                  [class.ui-chip-warn]="!o.activa"
                >
                  {{ o.activa ? 'Activa' : 'Pausada' }}
                </span>
              </div>

              <p class="pct tabular">-{{ o.porcentajeDescuento }}% <span>de descuento</span></p>
              <p class="desc">{{ o.descripcion }}</p>
              <small class="requisito tabular">Mínimo requerido: {{ o.diasMinimos }} día(s)</small>

              <div class="acciones">
                <button
                  type="button"
                  class="ui-btn ui-btn-sm ui-btn-ghost"
                  (click)="alternarEstado(o)"
                >
                  {{ o.activa ? 'Pausar' : 'Activar' }}
                </button>
                <button
                  type="button"
                  class="ui-btn ui-btn-sm ui-btn-danger"
                  (click)="eliminar(o)"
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
      <div class="ui-overlay" (click)="modalAbierto.set(false)">
        <div class="ui-modal" (click)="$event.stopPropagation()">
          <h3>Crear oferta promocional</h3>
          <form [formGroup]="form" (ngSubmit)="guardar()" class="stack">
            <label class="ui-field">
              <span>Código promocional</span>
              <input type="text" formControlName="codigo" placeholder="EJ. VERANO25" />
            </label>
            <label class="ui-field">
              <span>Descripción</span>
              <input
                type="text"
                formControlName="descripcion"
                placeholder="Descuento especial de temporada"
              />
            </label>
            <div class="cols">
              <label class="ui-field">
                <span>Descuento (%)</span>
                <input type="number" formControlName="porcentajeDescuento" min="1" max="50" />
              </label>
              <label class="ui-field">
                <span>Días mínimos</span>
                <input type="number" formControlName="diasMinimos" min="1" />
              </label>
            </div>
            <div class="pie">
              <button type="button" class="ui-btn ui-btn-ghost" (click)="modalAbierto.set(false)">
                Cancelar
              </button>
              <button type="submit" class="ui-btn ui-btn-primary" [disabled]="guardando()">
                {{ guardando() ? 'Guardando…' : 'Crear oferta' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }
  `,
  styles: `
    .top-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .codigo {
      font-weight: 800;
      font-size: 0.95rem;
      letter-spacing: 0.04em;
      padding: 0.25rem 0.6rem;
      border-radius: 0.45rem;
      background: var(--primario-suave);
      color: var(--primario-oscuro);
    }
    .pct {
      margin: 0.25rem 0 0;
      font-size: 1.5rem;
      font-weight: 800;
      color: var(--texto);
    }
    .pct span {
      font-size: 0.82rem;
      font-weight: 500;
      color: var(--texto-suave);
    }
    .desc {
      margin: 0;
      font-size: 0.88rem;
      color: var(--texto);
    }
    .requisito {
      color: var(--texto-suave);
      font-size: 0.78rem;
    }
    .acciones {
      display: flex;
      gap: 0.45rem;
      margin-top: auto;
      padding-top: 0.5rem;
    }
    .stack {
      display: flex;
      flex-direction: column;
      gap: 0.85rem;
      margin-top: 0.75rem;
    }
    .cols {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0.75rem;
    }
    .pie {
      display: flex;
      justify-content: flex-end;
      gap: 0.5rem;
      margin-top: 0.4rem;
    }
  `,
})
export class OfertasComponent implements OnInit {
  private readonly ops = inject(OperacionesService);
  private readonly notif = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly ofertas = signal<Oferta[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly modalAbierto = signal(false);

  readonly form = this.fb.group({
    codigo: ['', [Validators.required, Validators.minLength(3)]],
    descripcion: ['', [Validators.required]],
    porcentajeDescuento: [15, [Validators.required, Validators.min(1), Validators.max(50)]],
    diasMinimos: [3, [Validators.required, Validators.min(1)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.ops.listarOfertas().subscribe({
      next: (data) => {
        this.ofertas.set(data);
        this.cargando.set(false);
      },
      error: (err: Error) => {
        this.cargando.set(false);
        this.notif.mostrarError(err.message);
      },
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.guardando.set(true);
    this.ops
      .crearOferta({
        codigo: v.codigo ?? '',
        descripcion: v.descripcion ?? '',
        porcentajeDescuento: Number(v.porcentajeDescuento),
        diasMinimos: Number(v.diasMinimos),
        activa: true,
      })
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.modalAbierto.set(false);
          this.form.reset({ codigo: '', descripcion: '', porcentajeDescuento: 15, diasMinimos: 3 });
          this.notif.mostrarExito('Oferta creada.');
          this.cargar();
        },
        error: (err: Error) => {
          this.guardando.set(false);
          this.notif.mostrarError(err.message);
        },
      });
  }

  alternarEstado(o: Oferta): void {
    if (o.id == null) return;
    this.ops.actualizarOferta(o.id, { ...o, activa: !o.activa }).subscribe({
      next: () => {
        this.notif.mostrarExito(o.activa ? 'Oferta pausada.' : 'Oferta activada.');
        this.cargar();
      },
      error: (err: Error) => this.notif.mostrarError(err.message),
    });
  }

  eliminar(o: Oferta): void {
    if (o.id == null) return;
    this.ops.eliminarOferta(o.id).subscribe({
      next: () => {
        this.notif.mostrarExito('Oferta eliminada.');
        this.cargar();
      },
      error: (err: Error) => this.notif.mostrarError(err.message),
    });
  }
}
