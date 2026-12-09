import { Injectable, signal } from '@angular/core';

export type NotificacionTipo = 'exito' | 'error';

export interface Notificacion {
  tipo: NotificacionTipo;
  texto: string;
}

@Injectable({ providedIn: 'root' })
export class NotificacionService {
  private readonly _notificacion = signal<Notificacion | null>(null);
  readonly notificacion = this._notificacion.asReadonly();

  private temporizador: ReturnType<typeof setTimeout> | null = null;

  mostrarExito(texto: string): void {
    this.mostrar({ tipo: 'exito', texto });
  }

  mostrarError(texto: string): void {
    this.mostrar({ tipo: 'error', texto });
  }

  limpiar(): void {
    if (this.temporizador) {
      clearTimeout(this.temporizador);
      this.temporizador = null;
    }
    this._notificacion.set(null);
  }

  private mostrar(notificacion: Notificacion): void {
    this.limpiar();
    this._notificacion.set(notificacion);
    this.temporizador = setTimeout(() => this._notificacion.set(null), 5000);
  }
}
