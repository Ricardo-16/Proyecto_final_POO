import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Cotizacion, Vehiculo } from '../../models/vehiculo.model';
import { NotificacionService } from '../../services/notificacion.service';
import { OperacionesService } from '../../services/operaciones.service';
import { VehiculoService } from '../../services/vehiculo.service';

interface Atributo {
  etiqueta: string;
  valor: string;
}

@Component({
  selector: 'app-vehiculo-list',
  imports: [RouterLink, ReactiveFormsModule, CurrencyPipe],
  templateUrl: './vehiculo-list.component.html',
  styleUrl: './vehiculo-list.component.css',
})
export class VehiculoListComponent implements OnInit {
  private readonly vehiculoService = inject(VehiculoService);
  private readonly operaciones = inject(OperacionesService);
  private readonly notificaciones = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly reparandoId = signal<number | null>(null);

  constructor() {
    effect(() => {
      if (this.operaciones.versionReloj() > 0) {
        this.cargar();
      }
    });
  }

  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly cargando = signal(false);
  readonly soloDisponibles = signal(false);

  readonly vehiculoAEliminar = signal<Vehiculo | null>(null);
  readonly eliminando = signal(false);

  readonly vehiculoACotizar = signal<Vehiculo | null>(null);
  readonly cotizando = signal(false);
  readonly cotizacion = signal<Cotizacion | null>(null);

  readonly cotizacionForm = this.fb.group({
    dias: [7, [Validators.required, Validators.min(1)]],
    descuento: [null as number | null, [Validators.min(0), Validators.max(50)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    const peticion = this.soloDisponibles()
      ? this.vehiculoService.listarDisponibles()
      : this.vehiculoService.listar();

    peticion.subscribe({
      next: (data) => {
        this.vehiculos.set(data);
        this.cargando.set(false);
      },
      error: (error: Error) => {
        this.cargando.set(false);
        this.notificaciones.mostrarError(error.message);
      },
    });
  }

  alternarDisponibles(): void {
    this.soloDisponibles.update((valor) => !valor);
    this.cargar();
  }

  etiquetaTipo(vehiculo: Vehiculo): string {
    return vehiculo.tipo === 'AUTOMOVIL' ? 'Automóvil' : 'Motocicleta';
  }

  atributos(vehiculo: Vehiculo): Atributo[] {
    if (vehiculo.tipo === 'AUTOMOVIL') {
      return [
        { etiqueta: 'Puertas', valor: String(vehiculo.numPuertas) },
        {
          etiqueta: 'Aire acondicionado',
          valor: vehiculo.tieneAireAcondicionado ? 'Sí' : 'No',
        },
      ];
    }
    return [
      { etiqueta: 'Cilindrada', valor: `${vehiculo.cilindrada} cc` },
      { etiqueta: 'Incluye casco', valor: vehiculo.incluyeCasco ? 'Sí' : 'No' },
    ];
  }

  pedirEliminar(vehiculo: Vehiculo): void {
    this.vehiculoAEliminar.set(vehiculo);
  }

  cancelarEliminar(): void {
    this.vehiculoAEliminar.set(null);
  }

  confirmarEliminar(): void {
    const vehiculo = this.vehiculoAEliminar();
    if (!vehiculo || vehiculo.id == null) {
      return;
    }

    this.eliminando.set(true);
    this.vehiculoService.eliminar(vehiculo.id).subscribe({
      next: (respuesta) => {
        this.eliminando.set(false);
        this.vehiculoAEliminar.set(null);
        this.notificaciones.mostrarExito(respuesta?.mensaje ?? 'Vehículo eliminado correctamente.');
        this.cargar();
      },
      error: (error: Error) => {
        this.eliminando.set(false);
        this.notificaciones.mostrarError(error.message);
      },
    });
  }

  abrirCotizar(vehiculo: Vehiculo): void {
    this.cotizacion.set(null);
    this.cotizacionForm.reset({ dias: 7, descuento: null });
    this.vehiculoACotizar.set(vehiculo);
  }

  cerrarCotizar(): void {
    this.vehiculoACotizar.set(null);
    this.cotizacion.set(null);
  }

  cotizar(): void {
    const vehiculo = this.vehiculoACotizar();
    if (!vehiculo || vehiculo.id == null) {
      return;
    }
    if (this.cotizacionForm.invalid) {
      this.cotizacionForm.markAllAsTouched();
      return;
    }

    const valores = this.cotizacionForm.getRawValue();
    const dias = Number(valores.dias);
    const descuento =
      typeof valores.descuento === 'number' && !Number.isNaN(valores.descuento)
        ? valores.descuento
        : undefined;

    this.cotizando.set(true);
    this.vehiculoService.cotizar(vehiculo.id, dias, descuento).subscribe({
      next: (resultado) => {
        this.cotizando.set(false);
        this.cotizacion.set(resultado);
      },
      error: (error: Error) => {
        this.cotizando.set(false);
        this.notificaciones.mostrarError(error.message);
      },
    });
  }

  mostrarErrorCotizacion(campo: 'dias' | 'descuento'): boolean {
    const control = this.cotizacionForm.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  repararVehiculo(vehiculo: Vehiculo): void {
    if (vehiculo.id == null || this.reparandoId() != null) {
      return;
    }
    this.reparandoId.set(vehiculo.id);
    this.vehiculoService.reparar(vehiculo.id).subscribe({
      next: () => {
        this.reparandoId.set(null);
        this.notificaciones.mostrarExito('Vehículo marcado como reparado y disponible.');
        this.cargar();
      },
      error: (err: Error) => {
        this.reparandoId.set(null);
        this.notificaciones.mostrarError(err.message);
      },
    });
  }
}
