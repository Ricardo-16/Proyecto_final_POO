import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NotificacionService } from './services/notificacion.service';
import { OperacionesService } from './services/operaciones.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly notificaciones = inject(NotificacionService);
  private readonly operaciones = inject(OperacionesService);

  readonly notificacion = this.notificaciones.notificacion;
  readonly diaActual = this.operaciones.diaActual;
  readonly avanzando = signal(false);
  diasPersonalizados = 1;

  ngOnInit(): void {
    this.operaciones.cargarReloj();
  }

  avanzar(dias: number): void {
    if (dias < 1 || this.avanzando()) {
      return;
    }
    this.avanzando.set(true);
    this.operaciones.avanzarDias(dias).subscribe({
      next: (res) => {
        this.avanzando.set(false);
        const extra =
          res.rentasFinalizadas > 0
            ? ` · ${res.rentasFinalizadas} renta(s) finalizada(s) y vehículo(s) liberado(s).`
            : '';
        this.notificaciones.mostrarExito(`Avanzaste al Día #${res.diaActual}${extra}`);
      },
      error: (err: Error) => {
        this.avanzando.set(false);
        this.notificaciones.mostrarError(err.message);
      },
    });
  }

  cerrarNotificacion(): void {
    this.notificaciones.limpiar();
  }
}
