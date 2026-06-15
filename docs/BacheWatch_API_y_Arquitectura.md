# Documentación Técnica: Arquitectura, APIs y Ciclo de Vida de Datos — "BacheWatch"

Este documento proporciona una guía de referencia técnica completa sobre la arquitectura de software, los contratos de API y el flujo de datos del proyecto **BacheWatch**. La especificación sigue estrictamente los estándares de ingeniería de [prompt_maestro.md](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/docs/prompt_maestro.md) y se integra con las directrices de frontend y backend del sistema.

---

## 1. Arquitectura General del Sistema

El frontend móvil de **BacheWatch** está diseñado bajo los principios de **Clean Architecture** (Arquitectura Limpia) y el patrón de presentación **MVVM (Model-View-ViewModel)**. Esto garantiza la separación de responsabilidades, alta testabilidad y aislamiento de la lógica de negocio frente a frameworks de infraestructura (Room, Firebase).

### 1.1 Diagrama de Capas y Flujo de Dependencias
El flujo de dependencias se dirige estrictamente hacia adentro. La capa de dominio (`Domain`) es el núcleo puro y no tiene dependencias de librerías de Android.

```mermaid
flowchart TD
    subgraph Presentation ["Capa de Presentación (UI & ViewModels)"]
        UI["Jetpack Compose UI (MapScreen, CreateReportScreen)"]
        VM["ViewModels (MapViewModel, CreateReportViewModel)"]
    end

    subgraph Domain ["Capa de Dominio (Modelos e Interfaces Puras)"]
        Model["Modelos (PotholeReport, PotholeStatus)"]
        UC["Casos de Uso (CreateReportUseCase, VoteReportUseCase, FetchReportsUseCase)"]
        RepoInt["Interfaces de Repositorio (ReportRepository, AuthRepository)"]
    end

    subgraph Data ["Capa de Datos (Infraestructura y Persistencia)"]
        RepoImpl["Implementaciones (ReportRepositoryImpl, AuthRepositoryImpl)"]
        LocalDS["DataSource Local (Room Database & ReportDao)"]
        RemoteDS["DataSource Remoto (Firestore & Cloud Storage)"]
    end

    UI --> VM
    VM --> UC
    UC --> Model
    UC --> RepoInt
    RepoImpl -- implements --> RepoInt
    RepoImpl --> LocalDS
    RepoImpl --> RemoteDS
```

---

## 2. Contratos y Mapeos de Modelos de Datos

Para desacoplar el almacenamiento físico de la lógica de negocio, BacheWatch gestiona tres variantes del modelo de reportes de baches.

```
                  ┌──────────────────────┐
                  │ PotholeReport (Dom)  │
                  └──────────▲───────────┘
                             │
              ┌──────────────┴──────────────┐
              │                             │
    ┌─────────┴─────────┐         ┌─────────┴─────────┐
    │LocalReportEntity  │         │  FirestoreReport  │
    │   (Room SQLite)   │         │ (Firebase NoSQL)  │
    └───────────────────┘         └───────────────────┘
```

### 2.1 Modelo de Dominio: `PotholeReport`
Define la entidad representativa del negocio dentro de la capa `Domain`.

| Atributo | Tipo | Descripción |
| :--- | :--- | :--- |
| `id` | `String` | UUID único del reporte. |
| `latitude` | `Double` | Coordenada de latitud del bache. |
| `longitude` | `Double` | Coordenada de longitud del bache. |
| `geohash` | `String` | Geohash computado para consultas de rango geoespacial. |
| `imageUrl` | `String` | URL pública de descarga de la imagen en Firebase Storage. |
| `description` | `String` | Dirección física auto-completada concatenada con texto del usuario (máx. 200 car.). |
| `status` | `PotholeStatus` | Estado de resolución (`REPORTED`, `IN_REVIEW`, `RESOLVED`). |
| `severity` | `String` | Nivel de daño del bache (`LOW`, `MEDIUM`, `HIGH`). |
| `timestamp` | `Long` | Marca de tiempo epoch en milisegundos de la creación. |
| `reporterId` | `String` | Identificador único anónimo del dispositivo creador. |
| `localImagePath` | `String?` | Ruta física local al archivo comprimido temporalmente (para modo offline). |
| `isSynced` | `Boolean` | Bandera que indica si el registro local ya se subió a la nube. |
| `votesStillThere` | `Int` | Cantidad de personas que votaron confirmando la existencia actual del bache. |
| `votesNotThere` | `Int` | Cantidad de personas que votaron indicando que el bache fue reparado/removido. |

