import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiError, Cotizacion, MensajeRespuesta, Vehiculo } from '../models/vehiculo.model';

@Injectable({ providedIn: 'root' })
export class VehiculoService {
  private readonly baseUrl = 'http://localhost:8080/api/vehiculos';
  private readonly http = inject(HttpClient);

  listar(): Observable<Vehiculo[]> {
    return this.http
      .get<Vehiculo[]>(this.baseUrl)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  listarDisponibles(): Observable<Vehiculo[]> {
    return this.http
      .get<Vehiculo[]>(`${this.baseUrl}/disponibles`)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  obtener(id: number): Observable<Vehiculo> {
    return this.http
      .get<Vehiculo>(`${this.baseUrl}/${id}`)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  crear(vehiculo: Vehiculo): Observable<Vehiculo> {
    return this.http
      .post<Vehiculo>(this.baseUrl, vehiculo)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  actualizar(id: number, vehiculo: Vehiculo): Observable<Vehiculo> {
    return this.http
      .put<Vehiculo>(`${this.baseUrl}/${id}`, vehiculo)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  eliminar(id: number): Observable<MensajeRespuesta> {
    return this.http
      .delete<MensajeRespuesta>(`${this.baseUrl}/${id}`)
      .pipe(catchError((error) => this.manejarError(error)));
  }

  cotizar(id: number, dias: number, descuento?: number): Observable<Cotizacion> {
    let params = new HttpParams().set('dias', dias);
    if (descuento !== undefined && descuento !== null) {
      params = params.set('descuento', descuento);
    }
    return this.http
      .get<Cotizacion>(`${this.baseUrl}/${id}/cotizar`, { params })
      .pipe(catchError((error) => this.manejarError(error)));
  }

  reparar(id: number): Observable<Vehiculo> {
    return this.http
      .patch<Vehiculo>(`${this.baseUrl}/${id}/reparar`, {})
      .pipe(catchError((error) => this.manejarError(error)));
  }

  private manejarError(error: HttpErrorResponse): Observable<never> {
    let mensaje = 'Ocurrió un error inesperado.';

    const cuerpo = error.error;
    if (cuerpo && typeof cuerpo === 'object' && 'error' in cuerpo) {
      mensaje = (cuerpo as ApiError).error;
    } else if (error.status === 0) {
      mensaje =
        'No se pudo conectar con el servidor. Verifica que el backend esté en ejecución en http://localhost:8080.';
    } else if (typeof cuerpo === 'string' && cuerpo.trim().length > 0) {
      mensaje = cuerpo;
    } else if (error.message) {
      mensaje = error.message;
    }

    return throwError(() => new Error(mensaje));
  }
}
