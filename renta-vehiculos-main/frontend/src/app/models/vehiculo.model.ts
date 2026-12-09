export type VehiculoTipo = 'AUTOMOVIL' | 'MOTOCICLETA';

export interface VehiculoBase {
  id?: number;
  tipo: VehiculoTipo;
  marca: string;
  modelo: string;
  anio: number;
  tarifaDiaria: number;
  disponible: boolean;
  danado?: boolean;
  notasDano?: string | null;
}

export interface Automovil extends VehiculoBase {
  tipo: 'AUTOMOVIL';
  numPuertas: number;
  tieneAireAcondicionado: boolean;
}

export interface Motocicleta extends VehiculoBase {
  tipo: 'MOTOCICLETA';
  cilindrada: number;
  incluyeCasco: boolean;
}

export type Vehiculo = Automovil | Motocicleta;

export interface Cotizacion {
  vehiculoId: number;
  dias: number;
  descuentoAplicado: number;
  costoTotal: number;
}

export interface ApiError {
  error: string;
}

export interface MensajeRespuesta {
  mensaje: string;
}
