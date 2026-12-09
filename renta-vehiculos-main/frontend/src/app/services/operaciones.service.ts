import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import {
  ModalidadPago,
  Oferta,
  Renta,
  ReporteDanoPayload,
  ResultadoAvance,
  SimulacionPlan,
  SolicitudRenta,
  Usuario,
} from '../models/operaciones.model';
import { ApiError, MensajeRespuesta } from '../models/vehiculo.model';

@Injectable({ providedIn: 'root' })
export class OperacionesService {
  private readonly api = 'http://localhost:8080/api';
  private readonly http = inject(HttpClient);

  readonly diaActual = signal<number>(1);
  readonly versionReloj = signal<number>(0);

  // ---------- Reloj simulado ----------

  cargarReloj(): void {
    this.http
      .get<{ diaActual: number }>(`${this.api}/simulacion`)
      .pipe(catchError((e) => this.extraerError(e)))
      .subscribe({
        next: (r) => this.diaActual.set(r.diaActual),
        error: () => {},
      });
  }

  avanzarDias(dias: number): Observable<ResultadoAvance> {
    const params = new HttpParams().set('dias', dias);
    return this.http
      .post<ResultadoAvance>(`${this.api}/simulacion/avanzar`, {}, { params })
      .pipe(
        tap((res) => {
          this.diaActual.set(res.diaActual);
          this.versionReloj.update((v) => v + 1);
        }),
        catchError((e) => this.extraerError(e))
      );
  }

  // ---------- Usuarios ----------

  listarUsuarios(): Observable<Usuario[]> {
    return this.http
      .get<Usuario[]>(`${this.api}/usuarios`)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  crearUsuario(usuario: Partial<Usuario>): Observable<Usuario> {
    return this.http
      .post<Usuario>(`${this.api}/usuarios`, usuario)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  actualizarUsuario(id: number, usuario: Partial<Usuario>): Observable<Usuario> {
    return this.http
      .put<Usuario>(`${this.api}/usuarios/${id}`, usuario)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  eliminarUsuario(id: number): Observable<MensajeRespuesta> {
    return this.http
      .delete<MensajeRespuesta>(`${this.api}/usuarios/${id}`)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  recargarSaldo(id: number, monto: number): Observable<Usuario> {
    return this.http
      .post<Usuario>(`${this.api}/usuarios/${id}/recargar`, { monto })
      .pipe(catchError((e) => this.extraerError(e)));
  }

  pagarSancion(id: number): Observable<Usuario> {
    return this.http
      .post<Usuario>(`${this.api}/usuarios/${id}/pagar-sancion`, {})
      .pipe(catchError((e) => this.extraerError(e)));
  }

  // ---------- Ofertas ----------

  listarOfertas(): Observable<Oferta[]> {
    return this.http
      .get<Oferta[]>(`${this.api}/ofertas`)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  crearOferta(oferta: Partial<Oferta>): Observable<Oferta> {
    return this.http
      .post<Oferta>(`${this.api}/ofertas`, oferta)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  actualizarOferta(id: number, oferta: Partial<Oferta>): Observable<Oferta> {
    return this.http
      .put<Oferta>(`${this.api}/ofertas/${id}`, oferta)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  eliminarOferta(id: number): Observable<MensajeRespuesta> {
    return this.http
      .delete<MensajeRespuesta>(`${this.api}/ofertas/${id}`)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  // ---------- Rentas ----------

  listarRentas(usuarioId?: number): Observable<Renta[]> {
    let params = new HttpParams();
    if (usuarioId != null && usuarioId > 0) {
      params = params.set('usuarioId', usuarioId);
    }
    return this.http
      .get<Renta[]>(`${this.api}/rentas`, { params })
      .pipe(catchError((e) => this.extraerError(e)));
  }

  simularRenta(
    vehiculoId: number,
    dias: number,
    ofertaCodigo?: string,
    modalidadPago: ModalidadPago = 'CONTADO',
    plazosMeses?: number
  ): Observable<SimulacionPlan> {
    let params = new HttpParams()
      .set('vehiculoId', vehiculoId)
      .set('dias', dias)
      .set('modalidadPago', modalidadPago);
    if (ofertaCodigo && ofertaCodigo.trim().length > 0) {
      params = params.set('ofertaCodigo', ofertaCodigo.trim());
    }
    if (plazosMeses != null) {
      params = params.set('plazosMeses', plazosMeses);
    }
    return this.http
      .get<SimulacionPlan>(`${this.api}/rentas/simular`, { params })
      .pipe(catchError((e) => this.extraerError(e)));
  }

  crearRenta(payload: SolicitudRenta): Observable<Renta> {
    return this.http
      .post<Renta>(`${this.api}/rentas`, payload)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  reportarDanos(rentaId: number, payload: ReporteDanoPayload): Observable<Renta> {
    return this.http
      .post<Renta>(`${this.api}/rentas/${rentaId}/reportar-danos`, payload)
      .pipe(catchError((e) => this.extraerError(e)));
  }

  private extraerError(err: HttpErrorResponse): Observable<never> {
    const cuerpo = err.error;
    if (cuerpo && typeof cuerpo === 'object' && 'error' in cuerpo) {
      return throwError(() => new Error((cuerpo as ApiError).error));
    }
    if (err.status === 0) {
      return throwError(
        () => new Error('Sin conexión con el servidor en http://localhost:8080.')
      );
    }
    return throwError(() => new Error(err.message || 'Error en la operación.'));
  }
}