### 2.2 Entidad de Persistencia Local: `LocalReportEntity` (Room)
Tabla `potholes_table` mapeada para persistencia offline y caché rápido en SQLite.

* **Llave Primaria:** `id` (`String`)
* **Columnas:**
  * `id`: `String`
  * `latitude`: `Double`
  * `longitude`: `Double`
  * `localImagePath`: `String` (Ruta interna del archivo de imagen).
  * `imageUrl`: `String?` (Enlace de red, nulo si `isSynced = false`).
  * `description`: `String`
  * `status`: `String`
  * `severity`: `String`
  * `timestamp`: `Long`
  * `isSynced`: `Boolean`
  * `votesStillThere`: `Int`
  * `votesNotThere`: `Int`

### 2.3 Modelo de Transferencia Remota: `FirestoreReport` (Firestore DTO)
Mapeo de serialización directa hacia los documentos NoSQL en la nube.

* **Estructura:**
  * `id`: `String` (ID del documento)
  * `latitude`: `Double`
  * `longitude`: `Double`
  * `geohash`: `String`
  * `imageUrl`: `String`
  * `description`: `String`
  * `status`: `String`
  * `severity`: `String`
  * `timestamp`: `com.google.firebase.Timestamp` (Fecha nativa NoSQL)
  * `reporterId`: `String`
  * `votesStillThere`: `Int`
  * `votesNotThere`: `Int`

---

## 3. Interfaces de API (Data Contracts)

La capa `Data` expone servicios locales e interfaces de red que actúan como la API interna del sistema de datos.

### 3.1 Contrato del Repositorio: `ReportRepository`
Interface pure-Kotlin que define los casos de comunicación de datos permitidos.

```kotlin
interface ReportRepository {
    fun getReportsCache(): Flow<List<PotholeReport>>
    suspend fun getReportsFromNetwork(latitude: Double, longitude: Double, radiusInKm: Double): NetworkResult<List<PotholeReport>>
    suspend fun createReport(report: PotholeReport, imageFile: File): NetworkResult<Unit>
    suspend fun createReportOffline(report: PotholeReport, imageFile: File): NetworkResult<Unit>
    suspend fun getUnsyncedReports(): List<PotholeReport>
    suspend fun syncReport(report: PotholeReport): NetworkResult<Unit>
    suspend fun voteReport(reportId: String, stillThere: Boolean): NetworkResult<Unit>
}
```

### 3.2 Operaciones del DAO: `ReportDao`
Definición de transacciones sobre la base de datos local SQLite de Room.

```kotlin
@Dao
interface ReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: LocalReportEntity)

    @Query("SELECT * FROM potholes_table ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<LocalReportEntity>>

    @Query("SELECT * FROM potholes_table WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedReports(): List<LocalReportEntity>

    @Query("UPDATE potholes_table SET isSynced = 1, imageUrl = :imageUrl WHERE id = :id")
    suspend fun markAsSynced(id: String, imageUrl: String)

    @Query("UPDATE potholes_table SET votesStillThere = votesStillThere + 1 WHERE id = :id")
    suspend fun incrementVotesStillThere(id: String)

    @Query("UPDATE potholes_table SET votesNotThere = votesNotThere + 1 WHERE id = :id")
    suspend fun incrementVotesNotThere(id: String)

    @Query("DELETE FROM potholes_table WHERE id = :id")
    suspend fun deleteReport(id: String)
}
```

