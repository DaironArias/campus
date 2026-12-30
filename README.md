<p align="center">
  <img src="docs/images/campus-icon.png" alt="Campus App Icon" width="92" />
</p>

<h1 align="center">Campus</h1>

<p align="center">
  <strong>Organizador universitario 100% offline, manual y ultraligero para Android.</strong><br/>
  Sin cuentas, sin nube y sin distracciones: solo tu horario, tu mochila de hoy, apuntes puntuales y recordatorios locales nativos.
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-API%2024%2B-10B981?style=flat-square&logo=android&logoColor=white" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-6366F1?style=flat-square&logo=kotlin&logoColor=white" />
  <img alt="Offline" src="https://img.shields.io/badge/100%25%20Offline-Room%20SQLite-3B82F6?style=flat-square" />
  <img alt="R8 Release" src="https://img.shields.io/badge/Release-R8%20Minified-F59E0B?style=flat-square" />
</p>

---

<p align="center">
  <img src="docs/images/campus-overview.jpg" alt="Vistas principales de Campus: Hoy, Horario y Apuntes puntuales" width="100%" />
</p>

## Filosofía

**Campus** no es un cuaderno pesado para tomar apuntes extensos ni depende de servidores externos. Está diseñada para resolver en segundos la logística real del día a día universitario con una sola mano:

- **100% local e instantánea:** sin inicio de sesión, sin cuentas, sin sincronización en la nube ni consumo de datos.
- **Estética minimalista oscura** (inspirada en Linear / Apple Dark Mode) pensada para escaneo rápido entre clases.
- **Almacenamiento ligero:** las fotos tomadas desde la app se comprimen automáticamente (máx. 1600 px, JPEG 82%) y se limpian archivos huérfanos en segundo plano.

---

## Funcionalidades principales

| Módulo | Qué te permite hacer |
| :--- | :--- |
| **Hoy** | Muestra tu tarjeta **"Mochila de hoy"** (kits pre-clase de las materias que tienes hoy + ítems pendientes de `Imprimir` o `Llevar`, incluyendo lo que debes imprimir para mañana) con acción de **Deshacer**, y tu **Línea de tiempo** del día. |
| **Horario** | Alterna entre vista **Día** y **Semana**. Soporta bloques recurrentes y puntuales con 6 categorías (`Clase`, `Estudio`, `Almuerzo`, `Gym`, `Juego`, `Personal`), **bloques solapados en columnas proporcionales** y línea roja de hora actual (**"Ahora"**). |
| **Apuntes puntuales** | Captura rápida desde el botón **`+`** para **Fotos** (cámara o galería), **PDFs/archivos**, **Tareas cortas** y **Notas clave**, con etiquetas de acción (`Imprimir`, `Llevar`, `Entregar`, `Repasar`) y filtros por etiqueta o materia. |
| **Materias** | Configura cada asignatura con color, salón habitual y su **kit pre-clase** (ej. bata, guantes, calculadora, guía) que alimenta automáticamente tu Mochila de hoy y tus alertas. |
| **Recordatorios locales** | Alarmas nativas offline con `AlarmManager` y canales separados (*Urgente: Llevar/Imprimir/Pre-clase* y *Horario*). Sobreviven a reinicios del teléfono y cambios de zona horaria, y al tocar la notificación abren directamente el apunte o bloque vinculado. |
| **Respaldo local JSON** | Exporta e importa toda tu estructura (materias, horario, apuntes y recordatorios) en un archivo `.json` ligero, revisa el espacio de adjuntos y reinicia el semestre con **"Empezar en blanco"**. |

<p align="center">
  <img src="docs/images/campus-features.jpg" alt="Materias, kits pre-clase, recordatorios locales y respaldo JSON" width="100%" />
</p>

---

## Cómo usar la app

### 1. Configura tus materias y kits pre-clase
1. Entra a la pestaña **Materias** y pulsa **`+`**.
2. Escribe el nombre de la asignatura, el salón y elige un color identificador.
3. Agrega los elementos de su **Kit pre-clase** (por ejemplo: *Bata*, *Guantes*, *Guía de laboratorio*).
4. Si quieres borrar los datos de ejemplo iniciales para arrancar tu semestre desde cero, toca el ícono de **Ajustes (engranaje)** en la esquina superior de **Materias** y selecciona **Empezar en blanco**.

