# Sistema de Renta de Vehículos

Proyecto Final de **Programación Orientada a Objetos en Java**. Expone una API REST en Spring Boot con persistencia relacional en SQLite (JDBC puro) y un frontend reactivo en Angular.

## Características principales

- **Flota polimórfica (`Vehiculo` -> `Automovil`, `Motocicleta`):** CRUD completo, cálculo polimórfico de tarifas por sobreescritura (`@Override`) y sobrecarga con descuentos, además de control de daños (`En taller` o `Disponible con aviso de daño`) y reparación manual.
- **Gestión de Usuarios y Crédito (`/usuarios`):** Registro de clientes con saldo para pago de contado, línea de crédito financiada (3, 6 o 12 meses al 10% anual), recarga de saldo y bloqueo automático por sanciones pendientes.
- **Ofertas Promocionales (`/ofertas`):** Catálogo de cupones de descuento (1%–50%) con validación de vigencia y mínimo de días contratados (`BIENVENIDO10` y `SEMANA20` precargadas).
- **Rentas, Historial y Daños (`/rentas`):** Simulación en tiempo real antes de contratar, historial filtrable por cliente y módulo para reportar daños por severidad (`LEVE`, `MODERADO`, `GRAVE`) aplicando multa al usuario responsable.
- **Simulador de Días (Reloj del Sistema):** Control global para avanzar `N` días simulados; finaliza automáticamente las rentas vencidas y libera los vehículos reservados.

## Estructura del proyecto

```text
renta-vehiculos/
├── backend/                  # API REST en Java 17 + Spring Boot + SQLite JDBC
│   ├── pom.xml
│   ├── renta_vehiculos.db    # Base de datos SQLite con datos persistidos
│   └── src/main/java/com/renta/
│       ├── RentaApplication.java
│       ├── interfaces/IRepositorio.java
│       ├── model/{Vehiculo, Automovil, Motocicleta, Usuario, Oferta, Renta}.java
│       ├── repository/{Vehiculo, Usuario, Oferta, Renta, Simulacion}Repository.java
│       ├── service/RentaService.java
│       └── controller/{Vehiculo, Usuario, Oferta, Renta, Simulacion, GlobalExceptionHandler}.java
└── frontend/                 # Aplicación web en Angular Standalone (HttpClient)
```

## Ejecución local

### 1. Backend (Puerto 8080)
Requisitos: **JDK 17** (incluye Maven Wrapper).
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 2. Frontend (Puerto 4200)
```powershell
cd frontend
npm install
npm start
```

### 3. Pruebas automatizadas y Javadoc
```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd javadoc:javadoc   # Genera backend/javadoc/apidocs/index.html
```

## Documentación completa

- [Manual 1 · Instalación, Configuración y Ejecución](docs/MANUAL_INSTALACION.md) *(requisitos, JDK 17, guías para VS Code, IntelliJ IDEA y NetBeans, solución de errores)*
- [Manual 2 · Funcionamiento y Lógica del Sistema](docs/MANUAL_FUNCIONAMIENTO.md) *(arquitectura, pilares POO, fórmulas, base de datos SQLite, catálogo API REST y guion de demo)*
- [Javadoc HTML del Backend](backend/javadoc/apidocs/index.html)
