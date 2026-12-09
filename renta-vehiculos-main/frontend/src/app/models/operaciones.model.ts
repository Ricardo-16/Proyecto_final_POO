export interface Usuario {
  id?: number;
  nombre: string;
  correo: string;
  licencia: string;
  saldoCredito: number;
  limiteCredito: number;
  creditoUsado?: number;
  creditoDisponible?: number;
  sancionado?: boolean;
  multaPendiente?: number;
  motivoSancion?: string | null;
}

export interface Oferta {
  id?: number;
  codigo: string;
  descripcion: string;
  porcentajeDescuento: number;
  diasMinimos: number;
  activa: boolean;
}

export type ModalidadPago = 'CONTADO' | 'CREDITO';
export type EstadoRenta = 'ACTIVA' | 'FINALIZADA' | 'CON_DANOS';
export type SeveridadDano = 'LEVE' | 'MODERADO' | 'GRAVE';

export interface Renta {
  id: number;
  usuarioId: number;
  vehiculoId: number;
  usuarioNombre: string;
  vehiculoResumen: string;
  diaInicio: number;
  diasContratados: number;
  diaFin: number;
  ofertaCodigo?: string | null;
  descuentoAplicado: number;
  costoTotal: number;
  modalidadPago: ModalidadPago;
  plazosMeses: number;
  interesAplicado: number;
  totalConInteres: number;
  cuotaMensual: number;
  estado: EstadoRenta;
  reporteDanos?: string | null;
  severidadDano?: SeveridadDano | null;
  montoSancion: number;
}

export interface SimulacionPlan {
  vehiculoId: number;
  dias: number;
  ofertaCodigo: string;
  descuentoAplicado: number;
  costoBase: number;
  modalidadPago: ModalidadPago;
  plazosMeses: number;
  interesAplicado: number;
  totalConInteres: number;
  cuotaMensual: number;
}

export interface SolicitudRenta {
  usuarioId: number;
  vehiculoId: number;
  dias: number;
  ofertaCodigo?: string;
  modalidadPago: ModalidadPago;
  plazosMeses?: number;
}

export interface ReporteDanoPayload {
  descripcion: string;
  severidad: SeveridadDano;
  montoMulta?: number | null;
  enTaller: boolean;
}

export interface ResultadoAvance {
  diaAnterior: number;
  diaActual: number;
  rentasFinalizadas: number;
  idsFinalizadas: number[];
}
