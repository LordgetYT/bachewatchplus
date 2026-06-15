# Plan de Implementación de Arquitectura y Backend: "BacheWatch"

Este documento define la arquitectura técnica detallada y el plan de implementación del backend y cliente para **BacheWatch**, alineado con las directrices de ingeniería establecidas en [prompt_maestro.md](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/docs/prompt_maestro.md) y los lineamientos de frontend descritos en [BacheWatch_Frontend_Guidelines.md](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/docs/BacheWatch_Frontend_Guidelines.md).

---

## 1. Recopilación de Información y Contexto
- **Problema:** El deterioro constante de las vialidades urbanas genera daños a vehículos y riesgos de seguridad. Los canales de reporte actuales están dispersos (llamadas, formularios), lo que impide un seguimiento eficiente y una localización precisa.
- **Solución Propuesta:** Una aplicación móvil nativa (Android/Kotlin) de ciencia ciudadana que permita reportar baches de forma ágil, adjuntando evidencia visual (fotografía) y geolocalización automática o manual, creando un mapa público de incidencias.

---

## 2. Análisis del Sistema y Requerimientos

### 2.1 Requerimientos Funcionales (RF)
- **RF01 - Captura de Ubicación:**
  - *Flujo Automático (Por defecto):* Obtener automáticamente las coordenadas GPS (latitud y longitud) del dispositivo al momento de iniciar un reporte.
  - *Flujo Manual por Mapa (Secundario):* Permitir al usuario arrastrar y soltar un pin en el mapa para especificar la ubicación exacta del bache. Disponible tanto Online como Offline.
  - *Flujo Manual por Dirección (Secundario):* Permitir al usuario escribir una dirección de texto, la cual será traducida a coordenadas utilizando el servicio de geocodificación.
- **RF02 - Evidencia Fotográfica:** Capturar una fotografía utilizando la cámara del dispositivo y adjuntarla al reporte.
- **RF03 - Generación de Reportes:** Consolidar en un reporte la ubicación (latitud, longitud, geohash), la fotografía, la fecha/hora y, opcionalmente, una breve descripción o nivel de severidad.
- **RF04 - Visualización en Mapa:** Integrar un mapa interactivo (Google Maps) que muestre marcadores con la ubicación de todos los baches reportados en la zona consultada.
- **RF05 - Consulta de Detalles:** Al presionar un marcador, cargar de forma asíncrona la fotografía y la información detallada del reporte de bache.
- **RF06 - Modo Fuera de Línea (Offline Cache):** Permitir realizar reportes de baches sin conexión a Internet. La aplicación almacenará el reporte localmente y lo sincronizará de forma automática cuando se restablezca la conectividad.

### 2.2 Requerimientos No Funcionales (RNF)
- **RNF01 - Plataforma Base:** Aplicación móvil nativa desarrollada en Android usando **Kotlin** y **Jetpack Compose**.
- **RNF02 - Usabilidad:** Interfaz intuitiva y optimizada para dispositivos móviles (Mobile-First) que permita reportar un bache con un flujo simple.
- **RNF03 - Rendimiento y Optimización:** Compresión de imágenes en el cliente (formato WebP/JPEG, max 1080p, 80% calidad) antes de subir al servidor para minimizar el consumo de datos y almacenamiento.
- **RNF04 - Escalabilidad y Alta Disponibilidad:** Infraestructura en la nube autoadministrada mediante Firebase (Firestore, Cloud Storage y Authentication).
- **RNF05 - Permisos en Tiempo de Ejecución:** Gestión segura y reactiva de permisos de localización y cámara bajo estándares modernos de Android.

---

## 3. Diseño y Justificación de la Arquitectura

Para evitar el acoplamiento y asegurar la mantenibilidad del código a largo plazo, implementaremos **Clean Architecture** estructurada en capas con el patrón de presentación **MVVM**.

### 3.1 Arquitectura del Cliente (Android/Kotlin)

El flujo de dependencias se dirige estrictamente hacia adentro (Domain no tiene dependencias de librerías externas ni de Android):

1. **Presentation Layer (Compose + ViewModels):**
   - Consume los estados expuestos por los ViewModels.
   - Los ViewModels interactúan directamente con los Casos de Uso (`UseCases`).
   - Sigue los lineamientos de UI (colores, tipografía y accesibilidad) de `BacheWatch_Frontend_Guidelines.md`.
2. **Domain Layer (Kotlin Puro):**
   - Contiene los modelos de negocio (`PotholeReport`), enums de estado (`PotholeStatus`) e interfaces de repositorios.
   - Contiene los Casos de Uso independientes (`CreateReportUseCase`, `FetchReportsUseCase`, `ResolveAddressUseCase`) que albergan la lógica de negocio y validación.
3. **Data Layer (Android + Frameworks):**
   - Implementa las interfaces de los repositorios definidos en la capa Domain.
   - Accede a Firebase Firestore, Firebase Storage y a los servicios de geolocalización.
   - Controla la persistencia remota (Firebase) y la persistencia local (**Room Database**).
   - Gestiona la sincronización en segundo plano con **WorkManager**.