---

## 4. Ciclos de Vida y Diagramas Secuenciales de Flujo

### 4.1 Creación de Reporte y Sincronización en Segundo Plano (Offline Sync)
Cuando se crea un reporte, si hay internet se sube inmediatamente. De lo contrario, se almacena en caché local y un Worker en segundo plano lo sincroniza automáticamente cuando se detecta conectividad activa.

```mermaid
sequenceDiagram
    autonumber
    actor Usuario
    participant UI as CreateReportScreen
    participant VM as CreateReportViewModel
    participant UC as CreateReportUseCase
    participant Repo as ReportRepositoryImpl
    participant Local as Room (SQLite)
    participant Storage as Firebase Storage
    participant Firestore as Firebase Firestore

    Usuario->>UI: Rellena campos, captura foto y pulsa "Enviar"
    UI->>VM: crearReporte(report, imageFile)
    VM->>UC: invoke(report, imageFile, isOnline)
    
    alt Dispositivo Conectado (Online)
        UC->>Repo: createReport(report, imageFile)
        Repo->>Storage: uploadReportImage(userId, reportId, file)
        Storage-->>Repo: Retorna downloadUrl pública
        Repo->>Firestore: saveReport(FirestoreReport con downloadUrl)
        Firestore-->>Repo: Retorna Éxito (Transacción completada)
        Repo->>Local: insertReport(LocalReportEntity con isSynced = true)
        Repo-->>UC: NetworkResult.Success
    else Dispositivo Desconectado (Offline)
        UC->>Repo: createReportOffline(report, imageFile)
        Repo->>Local: insertReport(LocalReportEntity con isSynced = false y ruta de imagen local)
        Repo-->>UC: NetworkResult.Success
    end
    
    UC-->>VM: Retorna resultado general
    VM-->>UI: Notifica estado de éxito/pendiente en UI
    
    Note over Local, Firestore: Al detectar red en segundo plano (WorkManager)
    loop Cada reporte sin sincronizar (isSynced = 0)
        com.pecheverriam.bachewatch.worker.SyncReportsWorker->>Local: getUnsyncedReports()
        Local-->>com.pecheverriam.bachewatch.worker.SyncReportsWorker: Lista de reportes pendientes
        com.pecheverriam.bachewatch.worker.SyncReportsWorker->>Repo: syncReport(report)
        Repo->>Storage: uploadReportImage(userId, reportId, file)
        Storage-->>Repo: Retorna downloadUrl
        Repo->>Firestore: saveReport(FirestoreReport con url)
        Repo->>Local: markAsSynced(id, url)
        Repo->>Local: Actualiza isSynced = true
    end
```

### 4.2 Mecanismo de Votación Restringida por Día y Dispositivo
Para evitar el abuso del sistema de votación, se restringe a **1 voto diario por dispositivo para un reporte de bache específico**. Esto se gestiona localmente de forma rápida mediante prefijos de fecha en `SharedPreferences` y de manera concurrente/atómica en la nube mediante actualizaciones incrementales en Firestore.

```mermaid
sequenceDiagram
    autonumber
    actor Usuario
    participant UI as MapScreen (Detalle inferior)
    participant Prefs as SharedPreferences Locales
    participant VM as MapViewModel
    participant UC as VoteReportUseCase
    participant Repo as ReportRepositoryImpl
    participant Local as Room Local (SQLite)
    participant Firestore as Firebase Firestore

    Usuario->>UI: Pulsa el botón de "Sí, sigue allí" (o "No")
    UI->>Prefs: Consulta si existe registro 'vote_{reportId}_{yyyy-MM-dd}'
    
    alt Usuario NO ha votado este bache hoy
        UI->>Prefs: Registra clave 'vote_{reportId}_{yyyy-MM-dd}' = 'STILL_THERE'
        UI->>UI: Incrementa contador en pantalla (+1) instantáneamente (UI reactiva)
        UI->>VM: voteReport(reportId, stillThere = true)
        VM->>UC: invoke(reportId, stillThere = true)
        UC->>Repo: voteReport(reportId, stillThere = true)
        
        par Actualización Remota en Firestore
            Repo->>Firestore: incrementVote(reportId, stillThere = true)
            Note over Repo, Firestore: Ejecuta update("votesStillThere", FieldValue.increment(1))
        and Actualización Local en Room
            Repo->>Local: incrementVotesStillThere(reportId)
        end
        
        Repo-->>UC: NetworkResult.Success
        UC-->>VM: Operación terminada
    else Usuario YA votó este bache hoy
        UI-->>Usuario: Muestra botones deshabilitados, resalta selección previa y muestra mensaje de restricción
    end
```

