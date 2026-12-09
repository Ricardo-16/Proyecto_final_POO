import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Vehiculo, VehiculoTipo } from '../../models/vehiculo.model';
import { NotificacionService } from '../../services/notificacion.service';
import { VehiculoService } from '../../services/vehiculo.service';

@Component({
  selector: 'app-vehiculo-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './vehiculo-form.component.html',
  styleUrl: './vehiculo-form.component.css',
})
export class VehiculoFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly vehiculoService = inject(VehiculoService);
  private readonly notificaciones = inject(NotificacionService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly form = this.fb.group({
    tipo: ['AUTOMOVIL' as VehiculoTipo, Validators.required],
    marca: ['', [Validators.required, Validators.maxLength(60)]],
    modelo: ['', [Validators.required, Validators.maxLength(60)]],
    anio: [new Date().getFullYear(), [Validators.required, Validators.min(1980), Validators.max(2027)]],
    tarifaDiaria: [null as number | null, [Validators.required, Validators.min(0.01)]],
    disponible: [true],
    numPuertas: [4, [Validators.required, Validators.min(2), Validators.max(5)]],
    tieneAireAcondicionado: [false],
    cilindrada: [250, [Validators.required, Validators.min(50), Validators.max(2500)]],
    incluyeCasco: [false],
  });

  readonly tipoActual = toSignal(this.form.controls.tipo.valueChanges, {
    initialValue: 'AUTOMOVIL' as VehiculoTipo,
  });

  readonly guardando = signal(false);
  readonly cargando = signal(false);
  readonly modoEdicion = signal(false);

  private vehiculoId: number | null = null;

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.vehiculoId = Number(idParam);
      this.modoEdicion.set(true);
      this.cargarVehiculo(this.vehiculoId);
    }
  }

  private cargarVehiculo(id: number): void {
    this.cargando.set(true);
    this.vehiculoService.obtener(id).subscribe({
      next: (vehiculo) => {
        this.cargando.set(false);
        if (vehiculo.tipo === 'AUTOMOVIL') {
          this.form.patchValue({
            tipo: vehiculo.tipo,
            marca: vehiculo.marca,
            modelo: vehiculo.modelo,
            anio: vehiculo.anio,
            tarifaDiaria: vehiculo.tarifaDiaria,
            disponible: vehiculo.disponible,
            numPuertas: vehiculo.numPuertas,
            tieneAireAcondicionado: vehiculo.tieneAireAcondicionado,
          });
        } else {
          this.form.patchValue({
            tipo: vehiculo.tipo,
            marca: vehiculo.marca,
            modelo: vehiculo.modelo,
            anio: vehiculo.anio,
            tarifaDiaria: vehiculo.tarifaDiaria,
            disponible: vehiculo.disponible,
            cilindrada: vehiculo.cilindrada,
            incluyeCasco: vehiculo.incluyeCasco,
          });
        }
      },
      error: (error: Error) => {
        this.cargando.set(false);
        this.notificaciones.mostrarError(error.message);
        this.router.navigate(['/vehiculos']);
      },
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();
    const base = {
      marca: (valores.marca ?? '').trim(),
      modelo: (valores.modelo ?? '').trim(),
      anio: Number(valores.anio),
      tarifaDiaria: Number(valores.tarifaDiaria),
      disponible: Boolean(valores.disponible),
    };

    const vehiculo: Vehiculo =
      valores.tipo === 'AUTOMOVIL'
        ? {
            ...base,
            tipo: 'AUTOMOVIL',
            numPuertas: Number(valores.numPuertas),
            tieneAireAcondicionado: Boolean(valores.tieneAireAcondicionado),
          }
        : {
            ...base,
            tipo: 'MOTOCICLETA',
            cilindrada: Number(valores.cilindrada),
            incluyeCasco: Boolean(valores.incluyeCasco),
          };

    this.guardando.set(true);
    const peticion =
      this.modoEdicion() && this.vehiculoId != null
        ? this.vehiculoService.actualizar(this.vehiculoId, vehiculo)
        : this.vehiculoService.crear(vehiculo);

    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        this.notificaciones.mostrarExito(
          this.modoEdicion()
            ? 'Vehículo actualizado correctamente.'
            : 'Vehículo creado correctamente.',
        );
        this.router.navigate(['/vehiculos']);
      },
      error: (error: Error) => {
        this.guardando.set(false);
        this.notificaciones.mostrarError(error.message);
      },
    });
  }

  cancelar(): void {
    this.router.navigate(['/vehiculos']);
  }

  mostrarErrorCampo(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }
}