### 3.2 Estructura de Paquetes en el Proyecto (`com.pecheverriam.bachewatch`)

```
com.pecheverriam.bachewatch/
│
├── core/                        # Utilidades compartidas y configuraciones transversales
│   ├── utils/
│   │   ├── GeohashUtils.kt      # Conversión de coordenadas GPS a Geohash
│   │   ├── ImageCompressor.kt   # Reducción de resolución y peso de fotografías
│   │   └── LocationUtils.kt     # Utilidad de geocodificación mediante Android Geocoder
│   └── network/
│       └── NetworkResult.kt     # Wrapper genérico para respuestas de red/BD
│
├── di/                          # Inyección de dependencias (Hilt Modules)
│   ├── AppModule.kt             # Inyección de Room Database, Firebase Services y WorkManager
│   └── RepositoryModule.kt      # Vinculación de interfaces de dominio con implementaciones de datos
│
├── domain/                      # Capa de dominio (Lógica empresarial pura)
│   ├── model/
│   │   ├── PotholeReport.kt     # Representación del reporte de bache
│   │   └── PotholeStatus.kt     # Enum de estados (REPORTED, IN_REVIEW, RESOLVED)
│   ├── repository/
│   │   ├── ReportRepository.kt  # Interfaz del repositorio de reportes
│   │   └── AuthRepository.kt    # Interfaz del repositorio de autenticación
│   └── usecase/
│       ├── CreateReportUseCase.kt
│       ├── FetchReportsUseCase.kt
│       ├── ResolveAddressUseCase.kt # Lógica para transformar dirección de texto a coordenadas
│       └── AuthenticateAnonymouslyUseCase.kt
│
├── data/                        # Capa de datos (Implementación física y comunicación)
│   ├── model/
│   │   ├── FirestoreReport.kt   # Entidad de transferencia de datos para Firebase
│   │   └── LocalReportEntity.kt # Entidad de datos para almacenamiento en SQLite (Room)
│   ├── database/
│   │   ├── AppDatabase.kt       # Clase base de la base de datos de Room
│   │   └── ReportDao.kt         # Interfaz de acceso a datos de Room
│   ├── repository/
│   │   ├── ReportRepositoryImpl.kt
│   │   └── AuthRepositoryImpl.kt
│   └── datasource/
│       ├── FirestoreRemoteDataSource.kt
│       ├── StorageRemoteDataSource.kt
│       └── ReportLocalDataSource.kt
│
├── worker/                      # Tareas en segundo plano (Sincronización)
│   └── SyncReportsWorker.kt     # Tareas automáticas de sincronización de reportes locales a Firebase
│
└── presentation/                # Capa de presentación (UI e Interacción con el usuario)
    ├── theme/                   # Configuración del tema visual (BacheWatchTheme)
    ├── map/                     # Pantalla del mapa interactivo y drag-and-drop de pines
    │   ├── MapScreen.kt
    │   └── MapViewModel.kt
    ├── report/                  # Pantalla de creación de reportes (GPS/Dirección manual)
    │   ├── CreateReportScreen.kt
    │   └── CreateReportViewModel.kt
    └── component/               # Componentes UI comunes reutilizables
```

---

## 4. Diseño del Backend y Base de Datos (Firebase & Room)

### 4.1 Firebase Firestore (Remoto)
La colección principal será `reports`. Los documentos tendrán la siguiente estructura:

- **Estructura del Documento `reports/{reportId}`:**
  - `id`: `String`
  - `latitude`: `Double`
  - `longitude`: `Double`
  - `geohash`: `String` *(Utilizado para consultas geoespaciales por cercanía)*
  - `imageUrl`: `String` *(URL de descarga de la foto almacenada en Storage)*
  - `description`: `String` *(Max 200 caracteres, sanitizada y opcional)*
  - `status`: `String` *(Valores: `REPORTED`, `IN_REVIEW`, `RESOLVED`)*
  - `severity`: `String` *(Valores: `LOW`, `MEDIUM`, `HIGH`)*
  - `timestamp`: `Timestamp` *(Fecha y hora de creación)*
  - `reporterId`: `String` *(UID del usuario que creó el reporte)*

- **Índices Compuestos de Firestore:**
  - `geohash` (Ascendente) + `status` (Ascendente) + `timestamp` (Descendente)
  - `status` (Ascendente) + `timestamp` (Descendente)

- **Política de Retención de Datos:**
  - Los reportes cuyo estado pase a `RESOLVED` y tengan una antigüedad superior a **6 meses** (180 días) serán eliminados automáticamente de Firestore. Esto se ejecutará de forma programada periódicamente en el backend (Cloud Functions o tareas programadas) para garantizar la minimización de datos y evitar costos de almacenamiento excesivos.

### 4.2 Room Database (Local)
Para dar soporte al requerimiento de almacenamiento local (Offline Cache), se diseña la tabla `potholes_table` mapeada a la entidad `LocalReportEntity`:

- **Campos en Base de Datos Local:**
  - `id`: `String` (Llave primaria)
  - `latitude`: `Double`
  - `longitude`: `Double`
  - `localImagePath`: `String` (Ruta local al archivo de imagen comprimido en el almacenamiento del dispositivo)
  - `imageUrl`: `String?` (Enlace de Firebase Storage, nulo hasta ser sincronizado)
  - `description`: `String`
  - `status`: `String`
  - `severity`: `String`
  - `timestamp`: `Long`
  - `isSynced`: `Boolean` (Bandera para identificar si el reporte ya se sincronizó con el servidor o está en cola)

### 4.3 Firebase Cloud Storage
Las imágenes capturadas por la cámara se almacenarán en la ruta:
`reports/{reporterId}/{reportId}.jpg`

### 4.4 Firebase Authentication
Implementación de **Anonymous Authentication** por defecto al iniciar la aplicación. Esto asegura que cada reporte enviado esté asociado a un identificador único de sesión, permitiendo rastrear el origen de las peticiones sin requerir formularios complejos del usuario, mitigando ataques de denegación de servicio (DoS) o spam.

---

## 5. Estrategia de Seguridad y Reglas de Firebase

### 5.1 Reglas de Seguridad en Firestore
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /reports/{reportId} {
      // Cualquier usuario autenticado (incluido anónimo) puede leer reportes
      allow read: if request.auth != null;
      // Solo el creador puede escribir el reporte original
      allow create: if request.auth != null 
                    && request.resource.data.reporterId == request.auth.uid
                    && request.resource.data.description.size() <= 200;
      // Actualizaciones permitidas para personal administrativo, o bajo lógica restringida
      allow update, delete: if false; // Por definir para el módulo de administración
    }
  }
}
```

### 5.2 Reglas de Seguridad en Cloud Storage
```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /reports/{userId}/{reportId} {
      // El usuario autenticado solo puede escribir en su propia carpeta
      allow write: if request.auth != null 
                    && request.auth.uid == userId
                    && request.resource.size < 5 * 1024 * 1024 // Limitar a 5MB
                    && request.resource.contentType.matches('image/.*'); // Solo imágenes
      allow read: if request.auth != null;
    }
  }
}
```

---

## 6. Rendimiento y Sincronización

1. **Optimización de Lecturas en el Mapa:**
   - La pantalla del mapa utilizará consultas basadas en Geohashes para descargar exclusivamente reportes dentro del radio visualizado por el usuario, evitando descargar toda la base de datos (evitando *full table scans* y sobrecostos en lecturas de Firestore).
   - Implementación de paginación real mediante cursores de Firestore (`startAfter()`) para consultas de listados de reportes.
2. **Sincronización en Segundo Plano:**
   - Si no hay conexión de red, el reporte y la ruta local de la imagen se guardan en Room con `isSynced = false`.
   - **WorkManager** programará `SyncReportsWorker` con la restricción `NetworkType.CONNECTED` y políticas de reintento exponencial. Al detectar conexión, el Worker sube la imagen a Storage, obtiene la URL de descarga, guarda el reporte en Firestore y finalmente actualiza la base de datos local con `isSynced = true` e `imageUrl` obtenida.
3. **Optimización del Payload:**
   - Reducción activa del tamaño de la imagen en el cliente antes de la transmisión a través de `ImageCompressor`.
   - Descarga diferida (lazy loading) de imágenes asociadas a marcadores. La imagen solo se consulta si el usuario pulsa en el pin o marcador del mapa.

---

## 7. Plan de Verificación y QA

### 7.1 Pruebas Unitarias (JUnit)
- **domain.usecase.CreateReportUseCaseTest:** Validar que la lógica de negocio aborte la subida si los datos obligatorios (coordenadas, foto) son inválidos o nulos (Fail Fast). Validar almacenamiento en Room local cuando no hay conexión.
- **domain.usecase.ResolveAddressUseCaseTest:** Validar el comportamiento ante direcciones vacías o no resueltas mediante Geocoder simulado.
- **core.utils.GeohashUtilsTest:** Validar la precisión del algoritmo de geohashing dada una serie de coordenadas conocidas.

### 7.2 Pruebas de Integración y Mocks (MockK)
- **data.repository.ReportRepositoryImplTest:** Verificar el correcto flujo de llamadas a las APIs de Firestore y Storage, y comprobar que los fallos de red se capturen y mapeen en la capa de datos a través del wrapper `NetworkResult` sin provocar cierres inesperados (crashes).
- **data.database.ReportDaoTest (AndroidTest):** Comprobar transacciones SQL en base de datos local y estado de la cola de sincronización.

### 7.3 Pruebas Manuales
- **Simulación de Geolocalización y Pin Arrastrable:** Probar la manipulación del pin en el mapa para colocarlo en cualquier punto de la calle (tanto en modo online como offline), verificando la actualización en tiempo real de las coordenadas latitud/longitud en la UI.
- **Búsqueda Manual por Dirección:** Escribir direcciones válidas e inválidas (en modo online) y verificar cómo el mapa reacciona y se posiciona a través de la geocodificación.
- **Comportamiento Offline:** Activar modo avión, rellenar y enviar reporte. Verificar que el reporte se registra y, al desactivar modo avión, comprobar la sincronización transparente en la consola de Firebase.