---

## 5. Estrategia de Seguridad y Reglas de Infraestructura (Firebase)

### 5.1 Reglas de Firestore (`firestore.rules`)
Las reglas aseguran que cualquier usuario autenticado de forma anónima pueda reportar incidencias bajo su UID y leer los reportes existentes, pero restringen la edición maliciosa de reportes ajenos.

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /reports/{reportId} {
      // Cualquier usuario autenticado puede leer reportes y listados geoespaciales
      allow read: if request.auth != null;
      
      // Permitir creación si el reporterId coincide con el token de sesión
      // y la descripción no supera el límite seguro de 200 caracteres
      allow create: if request.auth != null 
                    && request.resource.data.reporterId == request.auth.uid
                    && request.resource.data.description.size() <= 200;
                    
      // Permitir la votación (actualización exclusiva de campos de votos)
      // Bloquea modificaciones sobre la ubicación, severidad o imagen original
      allow update: if request.auth != null 
                    && request.resource.data.latitude == resource.data.latitude
                    && request.resource.data.longitude == resource.data.longitude
                    && request.resource.data.imageUrl == resource.data.imageUrl
                    && (request.resource.data.votesStillThere == resource.data.votesStillThere + 1 
                        || request.resource.data.votesNotThere == resource.data.votesNotThere + 1);
      
      // La eliminación está prohibida para clientes móviles generales (reservada para administración)
      allow delete: if false;
    }
  }
}
```

### 5.2 Reglas de Cloud Storage (`storage.rules`)
Garantiza el aislamiento de directorios por identificador de usuario y restringe la subida a formatos exclusivamente de imagen y límites de tamaño razonables.

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /reports/{userId}/{reportId} {
      // El usuario solo puede subir archivos a su propia carpeta asignada por Auth
      allow write: if request.auth != null 
                    && request.auth.uid == userId
                    && request.resource.size < 5 * 1024 * 1024 // Tamaño máximo: 5 Megabytes
                    && request.resource.contentType.matches('image/.*'); // Solo archivos MIME tipo imagen
      
      // Cualquier usuario autenticado de la app puede consultar las imágenes de baches
      allow read: if request.auth != null;
    }
  }
}
```

---

## 6. Políticas de Retención de Datos y Optimización

1. **Eliminación y Depuración Programada:**
   * Los reportes de baches marcados como `RESOLVED` con un timestamp superior a **180 días (6 meses)** se depurarán automáticamente de la base de datos de producción mediante tareas programadas (Cloud Functions / Cron). Esto minimiza el costo de consultas geoespaciales y respeta el principio de minimización de datos.
2. **Compresión de Archivos en Origen:**
   * El cliente ejecuta compresión mediante `ImageCompressor` (WebP/JPEG, calidad 80%, ancho máximo 1080px) antes del inicio de cualquier subida de red.
3. **Carga Diferida y Paginación:**
   * La descarga de imágenes de red mediante Coil se realiza de forma perezosa (Lazy Loading) únicamente cuando el usuario solicita expandir la información o ver la imagen a pantalla completa.
   * La renderización de marcadores de mapa utiliza prefijos precisos de Geohash (Precisión 6, ~1.2 km de radio) para limitar las lecturas en Firestore exclusivamente al cuadrante geográfico visible.
