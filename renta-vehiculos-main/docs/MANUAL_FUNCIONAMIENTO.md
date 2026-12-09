# Manual 2 · Funcionamiento y Lógica del Sistema

> **Sistema de Renta de Vehículos** — Proyecto Final de Programación Orientada a Objetos en Java
> Backend: Java 17 + Spring Boot 3.5.3 + SQLite (JDBC) · Frontend: Angular 22
> Prerrequisito: tener el sistema corriendo siguiendo el [Manual 1 · Instalación y Ejecución](MANUAL_INSTALACION.md).

Este manual explica **cómo funciona el programa por dentro y por fuera**: arquitectura de capas, cómo se aplican los 4 pilares de la POO y la programación estructurada, fórmulas exactas de negocio (tarifas, descuentos, crédito, calendario simulado y sanciones), diseño de la base de datos SQLite, referencia completa de la API REST, recorrido de cada pantalla y un guion sugerido para la demostración en vivo.

---

## Índice

1. [Visión general y arquitectura en capas](#1-visión-general-y-arquitectura-en-capas)
2. [Los 4 pilares de la POO y la Programación Estructurada](#2-los-4-pilares-de-la-poo-y-la-programación-estructurada)
3. [Reglas de negocio y fórmulas exactas](#3-reglas-de-negocio-y-fórmulas-exactas)
4. [Ciclo de vida de una renta, reloj simulado y daños](#4-ciclo-de-vida-de-una-renta-reloj-simulado-y-daños)
5. [Base de datos SQLite y persistencia JDBC](#5-base-de-datos-sqlite-y-persistencia-jdbc)
6. [Catálogo completo de la API REST](#6-catálogo-completo-de-la-api-rest)
7. [Manejo global de errores y validaciones](#7-manejo-global-de-errores-y-validaciones)
8. [Guía de pantallas y arquitectura del Frontend Angular](#8-guía-de-pantallas-y-arquitectura-del-frontend-angular)
9. [Datos iniciales de demostración](#9-datos-iniciales-de-demostración)
10. [Guion paso a paso para la demostración en vivo](#10-guion-paso-a-paso-para-la-demostración-en-vivo)

---

## 1. Visión general y arquitectura en capas

El sistema resuelve la operación completa de una agencia de renta de vehículos: inventario polimórfico (automóviles y motocicletas), cartera de clientes con saldo y línea de crédito, cupones de descuento, historial de rentas, avance simulado de días para vencimientos automáticos y control de daños con sanciones.

```text
┌─────────────────────────────────────────────────────────────────────────┐
│  FRONTEND · Angular 22 (http://localhost:4200)                          │
│  Vistas: Vehículos · Rentar/Historial · Clientes · Cupones · Calendario │
│  Servicios HTTP (provideHttpClient) + Signals reactivos                 │
└──────────────────────────────────┬──────────────────────────────────────┘
                                   │ JSON / HTTP (CORS habilitado: *)
                                   ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  CAPA API · com.renta.controller (http://localhost:8080/api/*)          │
│  VehiculoController · UsuarioController · OfertaController              │
│  RentaController · SimulacionController · GlobalExceptionHandler        │
└─────────────────────────┬───────────────────────────┬───────────────────┘
                          │                           │
                          ▼                           │
┌─────────────────────────────────────────┐           │
│  CAPA SERVICIO · com.renta.service      │           │
│  RentaService (crédito, reloj, daños)   │           │
└─────────────────────────┬───────────────┘           │
                          │                           │
                          ▼                           ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  CAPA CONTRATOS Y DATOS · com.renta.interfaces + com.renta.repository   │
│  IRepositorio<T>                                                        │
│  VehiculoRepository · UsuarioRepository · OfertaRepository              │
│  RentaRepository · SimulacionRepository                                 │
└──────────────────────────────────┬──────────────────────────────────────┘
                                   │ JDBC puro (PreparedStatement)
                                   ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  BASE DE DATOS EMBEBIDA · backend/renta_vehiculos.db (SQLite)           │
│  Tablas: vehiculos · usuarios · ofertas · rentas · estado_sistema       │
└─────────────────────────────────────────────────────────────────────────┘
```

### Principio de separación de responsabilidades (SRP)
- **Modelos (`com.renta.model`):** encapsulan los datos, validan sus propias reglas (invariantes) y calculan el costo base de renta mediante polimorfismo. **No** saben nada de HTTP ni de SQL.
- **Servicio (`RentaService`):** orquesta operaciones que cruzan varias entidades (cobrar a un cliente, bloquear un vehículo, aplicar cupón, calcular financiamiento, avanzar el reloj, sancionar por daños).
- **Repositorios (`com.renta.repository`):** traducen entre objetos Java y filas de SQLite usando únicamente `PreparedStatement` y `try-with-resources`.
- **Controladores (`com.renta.controller`):** reciben/devuelven JSON y códigos HTTP; no contienen consultas SQL ni fórmulas financieras.
- **Frontend (`frontend/src/app`):** presenta la información, valida formularios en cliente y consume exclusivamente la API REST; **no** recalcula precios por su cuenta (la fuente de verdad siempre es Java).

---

## 2. Los 4 pilares de la POO y la Programación Estructurada

Esta sección sirve como mapa exacto para localizar y explicar cada requisito de la rúbrica directamente en el código fuente.

### 2.1 Abstracción
Se implementa en dos niveles complementarios:

1. **Interfaz genérica `IRepositorio<T>`** (`backend/src/main/java/com/renta/interfaces/IRepositorio.java`):
   Define el contrato CRUD estándar (`crear`, `obtenerTodos`, `obtenerPorId`, `actualizar`, `eliminar`). Cuatro repositorios distintos la implementan:
   - `VehiculoRepository implements IRepositorio<Vehiculo>`
   - `UsuarioRepository implements IRepositorio<Usuario>`
   - `OfertaRepository implements IRepositorio<Oferta>`
   - `RentaRepository implements IRepositorio<Renta>`

   Gracias a esto, controladores como `VehiculoController`, `UsuarioController` y `OfertaController` dependen del **contrato** (`IRepositorio<T>`) y no de la clase concreta de SQLite.

2. **Clase abstracta `Vehiculo`** (`backend/src/main/java/com/renta/model/Vehiculo.java`):
   Declara los atributos y comportamientos comunes de toda la flota, pero **no puede instanciarse directamente**. Obliga a cada subclase concreta a implementar dos métodos abstractos:
   - `public abstract double calcularCostoRenta(int dias);`
   - `protected abstract void validarAtributosEspecificos();`

### 2.2 Encapsulamiento
- Todos los atributos de estado en `Vehiculo`, `Automovil`, `Motocicleta`, `Usuario`, `Oferta` y `Renta` son **`private`**.
- **Constructores sobrecargados:**
  - `Vehiculo`: 3 constructores (`protected Vehiculo()`, sin `id`, y con `id`).
  - `Automovil`, `Motocicleta`, `Usuario`, `Oferta`: 2 constructores cada uno (vacío para deserialización JSON + completo validado).
- **Setters con validación de dominio** que lanzan `IllegalArgumentException` si se intenta dejar un objeto en estado inválido:
  - `Vehiculo`: `marca` y `modelo` no vacíos, `anio` entre `1980` y `2027`, `tarifaDiaria > 0`.
  - `Automovil`: `numPuertas` entre `2` y `5`.
  - `Motocicleta`: `cilindrada` entre `50` y `2500` cc.
  - `Usuario`: `nombre` no vacío, `correo` con `@`, `licencia` ≥ 4 caracteres, saldos/multas ≥ 0.
  - `Oferta`: `codigo` ≥ 3 caracteres (se normaliza a mayúsculas), `porcentajeDescuento` entre `1%` y `50%`, `diasMinimos ≥ 1`.
- **Patrón *Template Method* en `Vehiculo#validar()`:** como Jackson utiliza el constructor vacío al leer JSON, podría llegar un payload omitiendo campos (dejando `null` o `0`). Antes de guardar o actualizar en SQLite, `VehiculoRepository` invoca `v.validar()`, que verifica todos los campos comunes y delega en `validarAtributosEspecificos()` de la subclase.

### 2.3 Herencia
- `Automovil extends Vehiculo` y `Motocicleta extends Vehiculo`.
- Ambas clases reutilizan los 8 atributos comunes y los setters de la clase padre invocando `super(id, marca, modelo, anio, tarifaDiaria, disponible)` y añaden únicamente sus atributos propios (`numPuertas`, `tieneAireAcondicionado` vs `cilindrada`, `incluyeCasco`).
- Además, `GlobalExceptionHandler extends ResponseEntityExceptionHandler` hereda la infraestructura de manejo de errores de Spring MVC para unificar todas las respuestas en JSON.

### 2.4 Polimorfismo (dinámico y estático)
1. **Polimorfismo dinámico (sobreescritura con `@Override`):**
   - `Automovil#calcularCostoRenta(int)` cobra cargo diario por A/C y aplica descuento semanal a partir de 7 días.
   - `Motocicleta#calcularCostoRenta(int)` aplica seguro del 15% para cilindrada ≥ 500cc y cargo fijo por casco.
   - Tanto `VehiculoController#cotizar` como `RentaService#simularRenta` operan sobre una referencia de tipo **`Vehiculo`**: Java decide en tiempo de ejecución cuál fórmula ejecutar sin usar `if (v instanceof ...)`.
   - En la deserialización JSON, las anotaciones `@JsonTypeInfo(property = "tipo")` y `@JsonSubTypes` en `Vehiculo` permiten que Jackson instancie automáticamente `Automovil` o `Motocicleta` según el campo `"tipo"` del JSON.
2. **Polimorfismo estático (sobrecarga de métodos y constructores):**
   - `Vehiculo#calcularCostoRenta(int dias)` (abstracto, implementado por cada subclase).
   - `Vehiculo#calcularCostoRenta(int dias, double porcentajeDescuento)` (en `Vehiculo`: valida `0% ≤ descuento ≤ 50%`, invoca al método polimórfico `calcularCostoRenta(dias)` y descuenta el porcentaje).

### 2.5 Programación Estructurada
| Estructura | Dónde se utiliza | Propósito real |
| :--- | :--- | :--- |
| **`if / else`** | Todos los modelos, `RentaService` y controladores | Validaciones de invariantes, reglas de cobro, verificación de saldo y sanciones |
| **`switch`** | `VehiculoRepository#mapearVehiculo` y `RentaService` (`normalizarSeveridad`, `resolverMontoMulta`) | Reconstruir `Automovil` o `Motocicleta` desde SQLite; mapear severidad de daño a multa |
| **`for`** | `VehiculoController#listarDisponibles` y `RentaService#avanzarDias` | Filtrar unidades disponibles; recorrer rentas vencidas para finalizarlas y liberar vehículos |
| **`while`** | Los 4 repositorios (`while (rs.next())`) y `GlobalExceptionHandler#mensajeJsonInvalido` | Iterar filas del `ResultSet` de SQLite; recorrer la cadena de causas de excepciones |
| **`try-catch` / `try-with-resources`** | `VehiculoController`, los 5 repositorios JDBC y `GlobalExceptionHandler` | Cierre garantizado de `Connection`/`PreparedStatement`/`ResultSet` y conversión de errores a respuestas HTTP controladas |

---

## 3. Reglas de negocio y fórmulas exactas

### 3.1 Fórmula de Automóvil (`Automovil#calcularCostoRenta`)

1. Valida `dias > 0`.
2. Costo base: $\text{total} = \text{tarifaDiaria} \times \text{dias}$.
3. Si `tieneAireAcondicionado == true`: suma `\$150.00` por cada día ($\text{total} += 150 \times \text{dias}$).
4. Si `dias >= 7` (renta semanal): aplica 10% de descuento ($\text{total} = \text{total} \times 0.90$).

**Ejemplo numérico:** Toyota Corolla (`\$600/día`, con A/C) rentado por **7 días**:
- Base + A/C: $(600 + 150) \times 7 = \$5,250.00$
- Descuento semanal (-10%): $5,250 \times 0.90 = \mathbf{\$4,725.00}$

### 3.2 Fórmula de Motocicleta (`Motocicleta#calcularCostoRenta`)

1. Valida `dias > 0`.
2. Costo base: $\text{total} = \text{tarifaDiaria} \times \text{dias}$.
3. Si `cilindrada >= 500`: aplica seguro de alta cilindrada del 15% ($\text{total} = \text{total} \times 1.15$).
4. Si `incluyeCasco == true`: suma tarifa fija única de `\$80.00` ($\text{total} += 80$).

**Ejemplo numérico:** Yamaha MT-07 (`\$400/día`, `689 cc`, con casco) rentada por **3 días**:
- Base: $400 \times 3 = \$1,200.00$
- Seguro alta cilindrada (+15%): $1,200 \times 1.15 = \$1,380.00$
- Tarifa fija casco: $1,380 + 80 = \mathbf{\$1,460.00}$

### 3.3 Aplicación de cupones / ofertas (`Vehiculo#calcularCostoRenta(dias, descuento)`)

Cuando se selecciona una oferta en `/rentas` (por ejemplo `BIENVENIDO10` o `SEMANA20`):
1. `RentaService#resolverDescuentoOferta` valida que el código exista, que `activa == true` y que `dias >= oferta.diasMinimos`.
2. Invoca la sobrecarga `vehiculo.calcularCostoRenta(dias, porcentajeDescuento)`:
   $$\text{costoFinal} = \text{costoBase} - \left(\text{costoBase} \times \frac{\text{descuento}}{100}\right)$$

**Ejemplo numérico:** continuando con la Yamaha MT-07 (3 días = `\$1,460.00`) + cupón `BIENVENIDO10` (-10%):
- $1,460.00 - (1,460.00 \times 0.10) = \mathbf{\$1,314.00}$

### 3.4 Modalidades de pago y simulación de crédito (`RentaService`)

Al contratar una renta, el cliente elige entre dos modalidades:

| Modalidad | Regla de cálculo | Efecto sobre el usuario | Validación de bloqueo |
| :--- | :--- | :--- | :--- |
| **`CONTADO`** | `plazosMeses = 1`, `interesAplicado = 0`, `totalConInteres = costoBase`, `cuotaMensual = costoBase` | Se descuenta `costoBase` de `saldoCredito` | Error `400` si `saldoCredito < costoBase` |
| **`CREDITO`** | Plazos válidos: **3, 6 o 12 meses**. Tasa anual fija **10%**:<br>$\text{interes} = \text{costoBase} \times 0.10 \times \frac{\text{plazos}}{12}$<br>$\text{totalConInteres} = \text{costoBase} + \text{interes}$<br>$\text{cuotaMensual} = \frac{\text{totalConInteres}}{\text{plazos}}$ | Se suma `totalConInteres` a `creditoUsado` (reduciendo `creditoDisponible = limiteCredito - creditoUsado`) | Error `400` si `creditoDisponible < totalConInteres` |

**Ejemplo numérico (Crédito 6 meses):** Yamaha MT-07 (`\$1,460.00` sin cupón) a **6 meses**:
- Interés: $1,460 \times 0.10 \times \frac{6}{12} = \$73.00$
- Total financiado: $1,460 + 73 = \mathbf{\$1,533.00}$
- Mensualidad: $1,533 / 6 = \mathbf{\$255.50 \text{ / mes}}$

Todos los importes se redondean a 2 decimales (`Math.round(valor * 100.0) / 100.0`).

### 3.5 Tabulador de multas por daños (`RentaService#reportarDanos`)

| Severidad | Multa automática | Multa manual |
| :--- | :---: | :--- |
| **`LEVE`** | `\$800.00` | Si se envía `montoMulta > 0`, reemplaza el valor automático |
| **`MODERADO`** | `\$2,500.00` | Igual |
| **`GRAVE`** | `\$6,000.00` | Igual |

---

## 4. Ciclo de vida de una renta, reloj simulado y daños

### 4.1 Estados de una renta y efecto en el vehículo y cliente

```text
  [Vehículo disponible] + [Cliente sin sanción]
                       │
                       │  POST /api/rentas
                       ▼
                 ┌───────────┐
                 │  ACTIVA   │  vehiculo.disponible = false
                 └─────┬─────┘  diaFin = diaInicio + diasContratados
                       │
         ┌─────────────┴─────────────────────────┐
         │ POST /api/simulacion/avanzar          │ POST /api/rentas/{id}/reportar-danos
         │ (cuando diaActual >= diaFin)          │
         ▼                                       ▼
  ┌─────────────┐                         ┌─────────────┐
  │ FINALIZADA  │                         │  CON_DANOS  │
  └─────────────┘                         └─────────────┘
  vehiculo.disponible = true              • cliente.sancionado = true
                                          • cliente.multaPendiente += multa
                                          • vehiculo.danado = true, notasDano = descripción
                                          • Si enTaller = true  -> vehiculo.disponible = false
                                          • Si enTaller = false -> vehiculo.disponible = true (con aviso)
```

### 4.2 Cómo funciona el Reloj Simulado
- En la tabla `estado_sistema` (fila única `id = 1`) se guarda `dia_actual` (arranca en `1`).
- Al crear una renta en el Día `1` por `3` días, queda registrada con `diaInicio = 1` y `diaFin = 4`.
- Mientras `dia_actual` sea `1`, `2` o `3`, la renta sigue **`ACTIVA`** y el vehículo aparece como **"Rentado actualmente"** (`disponible = false`), por lo que nadie más puede rentarlo.
- Al pulsar **Avanzar** en la barra superior (`POST /api/simulacion/avanzar?dias=N`):
  1. `dia_actual` avanza y se persiste en SQLite.
  2. Se consultan todas las rentas `ACTIVA` con `dia_fin <= dia_actual`.
  3. Mediante un ciclo `for`, cada renta vencida cambia a **`FINALIZADA`** y su vehículo vuelve a `disponible = true`.
- Si reinicias el servidor Java, tanto el `dia_actual` como los estados de rentas y vehículos se conservan intactos.

### 4.3 Recuperación tras un reporte de daños
1. **Para el vehículo:**
   - Si se eligió **"Mandar a taller"**, queda `No disponible` (`En taller por daño`) hasta que el operador pulse **Reparar / Activar** (`PATCH /api/vehiculos/{id}/reparar`), que limpia `danado = false`, borra `notasDano` y lo vuelve a poner `disponible = true`.
   - Si se eligió **"Dejar disponible con aviso"**, el vehículo sí puede volver a rentarse de inmediato, pero muestra un aviso amarillo con la descripción del daño tanto en el catálogo como en el selector de rentas hasta que se pulse **Reparar / Activar**.
2. **Para el cliente:**
   - Mientras `sancionado == true`, cualquier intento de crear una nueva renta devuelve HTTP `400` indicando el monto pendiente.
   - En la pantalla **Clientes**, el botón **Pagar sanción** (`POST /api/usuarios/{id}/pagar-sancion`) descuenta `multaPendiente` de su `saldoCredito` (si no le alcanza, primero se usa **Recargar saldo**), pone `sancionado = false`, `multaPendiente = 0` y lo habilita de nuevo para rentar.

---

## 5. Base de datos SQLite y persistencia JDBC

La base de datos vive en `backend/renta_vehiculos.db` (configurable mediante `renta.db.url` en `application.properties`). Todas las conexiones ejecutan `PRAGMA foreign_keys = ON` y usan `PreparedStatement` con proyección explícita de columnas (sin `SELECT *`).

### 5.1 Esquema relacional (5 tablas)

#### Tabla `vehiculos` (*Single-Table Inheritance*)
Almacena tanto `Automovil` como `Motocicleta` en una sola tabla, diferenciados por la columna discriminadora `tipo` (`CHECK (tipo IN ('AUTOMOVIL', 'MOTOCICLETA'))`). Las columnas específicas del otro tipo se guardan como `NULL`.

| Columna | Tipo SQLite | Restricción | Uso |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Identificador único |
| `tipo` | `TEXT` | `NOT NULL CHECK (...)` | `'AUTOMOVIL'` o `'MOTOCICLETA'` |
| `marca`, `modelo` | `TEXT` | `NOT NULL` | Datos generales |
| `anio` | `INTEGER` | `NOT NULL` | 1980–2027 |
| `tarifa_diaria` | `REAL` | `NOT NULL` | Costo base diario |
| `disponible` | `INTEGER` | `NOT NULL` | `1` = disponible, `0` = ocupado/taller |
| `num_puertas`, `tiene_ac` | `INTEGER` | Nullable | Solo `AUTOMOVIL` |
| `cilindrada`, `incluye_casco` | `INTEGER` | Nullable | Solo `MOTOCICLETA` |
| `danado` | `INTEGER` | `NOT NULL DEFAULT 0` | `1` = tiene daño reportado |
| `notas_dano` | `TEXT` | Nullable | Descripción del daño activo |

> **Migración automática idempotente:** al arrancar, `VehiculoRepository#migrarColumnasDanoSiFaltan` consulta `PRAGMA table_info(vehiculos)` y agrega `danado` / `notas_dano` si se abre una BD antigua que no las tenía.

#### Tabla `usuarios`
| Columna | Tipo SQLite | Restricción |
| :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` |
| `nombre` | `TEXT` | `NOT NULL` |
| `correo` | `TEXT` | `NOT NULL UNIQUE` |
| `licencia` | `TEXT` | `NOT NULL` |
| `saldo_credito`, `limite_credito`, `credito_usado` | `REAL` | `NOT NULL` |
| `sancionado` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `multa_pendiente` | `REAL` | `NOT NULL DEFAULT 0` |
| `motivo_sancion` | `TEXT` | Nullable |

#### Tabla `ofertas`
| Columna | Tipo SQLite | Restricción |
| :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` |
| `codigo` | `TEXT` | `NOT NULL UNIQUE` |
| `descripcion` | `TEXT` | `NOT NULL` |
| `porcentaje_descuento` | `REAL` | `NOT NULL CHECK (1..50)` |
| `dias_minimos` | `INTEGER` | `NOT NULL DEFAULT 1` |
| `activa` | `INTEGER` | `NOT NULL DEFAULT 1` |

#### Tabla `rentas` (con llaves foráneas)
- `id INTEGER PRIMARY KEY AUTOINCREMENT`
- `usuario_id INTEGER NOT NULL` → `FOREIGN KEY (usuario_id) REFERENCES usuarios(id)`
- `vehiculo_id INTEGER NOT NULL` → `FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id)`
- `dia_inicio`, `dias_contratados`, `dia_fin` (`INTEGER NOT NULL`)
- `oferta_codigo TEXT`, `descuento_aplicado REAL`, `costo_total REAL`
- `modalidad_pago TEXT NOT NULL CHECK (modalidad_pago IN ('CONTADO', 'CREDITO'))`
- `plazos_meses INTEGER`, `interes_aplicado REAL`, `total_con_interes REAL`, `cuota_mensual REAL`
- `estado TEXT NOT NULL CHECK (estado IN ('ACTIVA', 'FINALIZADA', 'CON_DANOS'))`
- `reporte_danos TEXT`, `severidad_dano TEXT`, `monto_sancion REAL`

> **Protección de integridad referencial:** si intentas eliminar un vehículo o cliente que ya tiene rentas en el historial, SQLite dispara la restricción `FOREIGN KEY` y el repositorio la convierte en un error `400` controlado en lugar de un fallo `500`.

#### Tabla `estado_sistema`
- `id INTEGER PRIMARY KEY CHECK (id = 1)` (garantiza una única fila)
- `dia_actual INTEGER NOT NULL DEFAULT 1`

---

## 6. Catálogo completo de la API REST

Base URL: `http://localhost:8080`. Todas las respuestas son `application/json;charset=UTF-8` con CORS abierto (`@CrossOrigin(origins = "*")`).

### 6.1 Vehículos (`/api/vehiculos`)

| Método | Ruta | Descripción | Códigos |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/vehiculos` | Lista toda la flota ordenada por ID descendente | `200` |
| `GET` | `/api/vehiculos/disponibles` | Lista solo vehículos con `disponible = true` (filtrado con `for`) | `200` |
| `GET` | `/api/vehiculos/{id}` | Consulta un vehículo por ID | `200`, `404` |
| `POST` | `/api/vehiculos` | Crea un `AUTOMOVIL` o `MOTOCICLETA` según campo `"tipo"` | `201`, `400` |
| `PUT` | `/api/vehiculos/{id}` | Actualiza un vehículo existente | `200`, `400`, `404` |
| `DELETE` | `/api/vehiculos/{id}` | Elimina un vehículo (bloqueado si tiene historial de rentas) | `200`, `400`, `404` |
| `PATCH` | `/api/vehiculos/{id}/reparar` | Limpia `danado`/`notasDano` y marca `disponible = true` | `200`, `404` |
| `GET` | `/api/vehiculos/{id}/cotizar?dias=N&descuento=D` | Cotiza usando `calcularCostoRenta(dias)` o la sobrecarga con `descuento` | `200`, `400`, `404` |

**Ejemplo `POST /api/vehiculos` (Automóvil):**
```json
{
  "tipo": "AUTOMOVIL",
  "marca": "Toyota",
  "modelo": "Corolla",
  "anio": 2024,
  "tarifaDiaria": 600,
  "disponible": true,
  "numPuertas": 4,
  "tieneAireAcondicionado": true
}
```

**Ejemplo `POST /api/vehiculos` (Motocicleta):**
```json
{
  "tipo": "MOTOCICLETA",
  "marca": "Yamaha",
  "modelo": "MT-07",
  "anio": 2023,
  "tarifaDiaria": 400,
  "disponible": true,
  "cilindrada": 689,
  "incluyeCasco": true
}
```

### 6.2 Clientes / Usuarios (`/api/usuarios`)

| Método | Ruta | Descripción | Códigos |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/usuarios` | Lista todos los clientes (incluye `creditoDisponible` calculado) | `200` |
| `GET` | `/api/usuarios/{id}` | Consulta un cliente por ID | `200`, `404` |
| `POST` | `/api/usuarios` | Registra un cliente nuevo (correo único) | `201`, `400` |
| `PUT` | `/api/usuarios/{id}` | Edita datos de un cliente | `200`, `400`, `404` |
| `DELETE` | `/api/usuarios/{id}` | Elimina un cliente (bloqueado si tiene rentas) | `200`, `400`, `404` |
| `POST` | `/api/usuarios/{id}/recargar` | Abona saldo: `{"monto": 2000}` | `200`, `400` |
| `POST` | `/api/usuarios/{id}/pagar-sancion` | Paga la multa pendiente desde su saldo y levanta el bloqueo | `200`, `400` |

### 6.3 Ofertas / Cupones (`/api/ofertas`)

| Método | Ruta | Descripción | Códigos |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/ofertas` | Lista todos los cupones | `200` |
| `POST` | `/api/ofertas` | Crea un cupón (`codigo`, `descripcion`, `porcentajeDescuento`, `diasMinimos`, `activa`) | `201`, `400` |
| `PUT` | `/api/ofertas/{id}` | Modifica o pausa/activa un cupón | `200`, `400`, `404` |
| `DELETE` | `/api/ofertas/{id}` | Elimina un cupón | `200`, `404` |

### 6.4 Rentas, Historial y Daños (`/api/rentas`)

| Método | Ruta | Descripción | Códigos |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/rentas` *(opcional `?usuarioId=X`)* | Historial completo o filtrado por cliente | `200` |
| `GET` | `/api/rentas/simular?vehiculoId=&dias=&ofertaCodigo=&modalidadPago=&plazosMeses=` | Calcula en vivo subtotal, cupón, interés y mensualidad sin guardar nada | `200`, `400` |
| `POST` | `/api/rentas` | Contrata la renta, cobra al cliente y reserva el vehículo | `201`, `400` |
| `POST` | `/api/rentas/{id}/reportar-danos` | Reporta daño, sanciona al cliente y define si el vehículo pasa a taller o queda disponible con aviso | `200`, `400` |

**Ejemplo `POST /api/rentas`:**
```json
{
  "usuarioId": 1,
  "vehiculoId": 2,
  "dias": 3,
  "ofertaCodigo": "BIENVENIDO10",
  "modalidadPago": "CREDITO",
  "plazosMeses": 6
}
```

**Ejemplo `POST /api/rentas/1/reportar-danos`:**
```json
{
  "descripcion": "Raspón leve en espejo derecho",
  "severidad": "LEVE",
  "montoMulta": null,
  "enTaller": false
}
```

### 6.5 Reloj Simulado (`/api/simulacion`)

| Método | Ruta | Descripción | Códigos |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/simulacion` | Devuelve `{"diaActual": 1}` | `200` |
| `POST` | `/api/simulacion/avanzar?dias=N` | Avanza `N` días (1–365), finaliza rentas vencidas y devuelve cuántas se liberaron | `200`, `400` |

---

## 7. Manejo global de errores y validaciones

`GlobalExceptionHandler` (`@RestControllerAdvice`) garantiza que **ninguna excepción escape sin control** y que el frontend siempre reciba un objeto JSON con la misma estructura:

```json
{
  "error": "El año debe estar entre 1980 y 2027."
}
```

Casos cubiertos automáticamente:
1. **Validaciones en setters durante deserialización JSON:** cuando Jackson llama a `setAnio(1900)` y éste lanza `IllegalArgumentException`, Spring lo envuelve en `HttpMessageNotReadableException`. `GlobalExceptionHandler#mensajeJsonInvalido` recorre la cadena de causas con un ciclo `while` y extrae el mensaje real de validación en lugar de devolver un error genérico.
2. **Discriminador `"tipo"` faltante o inválido:** detecta `InvalidTypeIdException` y responde `"El campo 'tipo' es obligatorio y debe ser AUTOMOVIL o MOTOCICLETA."` (`400`).
3. **Parámetros faltantes o de tipo incorrecto** (ej. `?dias=abc`): responde `400` con el nombre del parámetro inválido.
4. **Reglas de negocio en `RentaService`** (cliente sancionado, saldo insuficiente, cupón inactivo, vehículo ocupado): responden `400` con la explicación exacta.
5. **Errores internos inesperados:** se registran en consola con SLF4J y devuelven `500 {"error": "Error interno del servidor."}` sin exponer trazas de pila al cliente.

---

## 8. Guía de pantallas y arquitectura del Frontend Angular

El frontend está construido con **Angular 22 Standalone**, `ReactiveFormsModule`, `provideHttpClient(withFetch())` y **Signals** para manejo reactivo del estado.

### 8.1 Barra superior global (`app.html` / `app.ts`)
Siempre visible en todas las pantallas:
- **Navegación:** `Vehículos` (`/vehiculos`) · `Rentar / Historial` (`/rentas`) · `Clientes` (`/usuarios`) · `Cupones` (`/ofertas`).
- **Calendario simulado:** muestra **`Día X`** + campo numérico de días + botón **`Avanzar`**.
- **Sincronización reactiva (`OperacionesService#versionReloj`):** cada vez que avanzas el calendario, `OperacionesService` incrementa la señal `versionReloj`. Las pantallas de `Vehículos` y `Rentar / Historial` escuchan esa señal con `effect()` y recargan automáticamente sus datos sin necesidad de refrescar el navegador.
- **Notificaciones (Toasts):** avisos flotantes verdes (éxito) o rojos (error) controlados por `NotificacionService`.

### 8.2 Pantalla `Vehículos` (`/vehiculos` y `/vehiculos/nuevo`)
- Muestra cada unidad en tarjeta con tipo (`Automóvil` / `Motocicleta`), tarifa diaria, atributos propios y estado claro:
  - **Disponible** (verde)
  - **Disponible (con daño)** (verde + recuadro amarillo con la nota del daño + botón **Reparar / Activar**)
  - **Rentado actualmente** (rojo)
  - **En taller por daño** (rojo + recuadro amarillo + botón **Reparar / Activar**)
- Acciones por tarjeta: **Rentar** (abre `/rentas` con el vehículo preseleccionado), **Cotizar** (modal rápido que llama a `/api/vehiculos/{id}/cotizar`), **Editar**, **Eliminar** (con modal de confirmación) y **Reparar / Activar** (cuando tiene daño).
- Filtro **Solo disponibles** que consume `GET /api/vehiculos/disponibles`.
- Formulario dinámico (`/vehiculos/nuevo` y `/vehiculos/:id/editar`): al cambiar entre `Automóvil` y `Motocicleta`, muestra u oculta dinámicamente los campos específicos (`numPuertas`/`tieneAireAcondicionado` vs `cilindrada`/`incluyeCasco`).

### 8.3 Pantalla `Rentar / Historial` (`/rentas`)
- **Sección 1 (Registrar nueva renta):**
  - El resumen de pago (costo con cupón, interés y mensualidad si es a crédito) se **recalcula automáticamente** desde el backend en cuanto cambias cualquier campo.
  - Si seleccionas un cliente sancionado, aparece inmediatamente un aviso rojo con la multa y enlace a **Clientes**, deshabilitando el botón **Confirmar renta**.
- **Sección 2 (Historial de rentas):**
  - Filtro por cliente.
  - Las rentas `ACTIVA` muestran exactamente cuántos días faltan para liberarse con el botón **Avanzar**.
  - Botón **Reportar daño al vehículo**: abre modal con descripción, gravedad (`Leve`, `Moderado`, `Grave`), multa personalizada opcional y el selector de destino (**Mandar a taller** vs **Dejar disponible con aviso**).

### 8.4 Pantalla `Clientes` (`/usuarios`)
- Tarjetas con licencia, correo, **Saldo (pago contado)**, **Crédito disp. (a meses)** y estado (`Habilitado` o `Sancionado`).
- Acciones: **Nuevo cliente**, **Recargar saldo**, **Pagar sanción** (cuando está sancionado), **Historial** (filtra `/rentas` por ese cliente), **Editar** y **Eliminar**.

### 8.5 Pantalla `Cupones` (`/ofertas`)
- Lista de cupones promocionales con código, porcentaje de descuento, días mínimos y estado (`Activa` / `Pausada`).
- Permite crear cupones nuevos, pausarlos/activarlos al instante y eliminarlos.

---

## 9. Datos iniciales de demostración

La base de datos `backend/renta_vehiculos.db` incluida en el repositorio arranca limpia en **Día 1** con:

| Tabla | Registros iniciales |
| :--- | :--- |
| **`estado_sistema`** | `Día 1` |
| **`vehiculos`** (3 disponibles) | 1. **Toyota Corolla** (2024, Automóvil, `\$600/día`, 4 puertas, con A/C)<br>2. **Yamaha MT-07** (2023, Motocicleta, `\$400/día`, 689 cc, incluye casco)<br>3. **Mazda 3** (2025, Automóvil, `\$750/día`, 4 puertas, con A/C) |
| **`usuarios`** (2 habilitados) | 1. **Ana López** (`MX-1024`, Saldo `\$5,000`, Crédito `\$15,000`)<br>2. **Carlos Ruiz** (`MX-2048`, Saldo `\$4,000`, Crédito `\$12,000`) |
| **`ofertas`** (2 activas) | 1. **`BIENVENIDO10`** (-10% desde 1 día)<br>2. **`SEMANA20`** (-20% desde 5 días) |
| **`rentas`** | Vacía (`0` registros), lista para la demostración en vivo |

---

## 10. Guion paso a paso para la demostración en vivo

Secuencia recomendada de **5 minutos** para mostrar todos los puntos de la rúbrica sin improvisar:

1. **Polimorfismo en el cotizador (`/vehiculos`):**
   - Pulsa **Cotizar** en *Toyota Corolla* con `7` días (muestra cargo de A/C + 10% semanal = `\$4,725.00`).
   - Pulsa **Cotizar** en *Yamaha MT-07* con `3` días y `10%` descuento (muestra seguro ≥500cc + casco + sobrecarga de descuento = `\$1,314.00`).
2. **CRUD y persistencia real (`/vehiculos`):**
   - Crea un vehículo nuevo (por ejemplo un Nissan Versa), detén el backend (`Ctrl + C`), vuélvelo a arrancar (`.\mvnw.cmd spring-boot:run`) y recarga el navegador para demostrar que el registro persiste en SQLite.
   - Edítalo y luego elimínalo con el modal de confirmación.
3. **Renta al contado + cupón + calendario simulado (`/rentas`):**
   - Contrata el *Toyota Corolla* para *Ana López* por `2` días con cupón `BIENVENIDO10` al contado (`\$1,350.00`).
   - Muestra en `/vehiculos` que el Corolla pasó a **Rentado actualmente**.
   - En la barra superior, escribe `2` y pulsa **Avanzar**: pasa al **Día 3**, finaliza la renta y el Corolla vuelve a estar **Disponible** automáticamente.
4. **Crédito a plazos + daño + sanción (`/rentas` → `/vehiculos` → `/usuarios`):**
   - Contrata la *Yamaha MT-07* para *Carlos Ruiz* por `3` días **A crédito** a `6 meses` (muestra interés y mensualidad de `\$255.50`).
   - En el historial de esa renta, pulsa **Reportar daño al vehículo** (`Leve \$800`, eligiendo *Dejar disponible con aviso* o *Mandar a taller*).
   - En `/vehiculos`, muestra el aviso de daño y el botón **Reparar / Activar**.
   - En `/usuarios`, muestra a *Carlos Ruiz* bloqueado (`Sancionado · \$800`), demuestra que no puede rentar y liquida su multa con **Pagar sanción** para rehabilitarlo.
5. **Pruebas y Javadoc (cierre técnico):**
   - Muestra `backend/javadoc/apidocs/index.html` en el navegador y/o ejecuta `.\mvnw.cmd test` (21/21 pruebas en verde).

---

⬅️ **Volver a instalación:** [Manual 1 · Instalación, Configuración y Ejecución](MANUAL_INSTALACION.md).