### 2. Arma tu horario semanal (o eventos puntuales)
1. Ve a **Horario** y toca **`+`** (o toca cualquier bloque existente para editarlo).
2. Elige si el bloque se repite todas las semanas o es una fecha puntual (parciales, exposiciones, entregas).
3. Selecciona la categoría, vincula la materia si aplica y activa un recordatorio rápido (*30 min antes*, *1 hora antes* o *Noche anterior a las 21:00*).
4. Usa el selector **Día / Semana** para ver tu jornada detallada (con la línea roja de la hora actual) o el panorama semanal completo.

### 3. Registra apuntes puntuales en segundos
1. Desde **Hoy** o **Apuntes**, pulsa el botón flotante **`+`**.
2. Escoge el tipo: **Foto de tablero/diapositiva**, **PDF o archivo**, **Tarea corta** o **Nota rápida**.
3. Asigna la etiqueta de acción (`Imprimir`, `Llevar`, `Entregar`, `Repasar`), la materia y, si quieres, un recordatorio local exacto.
4. Los ítems marcados como **Imprimir** o **Llevar** aparecerán automáticamente en tu **Mochila de hoy** para que no olvides nada antes de salir de casa.

### 4. Gestiona tus alertas y respaldos locales
- **Recordatorios:** toca la **campana** en la parte superior de **Hoy** para ver, activar, pausar o probar tus notificaciones locales nativas.
- **Respaldo local:** toca el **engranaje** en **Materias** para **Exportar respaldo (.json)**, **Importar respaldo (.json)** (reprogramando automáticamente tus alarmas activas) o consultar cuánto espacio ocupan tus adjuntos.

---

## Arquitectura del proyecto

El proyecto sigue una arquitectura MVVM modular en Kotlin + Jetpack Compose:

```text
app/src/main/java/com/example/
├── models/          # Modelos de dominio, helpers de fecha/hora y cálculos de alarmas
├── data/            # Room (SQLite), DAOs, LocalFileStorage y LocalBackupManager (JSON)
├── notifications/   # AlarmManager, canales nativos, BroadcastReceivers y BootReschedule
├── state/           # UniUiState y UniViewModel (StateFlow reactivo)
└── ui/
    ├── theme/       # Paleta oscura minimalista, tipografía local (Inter + JetBrains Mono)
    ├── screens/     # TodayScreen, ScheduleScreen, NotesScreen, SubjectsScreen
    └── components/  # Hojas modales (QuickAdd, Editors, Reminders, Settings) y componentes
```

---

## Compilación Release con R8 en GitHub Actions (Manual)

La variante `release` en `app/build.gradle.kts` tiene habilitados **R8 (`isMinifyEnabled = true`)** y **reducción de recursos (`isShrinkResources = true`)** con reglas dedicadas en `app/proguard-rules.pro`.

El workflow [`.github/workflows/build-release-r8.yml`](.github/workflows/build-release-r8.yml) está configurado **exclusivamente con `workflow_dispatch`**: al sincronizar o hacer push desde AI Studio **no se ejecutará automáticamente**. Solo compilará cuando tú lo dispares manualmente.

### Cómo lanzar una compilación Release R8 en GitHub
1. Sincroniza el proyecto con tu repositorio de GitHub.
2. En GitHub, abre la pestaña **Actions**.
3. Selecciona el workflow **Build Release (R8)** en la columna izquierda.
4. Pulsa **Run workflow**, elige si deseas generar **`apk`**, **`aab`** o **`both`** (y si quieres correr los tests unitarios antes), y confirma.
5. Al terminar, descarga tu APK/AAB optimizado con R8 (y su `mapping.txt`) desde la sección **Artifacts** de esa ejecución.

### Firma persistente recomendada (Opcional)
Si aún no configuras secretos en GitHub, el workflow generará automáticamente un keystore temporal para que puedas compilar y probar el APK Release R8 de inmediato.

Para firmar todas tus versiones con la misma llave (y poder actualizar el APK en tu teléfono sin desinstalarlo), agrega estos 3 secretos en **GitHub → Settings → Secrets and variables → Actions**:

| Secreto | Descripción |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Tu archivo `.jks` (con alias `upload`) codificado en Base64: `base64 -w 0 my-upload-key.jks` |
| `STORE_PASSWORD` | Contraseña del keystore |
| `KEY_PASSWORD` | Contraseña de la llave `upload` |

---

## Compilación y pruebas locales

```bash
# Ejecutar pruebas unitarias de lógica de horarios y recordatorios
./gradlew :app:testDebugUnitTest

# Compilar APK Debug
./gradlew :app:assembleDebug

# Compilar APK Release optimizado con R8 (requiere keystore configurado)
KEYSTORE_PATH=./my-upload-key.jks STORE_PASSWORD=*** KEY_PASSWORD=*** ./gradlew :app:assembleRelease
```
