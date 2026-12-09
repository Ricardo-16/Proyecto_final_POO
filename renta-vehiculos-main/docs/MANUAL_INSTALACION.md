# Manual 1 · Instalación, Configuración y Ejecución

> **Sistema de Renta de Vehículos** — Proyecto Final de Programación Orientada a Objetos en Java
> Backend: Java 17 + Spring Boot 3.5.3 + SQLite (JDBC) · Frontend: Angular 22
> Repositorio: <https://github.com/Gerardo7775/renta-vehiculos>

Este manual lleva de **cero a sistema funcionando**: qué instalar, cómo comprobar que ya lo tienes, cómo descargar el repositorio, cómo abrirlo en **VS Code**, **IntelliJ IDEA (JetBrains)** o **Apache NetBeans**, y cómo resolver los errores más comunes (sobre todo los de la versión de Java).

---

## Índice

1. [Resumen rápido (para quien ya tiene todo instalado)](#1-resumen-rápido-para-quien-ya-tiene-todo-instalado)
2. [Requisitos del sistema](#2-requisitos-del-sistema)
3. [Verificar lo que ya tienes instalado](#3-verificar-lo-que-ya-tienes-instalado)
4. [Instalar lo que falte](#4-instalar-lo-que-falte)
5. [Configurar JAVA_HOME (paso crítico)](#5-configurar-java_home-paso-crítico)
6. [Descargar el repositorio](#6-descargar-el-repositorio)
7. [Estructura del proyecto descargado](#7-estructura-del-proyecto-descargado)
8. [Ejecutar desde la terminal (sin IDE)](#8-ejecutar-desde-la-terminal-sin-ide)
9. [Abrir y ejecutar en Visual Studio Code](#9-abrir-y-ejecutar-en-visual-studio-code)
10. [Abrir y ejecutar en IntelliJ IDEA (JetBrains)](#10-abrir-y-ejecutar-en-intellij-idea-jetbrains)
11. [Abrir y ejecutar en Apache NetBeans](#11-abrir-y-ejecutar-en-apache-netbeans)
12. [Comprobar que todo funciona](#12-comprobar-que-todo-funciona)
13. [Pruebas automatizadas y Javadoc](#13-pruebas-automatizadas-y-javadoc)
14. [Solución de problemas](#14-solución-de-problemas)
15. [Apéndice: comandos de referencia](#15-apéndice-comandos-de-referencia)

---

## 1. Resumen rápido (para quien ya tiene todo instalado)

Si ya tienes **JDK 17+**, **Node.js** y **Git**, esto es todo lo que necesitas:

```powershell
git clone https://github.com/Gerardo7775/renta-vehiculos.git
cd renta-vehiculos

# Terminal 1 — Backend (puerto 8080)
cd backend
.\mvnw.cmd spring-boot:run          # Windows
# ./mvnw spring-boot:run            # macOS / Linux

# Terminal 2 — Frontend (puerto 4200)
cd frontend
npm install
npm start
```

Abre <http://localhost:4200> en el navegador. Si algo falla, sigue el manual completo.

> [!IMPORTANT]
> Se necesitan **dos terminales abiertas al mismo tiempo**: una para el backend y otra para el frontend. Si cierras la del backend, la página mostrará *"No se pudo conectar con el servidor"*.

---

## 2. Requisitos del sistema

### 2.1 Software obligatorio

| Herramienta | Versión requerida | Versión probada | ¿Para qué se usa? |
| :--- | :--- | :--- | :--- |
| **JDK (Java Development Kit)** | **17 o superior** (recomendado **17 LTS** o **21 LTS**) | Temurin 17.0.21 | Compilar y ejecutar el backend Spring Boot |
| **Node.js** | **22.12 o superior** (versión LTS) | v26.14.0 | Ejecutar Angular CLI y el servidor de desarrollo |
| **npm** | Incluido con Node.js | 11.x | Descargar dependencias del frontend |
| **Git** | Cualquier versión reciente | 2.4x | Descargar (clonar) el repositorio |

### 2.2 Software que **NO** necesitas instalar

| Herramienta | ¿Por qué no hace falta? |
| :--- | :--- |
| **Maven** | El proyecto incluye **Maven Wrapper** (`mvnw` / `mvnw.cmd`), que descarga Maven 3.10.2 automáticamente la primera vez. |
| **Angular CLI global** (`npm i -g @angular/cli`) | Se instala localmente con `npm install` y se usa con `npm start` o `npx ng`. |
| **Servidor de base de datos** | SQLite es una base de datos embebida: es un archivo (`backend/renta_vehiculos.db`) y el driver JDBC viene como dependencia Maven. |
| **Tomcat** | Spring Boot trae Tomcat embebido. |

### 2.3 Hardware y red

- **RAM:** 4 GB mínimo (8 GB recomendado si usas IntelliJ o NetBeans).
- **Disco:** ~1.5 GB libres (dependencias de Maven en `~/.m2` + `node_modules`).
- **Internet:** necesario **solo la primera vez** para descargar Maven, las librerías Java y los paquetes npm.
- **Puertos libres:** `8080` (backend) y `4200` (frontend).

### 2.4 Sobre la versión de Java (léelo antes de seguir)

- El proyecto compila con `<java.version>17</java.version>` en `backend/pom.xml`. Eso significa que **necesitas un JDK 17 o más nuevo**.
- **JDK 11, 8 o anteriores NO funcionan.** Verás el error `invalid target release: 17` o `release version 17 not supported`.
- **Necesitas un JDK, no un JRE.** Un JRE solo ejecuta programas; no tiene el compilador `javac`.
- Spring Boot 3.5.3 está probado oficialmente con Java **17 a 24**. Las versiones 21 LTS y 17 LTS son las más seguras.
- **No hace falta cambiar el `pom.xml`** aunque tengas JDK 21: un JDK más nuevo compila código para Java 17 sin problema.

> [!WARNING]
> Algunas extensiones de VS Code (como *"Java Upgrade"* o *"App Modernization"*) ofrecen "actualizar" el proyecto y modifican `<java.version>` o la versión de Spring Boot en `pom.xml`. **No aceptes esos cambios**: el proyecto está configurado y probado con Java 17 y Spring Boot 3.5.3.

---

## 3. Verificar lo que ya tienes instalado

Abre una terminal **nueva** y ejecuta cada comando. Compara con la columna *"Resultado esperado"*.

- **Windows:** PowerShell (menú Inicio → escribe *PowerShell*).
- **macOS:** Terminal (`Cmd + Espacio` → *Terminal*).
- **Linux:** tu terminal habitual.

### 3.1 Java

```powershell
java -version
javac -version
```

**Resultado esperado** (el número puede variar, pero debe ser **17 o mayor**):

```text
openjdk version "17.0.21" 2026-11-17
OpenJDK Runtime Environment Temurin-17.0.21+...
javac 17.0.21
```

| Lo que ves | Qué significa | Qué hacer |
| :--- | :--- | :--- |
| `"17.x"`, `"21.x"` o mayor, y `javac` responde | Correcto | Ve a [3.2](#32-java_home) |
| `"1.8.x"` u `"11.x"` | Java demasiado viejo | Instala JDK 17 ([sección 4](#4-instalar-lo-que-falte)) |
| `java` funciona pero `javac` **no se reconoce** | Tienes un JRE, no un JDK | Instala JDK 17 |
| `java : El término 'java' no se reconoce...` / `command not found` | No hay Java o no está en el PATH | Instala JDK 17 o revisa el PATH ([sección 5](#5-configurar-java_home-paso-crítico)) |

### 3.2 JAVA_HOME

```powershell
# Windows (PowerShell)
echo $env:JAVA_HOME

# macOS / Linux
echo $JAVA_HOME
```

**Resultado esperado:** la carpeta **raíz** del JDK, **sin** `\bin` al final. Por ejemplo:

```text
C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot
```

Si sale vacío, o apunta a un JDK distinto al de `java -version`, configúralo en la [sección 5](#5-configurar-java_home-paso-crítico).

### 3.3 Detectar varios JDK instalados (causa común de errores)

```powershell
# Windows: lista TODOS los java.exe del PATH en orden de prioridad
where.exe java

# macOS: lista los JDK instalados
/usr/libexec/java_home -V

# Linux (Debian/Ubuntu)
update-alternatives --list java
```

Si aparecen varios, el **primero** de la lista es el que se usa. Asegúrate de que sea uno 17+.

### 3.4 Node.js y npm

```powershell
node -v
npm -v
```

**Resultado esperado:** `v22.12.0` o mayor (por ejemplo `v24.x` o `v26.x`) y `npm` 10 u 11.

### 3.5 Git

```powershell
git --version
```

**Resultado esperado:** `git version 2.x.x`.

### 3.6 Script de verificación completo (Windows)

Copia y pega en PowerShell para ver todo de una vez:

```powershell
Write-Host "=== JAVA ===";      java -version 2>&1 | Select-Object -First 1
Write-Host "=== JAVAC ===";     javac -version 2>&1
Write-Host "=== JAVA_HOME ==="; $env:JAVA_HOME
Write-Host "=== NODE ===";      node -v
Write-Host "=== NPM ===";       npm -v
Write-Host "=== GIT ===";       git --version
Write-Host "=== PUERTO 8080 ==="; if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) { "OCUPADO" } else { "Libre" }
Write-Host "=== PUERTO 4200 ==="; if (Get-NetTCPConnection -LocalPort 4200 -State Listen -ErrorAction SilentlyContinue) { "OCUPADO" } else { "Libre" }
```

---

## 4. Instalar lo que falte

> [!TIP]
> Después de instalar cualquier herramienta, **cierra por completo la terminal y el IDE** y vuelve a abrirlos. Las variables de entorno nuevas (PATH, JAVA_HOME) solo las ven los programas abiertos **después** de la instalación.

### 4.1 Windows (con `winget`, incluido en Windows 10/11)

Ejecuta en PowerShell (si te pide permisos de administrador, acepta):

```powershell
# JDK 17 (Eclipse Temurin) — configura JAVA_HOME y PATH automáticamente
winget install --id EclipseAdoptium.Temurin.17.JDK -e

# Node.js LTS
winget install --id OpenJS.NodeJS.LTS -e

# Git
winget install --id Git.Git -e
```

**Alternativa sin winget (instaladores gráficos):**

| Herramienta | Descarga | Detalle importante durante la instalación |
| :--- | :--- | :--- |
| JDK 17 | <https://adoptium.net/temurin/releases/?version=17> (elige *Windows x64 · JDK · .msi*) | En la pantalla de componentes activa **"Set JAVA_HOME variable"** y **"Add to PATH"** (vienen desactivadas en algunas versiones). |
| Node.js | <https://nodejs.org> (botón *LTS*) | Deja marcado *"Add to PATH"*. |
| Git | <https://git-scm.com/download/win> | Las opciones por defecto están bien. |

### 4.2 macOS (con Homebrew)

Si no tienes Homebrew: <https://brew.sh>.

```bash
brew install --cask temurin@17
brew install node
brew install git

# Configura JAVA_HOME de forma permanente (zsh es el shell por defecto en macOS)
echo 'export JAVA_HOME=$(/usr/libexec/java_home -v 17)' >> ~/.zshrc
source ~/.zshrc
```

### 4.3 Linux (Ubuntu / Debian)

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk git curl

# Node.js LTS desde NodeSource (la versión del repositorio de apt suele ser vieja)
curl -fsSL https://deb.nodesource.com/setup_lts.x | sudo -E bash -
sudo apt install -y nodejs

# Elegir JDK 17 si tienes varios
sudo update-alternatives --config java
sudo update-alternatives --config javac

# JAVA_HOME permanente
echo 'export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64' >> ~/.bashrc
source ~/.bashrc
```

**Fedora / RHEL:**

```bash
sudo dnf install -y java-17-openjdk-devel nodejs git
```

### 4.4 Alternativa multiplataforma: SDKMAN! (macOS / Linux / WSL)

Muy útil si necesitas cambiar entre varias versiones de Java:

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk list java                 # ver versiones disponibles
sdk install java 17.0.13-tem  # usa una versión 17 de la lista
sdk default java 17.0.13-tem
```

---

## 5. Configurar JAVA_HOME (paso crítico)

El Maven Wrapper (`mvnw`) usa **primero** la variable `JAVA_HOME` y, si no existe, el `java` que esté en el PATH. Si `JAVA_HOME` apunta a una carpeta incorrecta, el backend **no arranca**.

### 5.1 Windows — interfaz gráfica

1. Presiona `Win + R`, escribe `sysdm.cpl` y presiona Enter.
2. Pestaña **Opciones avanzadas** → botón **Variables de entorno…**
3. En **Variables del sistema**, pulsa **Nueva…** (o **Editar…** si ya existe `JAVA_HOME`):
   - **Nombre:** `JAVA_HOME`
   - **Valor:** la carpeta del JDK, por ejemplo `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot`
4. Selecciona la variable **Path** → **Editar…** → **Nuevo** → escribe `%JAVA_HOME%\bin` → con **Subir** déjala **por encima** de cualquier otra entrada de Java.
5. **Aceptar** en todas las ventanas.
6. **Cierra por completo** todas las terminales y el IDE (incluido VS Code). Vuelve a abrir y verifica con `java -version`.

> [!CAUTION]
> `JAVA_HOME` debe apuntar a la carpeta **raíz** del JDK (`...\jdk-17...`), **nunca** a la subcarpeta `\bin`. Si apunta a `\bin`, `mvnw.cmd` falla con *"JAVA_HOME environment variable is not defined correctly"*.

### 5.2 Windows — por comando (PowerShell como administrador)

```powershell
# Detecta automáticamente la carpeta de Temurin 17
$jdk = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory | Where-Object Name -like "jdk-17*" | Select-Object -First 1).FullName
$jdk

# Guarda JAVA_HOME a nivel sistema
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "Machine")
```

### 5.3 Windows — la variable "existe" pero la terminal no la ve

Pasa cuando instalaste Java **con el IDE o la terminal ya abiertos**: esos programas siguen usando las variables de antes. Tienes dos opciones:

1. **Recomendado:** cierra **por completo** el IDE y las terminales (no basta con abrir otra pestaña) y vuelve a abrirlos.
2. **Temporal:** recarga las variables solo en la terminal actual:

```powershell
$env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME','Machine')
$env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')
java -version
```

### 5.4 Usar un JDK concreto solo para esta sesión (sin tocar el sistema)

Útil si tienes Java 11 como predeterminado y no quieres cambiarlo:

```powershell
# Windows PowerShell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd backend
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
export JAVA_HOME=$(/usr/libexec/java_home -v 17)   # macOS
# export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64   # Linux
cd backend && ./mvnw spring-boot:run
```

---

## 6. Descargar el repositorio

### 6.1 Con Git (recomendado)

```powershell
# Elige una carpeta SIN espacios ni acentos, por ejemplo C:\dev
mkdir C:\dev -ErrorAction SilentlyContinue
cd C:\dev
git clone https://github.com/Gerardo7775/renta-vehiculos.git
cd renta-vehiculos
```

> [!TIP]
> Evita rutas con espacios, acentos o sincronizadas con OneDrive (por ejemplo `C:\Users\José\OneDrive\Escritorio\Proyecto Final`). Pueden provocar errores raros en Maven, en Node o en el bloqueo del archivo SQLite.

### 6.2 Sin Git (descarga ZIP)

1. Entra a <https://github.com/Gerardo7775/renta-vehiculos>.
2. Botón verde **Code** → **Download ZIP**.
3. Descomprime en una ruta corta (por ejemplo `C:\dev\renta-vehiculos`).
4. **macOS / Linux:** da permiso de ejecución al wrapper (el ZIP no conserva permisos):

   ```bash
   chmod +x backend/mvnw
   ```

### 6.3 Desde el IDE

- **VS Code:** `Ctrl+Shift+P` → *Git: Clone* → pega la URL.
- **IntelliJ IDEA:** pantalla de bienvenida → **Get from VCS** → pega la URL.
- **NetBeans:** menú **Team → Git → Clone…** → pega la URL.

Las tres opciones hacen lo mismo que `git clone`. Después sigue las instrucciones de tu IDE ([VS Code](#9-abrir-y-ejecutar-en-visual-studio-code), [IntelliJ](#10-abrir-y-ejecutar-en-intellij-idea-jetbrains) o [NetBeans](#11-abrir-y-ejecutar-en-apache-netbeans)).

---

## 7. Estructura del proyecto descargado

```text
renta-vehiculos/
├── README.md
├── docs/
│   ├── MANUAL_INSTALACION.md        ← este documento
│   └── MANUAL_FUNCIONAMIENTO.md     ← funcionamiento y lógica del sistema
├── backend/                         ← Proyecto Maven (Java 17 + Spring Boot)
│   ├── pom.xml                      ← dependencias y configuración de compilación
│   ├── mvnw / mvnw.cmd              ← Maven Wrapper (no requiere Maven instalado)
│   ├── .mvn/wrapper/                ← configuración del wrapper (Maven 3.10.2)
│   ├── renta_vehiculos.db           ← base de datos SQLite con datos de ejemplo
│   ├── javadoc/apidocs/index.html   ← documentación Javadoc generada
│   └── src/
│       ├── main/java/com/renta/
│       │   ├── RentaApplication.java    ← clase main (punto de entrada)
│       │   ├── interfaces/              ← IRepositorio<T>
│       │   ├── model/                   ← Vehiculo, Automovil, Motocicleta, Usuario, Oferta, Renta
│       │   ├── repository/              ← acceso a SQLite con JDBC
│       │   ├── service/                 ← RentaService (reglas de negocio)
│       │   └── controller/              ← endpoints REST + manejo global de errores
│       ├── main/resources/application.properties
│       └── test/java/com/renta/         ← 21 pruebas automatizadas
└── frontend/                        ← Proyecto Angular 22
    ├── package.json                 ← dependencias y scripts npm
    ├── angular.json
    └── src/app/
        ├── models/                  ← interfaces TypeScript
        ├── services/                ← clientes HttpClient de la API
        └── pages/                   ← vistas: vehículos, rentas, clientes, cupones
```

**Carpetas que NO vienen en el repositorio y se crean solas:**

| Carpeta | Se crea al… | ¿Se sube a Git? |
| :--- | :--- | :--- |
| `backend/target/` | Compilar o ejecutar el backend | No (en `.gitignore`) |
| `frontend/node_modules/` | Ejecutar `npm install` | No (en `.gitignore`) |
| `frontend/.angular/` | Ejecutar `npm start` (caché) | No (en `.gitignore`) |
| `~/.m2/repository/` | Primera compilación Maven (fuera del proyecto) | No aplica |

---

## 8. Ejecutar desde la terminal (sin IDE)

Esta es la forma de referencia. Si funciona aquí, cualquier problema posterior es de configuración del IDE.

### 8.1 Backend (Terminal 1)

```powershell
cd renta-vehiculos\backend

# Windows (PowerShell)
.\mvnw.cmd spring-boot:run

# Windows (CMD clásico)
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

**La primera vez** tarda de 1 a 3 minutos porque descarga Maven y las dependencias. Sabrás que arrancó cuando veas al final:

```text
Tomcat started on port 8080 (http) with context path '/'
Started RentaApplication in 1.5 seconds
```

Deja esta terminal **abierta**. Para detener el servidor: `Ctrl + C`.

> [!IMPORTANT]
> **Ejecuta siempre el backend desde la carpeta `backend/`.** La ruta de la base de datos es relativa (`jdbc:sqlite:renta_vehiculos.db`). Si lo arrancas desde otra carpeta, SQLite **crea una base de datos nueva y vacía** en esa carpeta y parecerá que "se perdieron los datos".

### 8.2 Frontend (Terminal 2)

```powershell
cd renta-vehiculos\frontend
npm install        # solo la primera vez (o si cambia package.json): 1–3 minutos
npm start          # equivale a "ng serve"
```

Cuando veas:

```text
➜  Local:   http://localhost:4200/
```

abre <http://localhost:4200> en tu navegador.

### 8.3 Compilar sin ejecutar (verificación rápida)

```powershell
# Backend: compila código y pruebas sin arrancar el servidor
cd backend
.\mvnw.cmd -q test-compile

# Frontend: build de producción en frontend/dist/
cd ..\frontend
npm run build
```

---

## 9. Abrir y ejecutar en Visual Studio Code

### 9.1 Extensiones necesarias

Abre VS Code → icono de extensiones (`Ctrl+Shift+X`) → instala:

| Extensión | ID | ¿Para qué? |
| :--- | :--- | :--- |
| **Extension Pack for Java** (Microsoft) | `vscjava.vscode-java-pack` | Compilar, depurar, Maven, pruebas JUnit |
| **Spring Boot Extension Pack** (VMware) | `vmware.vscode-boot-dev-pack` | Panel *Spring Boot Dashboard* para arrancar la app |
| **Angular Language Service** | `Angular.ng-template` | Autocompletado en plantillas Angular |

O desde la terminal:

```powershell
code --install-extension vscjava.vscode-java-pack
code --install-extension vmware.vscode-boot-dev-pack
code --install-extension Angular.ng-template
```

### 9.2 Abrir el proyecto

1. **File → Open Folder…** → selecciona la carpeta **raíz** `renta-vehiculos`.
2. Si pregunta *"Do you trust the authors?"*, responde **Yes, I trust the authors**.
3. Espera a que la barra inferior termine de mostrar *"Java: Importing Maven project(s)…"*. La primera vez tarda 1–3 minutos.

### 9.3 Indicar a VS Code qué JDK usar

Si tienes varios JDK, o VS Code no detecta el correcto:

1. `Ctrl+Shift+P` → **Java: Configure Java Runtime**.
2. En la pestaña **Project JDKs**, selecciona el proyecto `backend` y elige un **JDK 17**.

O de forma explícita en tu configuración de usuario (`Ctrl+Shift+P` → *Preferences: Open User Settings (JSON)*):

```json
{
  "java.configuration.runtimes": [
    {
      "name": "JavaSE-17",
      "path": "C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.21.10002-hotspot",
      "default": true
    }
  ]
}
```

Ajusta `path` a la carpeta real de tu JDK (en macOS algo como `/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home`).

### 9.4 Ejecutar el backend

**Opción A — Terminal integrada (la más confiable):**

1. ``Ctrl+` `` (acento grave) para abrir la terminal.
2. Ejecuta:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

**Opción B — Spring Boot Dashboard:**

1. En la barra lateral, abre **Spring Boot Dashboard**.
2. En *APPS* aparecerá `backend` (o `renta`). Pulsa ▶ **Run**.

**Opción C — Botón Run/Debug sobre la clase main:**

1. Abre `backend/src/main/java/com/renta/RentaApplication.java`.
2. Pulsa **Run** o **Debug**, encima del método `main`.

> [!WARNING]
> **Opciones B y C:** por defecto VS Code puede ejecutar la app con el directorio de trabajo en la **raíz** del repositorio y crear allí un `renta_vehiculos.db` vacío. Para evitarlo, crea `.vscode/launch.json` (menú **Run → Add Configuration… → Java**) con este contenido:

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Backend - RentaApplication",
      "request": "launch",
      "mainClass": "com.renta.RentaApplication",
      "projectName": "backend",
      "cwd": "${workspaceFolder}/backend"
    }
  ]
}
```

La línea clave es `"cwd": "${workspaceFolder}/backend"`. La carpeta `.vscode/` está en `.gitignore`, así que esta configuración se queda solo en tu equipo.

### 9.5 Ejecutar el frontend

1. Abre una **segunda terminal**: botón **+** del panel de terminal, o **Split Terminal**.
2. Ejecuta:

   ```powershell
   cd frontend
   npm install
   npm start
   ```

3. `Ctrl + clic` sobre `http://localhost:4200/` en la salida.

### 9.6 Ejecutar pruebas en VS Code

- Icono **Testing** (matraz) en la barra lateral → ▶ junto a `backend`.
- O en la terminal: `cd backend; .\mvnw.cmd test`.

---

## 10. Abrir y ejecutar en IntelliJ IDEA (JetBrains)

Funciona con **IntelliJ IDEA Community** (gratuita) y **Ultimate**. Ultimate añade soporte avanzado de Spring y Angular, pero no es obligatorio.

### 10.1 Abrir el proyecto

**Opción recomendada — abrir el backend como proyecto Maven:**

1. **File → Open…**
2. Navega a `renta-vehiculos/backend/`, selecciona el archivo **`pom.xml`** → **Open** → **Open as Project**.
3. Si pregunta *"Trust and Open Project?"* → **Trust Project**.
4. IntelliJ importa Maven automáticamente (barra de progreso abajo a la derecha).

**Opción alternativa — abrir la raíz completa (backend + frontend en una ventana):**

1. **File → Open…** → selecciona la carpeta `renta-vehiculos`.
2. Si no detecta Maven automáticamente: clic derecho sobre `backend/pom.xml` → **Add as Maven Project**.

### 10.2 Configurar el JDK

1. **File → Project Structure…** (`Ctrl+Alt+Shift+S`).
2. **Project:**
   - **SDK:** elige un JDK 17 o 21. Si no aparece: **Add SDK → JDK…** y selecciona la carpeta del JDK. También puedes usar **Download JDK…** → *Version 17* → *Vendor: Eclipse Temurin*.
   - **Language level:** `17`.
3. **Modules → backend → Language level:** `17` (o *Project default*).
4. **OK**.

Además, revisa el JDK que usa Maven dentro del IDE:

5. **File → Settings** (`Ctrl+Alt+S`) → **Build, Execution, Deployment → Build Tools → Maven**:
   - **Maven home path:** `Use Maven wrapper` (recomendado).
6. En el mismo grupo, **Maven → Runner → JRE:** `Use Project JDK`.
7. **Build, Execution, Deployment → Build Tools → Maven → Importing → JDK for importer:** `Use Project JDK`.

### 10.3 Configurar codificación UTF-8

**File → Settings → Editor → File Encodings:**

- **Global Encoding:** UTF-8
- **Project Encoding:** UTF-8
- **Default encoding for properties files:** UTF-8

Así evitas ver `aÃ±o` en lugar de `año` en mensajes y comentarios.

### 10.4 Ejecutar el backend

**Opción A — Botón ▶ sobre la clase main:**

1. Abre `src/main/java/com/renta/RentaApplication.java`.
2. Pulsa el ▶ verde junto a `public class RentaApplication` → **Run 'RentaApplication'**.

**Opción B — Maven tool window:**

1. Panel derecho **Maven** → `renta` → **Plugins → spring-boot → spring-boot:run** (doble clic).

**Opción C — Terminal integrada** (`Alt+F12`):

```powershell
.\mvnw.cmd spring-boot:run
```

> [!IMPORTANT]
> **Revisa el directorio de trabajo (Working directory):** **Run → Edit Configurations… → RentaApplication → Working directory** debe ser la carpeta `backend` (o `$MODULE_WORKING_DIR$`). Si abriste la **raíz** del repositorio como proyecto, IntelliJ puede poner la raíz y crear allí un `renta_vehiculos.db` vacío.

### 10.5 Ejecutar el frontend

- **IntelliJ Community:** abre la terminal integrada (`Alt+F12`), pulsa **+** para una pestaña nueva y ejecuta:

  ```powershell
  cd ..\frontend     # si estás en backend/  (o "cd frontend" si estás en la raíz)
  npm install
  npm start
  ```

- **IntelliJ Ultimate / WebStorm:** abre `frontend/package.json` → clic en ▶ junto al script `"start"`.

### 10.6 Ejecutar pruebas

- Clic derecho sobre `src/test/java` → **Run 'All Tests'**.
- O en el panel **Maven** → **Lifecycle → test**.

---

## 11. Abrir y ejecutar en Apache NetBeans

Probado con **Apache NetBeans 2x** (descarga en <https://netbeans.apache.org>). NetBeans reconoce los proyectos Maven de forma nativa: **no hace falta importar ni convertir nada**.

### 11.1 Registrar el JDK 17 en NetBeans

1. **Tools → Java Platforms**.
2. Si no aparece un JDK 17 o 21: **Add Platform…** → *Java Standard Edition* → selecciona la carpeta del JDK (por ejemplo `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot`) → **Next → Finish**.

> [!NOTE]
> El JDK con el que **arranca NetBeans** puede ser distinto del que **usa el proyecto**. Lo importante es el del proyecto (paso 11.3). Si quieres que el propio NetBeans arranque con JDK 17, edita `netbeans_jdkhome` en `<carpeta de NetBeans>/etc/netbeans.conf`.

### 11.2 Abrir el proyecto

1. **File → Open Project…** (`Ctrl+Shift+O`).
2. Navega a `renta-vehiculos/` → selecciona la carpeta **`backend`**. Debe aparecer con el icono de Maven (una **"m"**).
3. **Open Project**.
4. La primera vez, NetBeans descarga las dependencias. Mira la barra de progreso inferior. Si el proyecto aparece con un aviso de *"Problems"*: clic derecho → **Resolve Project Problems…** → **Resolve**, o clic derecho → **Build with Dependencies**.

### 11.3 Configurar JDK y codificación del proyecto

Clic derecho sobre el proyecto `renta` → **Properties**:

1. **Sources:**
   - **Source/Binary Format:** `17`
   - **Encoding:** `UTF-8`
2. **Build → Compile → Java Platform:** el JDK 17 o 21 registrado en el paso 11.1.
3. **OK**.

### 11.4 Ejecutar el backend

**Opción A — Goal de Maven `spring-boot:run` (recomendada):**

1. Clic derecho sobre el proyecto → **Run Maven → Goals…**
2. **Goals:** `spring-boot:run`
3. Marca **Remember as:** y escribe `Arrancar Backend` (así queda guardado).
4. **OK**. La salida aparece en la ventana **Output**.

**Opción B — Botón Run (F6):**

1. Pulsa **Run Project** (▶ verde o `F6`).
2. Si pregunta la clase principal, elige **`com.renta.RentaApplication`** → **Select Main Class**.

**Opción C — Ejecutar la clase directamente:**

1. Abre `Source Packages → com.renta → RentaApplication.java`.
2. Clic derecho dentro del editor → **Run File** (`Shift+F6`).

> [!NOTE]
> NetBeans ejecuta los proyectos Maven con la carpeta del proyecto (`backend/`) como directorio de trabajo, así que la base de datos `renta_vehiculos.db` correcta se usa automáticamente.

Para **detener** el servidor: botón rojo ■ en la ventana **Output**.

### 11.5 Ejecutar el frontend

El soporte de Angular en NetBeans es limitado. Lo recomendado es una terminal:

1. **Window → IDE Tools → Terminal** (o cualquier terminal del sistema).
2. Ejecuta:

   ```powershell
   cd C:\dev\renta-vehiculos\frontend
   npm install
   npm start
   ```

*(Opcional)* Si quieres ver los archivos del frontend dentro de NetBeans: **File → Open Project… → `frontend`**. NetBeans lo reconoce como proyecto HTML5/JavaScript gracias a `package.json`.

### 11.6 Ejecutar pruebas

- Clic derecho sobre el proyecto → **Test** (`Alt+F6`).
- Resultados en la ventana **Test Results**.

---

## 12. Comprobar que todo funciona

### 12.1 Backend respondiendo

Con el backend corriendo, abre en el navegador:

| URL | Debe mostrar |
| :--- | :--- |
| <http://localhost:8080/api/vehiculos> | Un JSON con los vehículos (`[{"tipo":"AUTOMOVIL","id":...}]`) |
| <http://localhost:8080/api/ofertas> | Los cupones `BIENVENIDO10` y `SEMANA20` |
| <http://localhost:8080/api/simulacion> | `{"diaActual":1}` |

O desde la terminal:

```powershell
# Windows PowerShell
Invoke-RestMethod http://localhost:8080/api/vehiculos | Format-Table id, tipo, marca, modelo, disponible

# macOS / Linux / Git Bash
curl http://localhost:8080/api/vehiculos
```

### 12.2 Frontend conectado

1. Abre <http://localhost:4200>.
2. Debes ver la cabecera **"Renta de Vehículos"**, el menú **Vehículos · Rentar / Historial · Clientes · Cupones** y el **Calendario: Día 1**.
3. En **Vehículos** deben aparecer tarjetas (Toyota Corolla, Yamaha MT-07, Mazda 3).
4. Abre las herramientas de desarrollo del navegador (`F12`) → pestaña **Console**: no debe haber errores rojos de **CORS** ni de conexión.

### 12.3 Prueba de persistencia (requisito de la rúbrica)

1. Crea un vehículo desde la web.
2. En la terminal del backend: `Ctrl + C`.
3. Vuelve a arrancar el backend (`.\mvnw.cmd spring-boot:run`).
4. Recarga la página: el vehículo **sigue ahí**, guardado en `backend/renta_vehiculos.db`.

---

## 13. Pruebas automatizadas y Javadoc

### 13.1 Ejecutar las 21 pruebas

```powershell
cd backend
.\mvnw.cmd test
```

**Resultado esperado:**

```text
Tests run: 10 ... in com.renta.model.VehiculoTest
Tests run: 7  ... in com.renta.controller.VehiculoControllerTest
Tests run: 4  ... in com.renta.controller.RentaFlujoCompletoTest
Tests run: 21, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

> [!NOTE]
> Las pruebas usan una **base de datos temporal**. **No modifican** `renta_vehiculos.db`. Puedes ejecutarlas con el backend detenido o encendido.

Para ejecutar solo una clase de pruebas:

```powershell
.\mvnw.cmd -Dtest=VehiculoTest test
```

### 13.2 Consultar y regenerar el Javadoc

- **Ver la documentación ya generada:** abre en el navegador `backend/javadoc/apidocs/index.html`.
- **Regenerarla** (después de cambiar comentarios):

  ```powershell
  cd backend
  .\mvnw.cmd javadoc:javadoc
  ```

---

## 14. Solución de problemas

### 14.1 Problemas de Java (los más frecuentes)

| Mensaje de error | Causa | Solución |
| :--- | :--- | :--- |
| `'java' no se reconoce como nombre de un cmdlet...` / `java: command not found` | Java no instalado o no está en el PATH | Instala JDK 17 ([4](#4-instalar-lo-que-falte)) y agrega `%JAVA_HOME%\bin` al PATH ([5.1](#51-windows--interfaz-gráfica)). Cierra y reabre la terminal. |
| `The JAVA_HOME environment variable is not defined correctly. This environment variable is needed to run this program. NB: JAVA_HOME should point to a JDK not a JRE` | `JAVA_HOME` vacío, apunta a `\bin`, a un JRE o a una carpeta que ya no existe | Corrige `JAVA_HOME` a la carpeta **raíz** del JDK 17 ([5](#5-configurar-java_home-paso-crítico)). |
| `error: invalid target release: 17` / `release version 17 not supported` / `Fatal error compiling: error: release version 17 not supported` | Maven está usando un JDK **anterior a 17** (8 u 11) | Ejecuta `.\mvnw.cmd -v` y mira la línea `Java version`. Si dice 11 o 1.8, cambia `JAVA_HOME` a un JDK 17 ([5.4](#54-usar-un-jdk-concreto-solo-para-esta-sesión-sin-tocar-el-sistema)). En el IDE, cambia el SDK del proyecto ([9.3](#93-indicar-a-vs-code-qué-jdk-usar), [10.2](#102-configurar-el-jdk), [11.3](#113-configurar-jdk-y-codificación-del-proyecto)). |
| `UnsupportedClassVersionError: ... has been compiled by a more recent version of the Java Runtime (class file version 61.0), this version ... only recognizes class file versions up to 55.0` | Se compiló con Java 17 pero se ejecuta con Java 11 (o más viejo) | Unifica: `java -version` y `.\mvnw.cmd -v` deben mostrar el mismo JDK 17+. En el IDE revisa el JRE de la configuración de ejecución. |
| `No compiler is provided in this environment. Perhaps you are running on a JRE rather than a JDK?` | `JAVA_HOME` o el IDE apuntan a un **JRE** | Instala un **JDK** y apunta `JAVA_HOME` a él. |
| `java -version` muestra 17 pero `.\mvnw.cmd -v` muestra otra versión | `JAVA_HOME` apunta a un JDK distinto al del PATH | Iguala ambos: `JAVA_HOME` = carpeta del JDK 17, y `%JAVA_HOME%\bin` el primero en el PATH. |
| Instalé Java pero la terminal del IDE sigue diciendo que no existe | El IDE se abrió antes de instalar y conserva las variables viejas | Cierra **completamente** el IDE y ábrelo de nuevo ([5.3](#53-windows--la-variable-existe-pero-la-terminal-no-la-ve)). |
| El IDE cambió `<java.version>` a 21/25 o la versión de Spring Boot en `pom.xml` | Una extensión de "modernización" o "upgrade" | Restaura los valores originales: `<java.version>17</java.version>` y Spring Boot `3.5.3`. Con `git checkout -- backend/pom.xml` vuelves a la versión del repositorio. |

**Diagnóstico rápido de Java:**

```powershell
java -version
javac -version
echo $env:JAVA_HOME
where.exe java
cd backend; .\mvnw.cmd -v     # muestra exactamente qué Java usa Maven
```

### 14.2 Problemas del Maven Wrapper y el backend

| Síntoma | Causa | Solución |
| :--- | :--- | :--- |
| `.\mvnw.cmd : El término no se reconoce` | No estás en la carpeta `backend` | `cd backend` y repite. |
| `./mvnw: Permission denied` (macOS/Linux) | El archivo perdió el permiso de ejecución (típico al descargar ZIP) | `chmod +x mvnw` |
| `/bin/sh^M: bad interpreter` (Linux/macOS) | `mvnw` con finales de línea de Windows (CRLF) | `sed -i 's/\r$//' mvnw` (Linux) o vuelve a clonar con Git (el repo fuerza LF para `mvnw`). |
| `Could not transfer artifact...` / `Connection timed out` / `PKIX path building failed` | Sin internet, proxy institucional o antivirus inspeccionando HTTPS | Usa otra red (por ejemplo, los datos del celular) la primera vez. Después las dependencias quedan en caché en `~/.m2`. |
| `Web server failed to start. Port 8080 was already in use.` | Ya hay otro backend (u otro programa) usando el 8080 | Cierra la otra terminal o el IDE que lo esté ejecutando. Para liberarlo a la fuerza: ver [14.5](#145-liberar-puertos-ocupados). |
| Los datos "desaparecieron" / la app muestra listas vacías | El backend se arrancó desde **otra carpeta** y creó un `.db` nuevo y vacío | Detén el backend, borra el `renta_vehiculos.db` sobrante (el que **no** está en `backend/`) y arranca desde `backend/` ([8.1](#81-backend-terminal-1), [9.4](#94-ejecutar-el-backend), [10.4](#104-ejecutar-el-backend)). |
| `[SQLITE_BUSY] The database file is locked` | Otro programa tiene abierto el `.db` (DB Browser for SQLite, otra instancia del backend) | Cierra el otro programa o la otra instancia. |
| Acentos raros (`aÃ±o`) en la consola de Windows | La consola usa una codificación distinta de UTF-8 | Solo es visual. Para corregirlo, ejecuta `chcp 65001` antes de arrancar. Los datos y la API ya usan UTF-8. |
| `BUILD FAILURE` en `mvnw test` | Algún cambio local rompió una prueba | Lee el bloque `[ERROR]` indicado. Con `git status` ves qué archivos cambiaste y con `git checkout -- <archivo>` los restauras. |

### 14.3 Problemas de Node.js / Angular

| Síntoma | Causa | Solución |
| :--- | :--- | :--- |
| `npm : No se puede cargar el archivo ...\npm.ps1 porque la ejecución de scripts está deshabilitada en este sistema` | Política de ejecución de PowerShell | Ejecuta **una vez**: `Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned` y confirma con `S`. O usa **CMD** en lugar de PowerShell. |
| `'npm' no se reconoce...` / `node: command not found` | Node no instalado o terminal abierta antes de instalar | Instala Node LTS ([4](#4-instalar-lo-que-falte)) y reabre la terminal o el IDE. |
| `Node.js version vXX is not supported by Angular CLI` / `The Angular CLI requires a minimum Node.js version` | Node demasiado viejo | Actualiza a Node **LTS** (`winget upgrade OpenJS.NodeJS.LTS`). Con nvm: `nvm install --lts`. |
| `'ng' no se reconoce...` | Angular CLI no está instalado globalmente (no hace falta) | Usa `npm start` o `npx ng serve`. |
| `npm ERR! ERESOLVE unable to resolve dependency tree` | Conflicto de versiones en la caché | `npm cache verify` y luego `npm install`. Si persiste: borra `node_modules` y `package-lock.json` local **solo como último recurso** y repite `npm install`. |
| `Port 4200 is already in use` | Otro `ng serve` corriendo | Ciérralo, o usa otro puerto: `npx ng serve --port 4300` (el backend acepta cualquier origen). |
| La página carga pero muestra *"No se pudo conectar con el servidor. Verifica que el backend esté en ejecución en http://localhost:8080"* | El backend no está corriendo, o falló al arrancar | Revisa la Terminal 1: debe decir `Started RentaApplication`. Comprueba <http://localhost:8080/api/vehiculos>. |
| Error de **CORS** en la consola del navegador | Normalmente es el backend caído (el navegador lo reporta como CORS) | Asegúrate de que el backend esté arriba. Todos los controladores tienen `@CrossOrigin(origins = "*")`. |
| Cambios en el código del frontend no se ven | Caché del navegador | `Ctrl + F5`, o detén y vuelve a ejecutar `npm start`. |

**Restablecer `node_modules` limpio:**

```powershell
cd frontend
Remove-Item -Recurse -Force node_modules, .angular -ErrorAction SilentlyContinue
npm install
npm start
```

```bash
# macOS / Linux
cd frontend && rm -rf node_modules .angular && npm install && npm start
```

### 14.4 Problemas específicos de cada IDE

**VS Code**

| Síntoma | Solución |
| :--- | :--- |
| Subrayados rojos en todo el código Java, `cannot be resolved` | `Ctrl+Shift+P` → **Java: Clean Java Language Server Workspace** → *Restart and delete*. |
| No aparece el botón Run sobre `main` | Instala **Extension Pack for Java** y espera a que termine *"Importing Maven projects"*. |
| Spring Boot Dashboard vacío | Recarga la ventana (`Ctrl+Shift+P` → *Developer: Reload Window*). |
| Se creó `renta_vehiculos.db` en la raíz | Usa el `launch.json` con `"cwd": "${workspaceFolder}/backend"` ([9.4](#94-ejecutar-el-backend)) y borra el `.db` de la raíz. |

**IntelliJ IDEA**

| Síntoma | Solución |
| :--- | :--- |
| `java: error: release version 17 not supported` | **Project Structure → Project SDK** = 17+ y **Settings → Build → Compiler → Java Compiler → Target bytecode version** = 17. |
| Imports en rojo / dependencias no encontradas | Panel **Maven** → 🔄 **Reload All Maven Projects**. Si sigue: **File → Invalidate Caches… → Invalidate and Restart**. |
| `Cannot resolve symbol 'springframework'` | El proyecto no se importó como Maven: clic derecho en `pom.xml` → **Add as Maven Project**. |
| Datos vacíos al ejecutar desde el IDE | **Run → Edit Configurations → Working directory** = carpeta `backend` ([10.4](#104-ejecutar-el-backend)). |

**NetBeans**

| Síntoma | Solución |
| :--- | :--- |
| Proyecto con icono de advertencia, *"Some dependency artifacts are not in the local repository"* | Clic derecho → **Build with Dependencies**, o **Resolve Project Problems**. |
| `Unsupported major.minor version` o `invalid target release` | **Properties → Build → Compile → Java Platform** = JDK 17+ ([11.3](#113-configurar-jdk-y-codificación-del-proyecto)). |
| F6 pide seleccionar una clase principal | Elige `com.renta.RentaApplication`, o usa el goal `spring-boot:run` ([11.4](#114-ejecutar-el-backend)). |
| El servidor sigue ocupando el 8080 tras cerrar | Detén con el botón ■ de la ventana **Output** antes de volver a ejecutar. |

### 14.5 Liberar puertos ocupados

```powershell
# Windows: ver qué proceso usa el 8080 y terminarlo
Get-NetTCPConnection -LocalPort 8080 -State Listen | Select-Object OwningProcess
Stop-Process -Id <PID> -Force

# Equivalente con netstat (CMD)
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

```bash
# macOS / Linux
lsof -i :8080
kill -9 <PID>
```

Cambia `8080` por `4200` para el frontend.

### 14.6 Restablecer la base de datos

`backend/renta_vehiculos.db` ya viene con datos de ejemplo. Si la dañaste o quieres volver al estado original:

```powershell
# Detén el backend primero (Ctrl + C) y luego:
git checkout -- backend/renta_vehiculos.db
```

Si borras el archivo `.db` por completo, el backend crea las tablas automáticamente al arrancar y siembra los cupones `BIENVENIDO10` y `SEMANA20`, pero **sin** vehículos ni clientes (tendrías que capturarlos desde la web).

---

## 15. Apéndice: comandos de referencia

| Acción | Windows (PowerShell) | macOS / Linux |
| :--- | :--- | :--- |
| Ver versión de Java que usa Maven | `cd backend; .\mvnw.cmd -v` | `cd backend && ./mvnw -v` |
| Arrancar backend | `.\mvnw.cmd spring-boot:run` | `./mvnw spring-boot:run` |
| Compilar backend | `.\mvnw.cmd -q test-compile` | `./mvnw -q test-compile` |
| Pruebas backend | `.\mvnw.cmd test` | `./mvnw test` |
| Empaquetar `.jar` | `.\mvnw.cmd package -DskipTests` | `./mvnw package -DskipTests` |
| Ejecutar el `.jar` (desde `backend/`) | `java -jar target\backend-0.0.1-SNAPSHOT.jar` | `java -jar target/backend-0.0.1-SNAPSHOT.jar` |
| Limpiar compilación | `.\mvnw.cmd clean` | `./mvnw clean` |
| Generar Javadoc | `.\mvnw.cmd javadoc:javadoc` | `./mvnw javadoc:javadoc` |
| Instalar dependencias frontend | `npm install` | `npm install` |
| Arrancar frontend | `npm start` | `npm start` |
| Build de producción frontend | `npm run build` | `npm run build` |
| Actualizar el repositorio | `git pull` | `git pull` |

**URLs del sistema en ejecución:**

| Servicio | URL |
| :--- | :--- |
| Aplicación web | <http://localhost:4200> |
| API REST (raíz de vehículos) | <http://localhost:8080/api/vehiculos> |
| Javadoc (archivo local) | `backend/javadoc/apidocs/index.html` |

---

➡️ **Siguiente paso:** con el sistema corriendo, lee el [Manual 2 · Funcionamiento y Lógica del Sistema](MANUAL_FUNCIONAMIENTO.md).
