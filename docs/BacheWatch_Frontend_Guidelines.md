# BacheWatch - Guía de Desarrollo Frontend (Jetpack Compose)

Este documento establece los estándares de diseño, arquitectura de interfaz de usuario y optimización de rendimiento para el frontend nativo de **BacheWatch** desarrollado con **Jetpack Compose** y **Kotlin**, de acuerdo con las directrices de calidad técnica descritas en [prompt_maestro.md](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/docs/prompt_maestro.md).

---

## 1. Visión General
El frontend de BacheWatch debe ser moderno, fluido y responsivo (Mobile-First). Dado que el usuario interactuará con la aplicación en la calle para reportar baches, el diseño debe priorizar la simplicidad extrema (flujos de menos de 3 clics), el contraste visual alto a pleno sol y áreas de interacción táctil amplias.

---

## 2. Sistema de Colores (Material 3 ColorScheme)

Los colores definidos en la identidad de marca deben implementarse estrictamente utilizando la clase `Color` de Jetpack Compose en [Color.kt](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/app/src/main/java/com/pecheverriam/bachewatch/ui/theme/Color.kt) y configurarse en el `ColorScheme` correspondiente en [Theme.kt](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/app/src/main/java/com/pecheverriam/bachewatch/ui/theme/Theme.kt):

| Variable Kotlin | Color Equivalente | Hexadecimal | Uso Principal |
| :--- | :--- | :--- | :--- |
| `MoradoPrimario` | Primario Light / Secundario Dark | `#6A1B9A` | Barra superior (AppBar), botones principales (CTAs), marcadores y logotipos. |
| `MoradoClaro` | Secundario Light / Primario Dark | `#CE93D8` | Fondos de tarjetas, estados de carga y bordes de cajas. |
| `AmarilloAcento` | Terciario Light & Dark | `#FFC107` | Insignias de severidad media, alertas visuales y botones secundarios. |
| `CremaFondo` | Background Light | `#FFFBE1` | Color de fondo principal para reducir fatiga visual y evitar blanco puro. |
| `BlancoSuperficie` | Surface Light | `#FFFFFF` | Tarjetas (Cards), menús contextuales y diálogos. |
| `TextoOscuro` | OnBackground / Background Dark | `#333333` | Lectura general y títulos principales. |

### Configuración del Tema
Para preservar la consistencia visual y de marca, se ha desactivado el uso de colores dinámicos (`dynamicColor = false` por defecto en `BacheWatchTheme`), asegurando que la paleta seleccionada se aplique en todas las versiones de Android (12+).

---

## 3. Tipografía y Jerarquía Visual

Utilizaremos la biblioteca de fuentes de Google en Compose (`androidx.compose.ui.text.googlefonts`) o recursos TTF locales para implementar **Poppins** (fuente geométrica y amigable):

- **Títulos (`Heading`):** Peso `Bold` (700) o `SemiBold` (600). Color `MoradoPrimario` o `TextoOscuro`.
- **Cuerpo de texto (`Body`):** Peso `Regular` (400) o `Medium` (500). Color `TextoOscuro` para asegurar legibilidad.
- **Acciones (`Button` / `Label`):** Peso `SemiBold` (600), utilizando espaciado de letras claro y mayúsculas en botones de acción.

---

## 4. Diseño Responsivo y Reglas de Maquetación

Al desarrollar pantallas con Compose, debemos diseñar pensando en diferentes pantallas físicas de teléfonos y tabletas:

1. **Estructura Base (`Scaffold`):**
   - Todas las pantallas principales deben usar `Scaffold` para manejar de manera nativa los componentes como la barra de navegación superior, inferior, botones flotantes y los márgenes seguros (`WindowInsets` de barra de estado y navegación del sistema).
2. **Dimensionamiento y Proporción:**
   - Evitar dimensiones fijas (`dp`) para layouts principales. Utilizar modificadores de peso (`Modifier.weight()`) y restricciones relativas en `Row` y `Column` para que los elementos se escalen adecuadamente.
   - En casos de layouts complejos adaptables, emplear `BoxWithConstraints` para evaluar el ancho disponible y renderizar layouts alternativos (ej: cuadrícula de dos columnas en tablets o lista simple en móviles).
3. **Áreas Táctiles (Touch Targets):**
   - Siguiendo los principios de usabilidad móvil y accesibilidad, todos los elementos interactivos (botones, pines de mapa, iconos clickeables) deben tener un tamaño de toque mínimo de **`48.dp x 48.dp`**.
   - Utilizar el modificador `Modifier.minimumInteractiveComponentSize()` o aplicar padding interno a iconos pequeños para cumplir con esta regla.

---

## 5. Buenas Prácticas y Optimización de Rendimiento en Compose

Para cumplir con la directiva de alta escalabilidad de [prompt_maestro.md](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/docs/prompt_maestro.md) (evitando lentitud o lags), se deben seguir estas reglas de rendimiento en Jetpack Compose:

1. **State Hoisting (Elevación de Estado):**
   - Los componentes visuales (Composables de UI) deben ser en su mayoría **stateless** (sin estado propio). Deben recibir los datos que muestran como parámetros y propagar los eventos hacia arriba mediante lambdas (callbacks) a los ViewModels correspondientes.
2. **Optimización de Recomposición:**
   - Evitar realizar operaciones costosas de computación o parseo de datos directamente dentro de una función `@Composable`. Usar `remember` para caching local o delegar la preparación de datos al ViewModel.
   - Para flujos o estados que cambian con mucha frecuencia (como el desplazamiento de una lista o posición del mapa), envolver los cálculos en `derivedStateOf` para evitar recomposiciones innecesarias de la UI en cada frame.
3. **Listas Eficientes (Lazy Layouts):**
   - Al mostrar listas de reportes o marcadores en `LazyColumn` o `LazyRow`, es obligatorio proveer una clave única y estable (`key`) en el elemento:
     ```kotlin
     LazyColumn {
         items(
             items = reportsList,
             key = { report -> report.id } // Llave estable
         ) { report ->
             ReportCard(report = report)
         }
     }
     ```
     Esto evita recomponer la lista completa cuando solo cambia o se agrega un elemento.

---

## 6. Accesibilidad (a11y) y Optimización de Recursos

1. **Descripciones de Contenido (`contentDescription`):**
   - Todas las imágenes (`Image`), iconos (`Icon`) y botones con gráficos deben incluir una descripción descriptiva y localizada para lectores de pantalla (TalkBack).
   - Si un elemento es puramente decorativo, pasar explícitamente `contentDescription = null`.
2. **Radio de Contraste (WCAG AA):**
   - Asegurar que la combinación de colores de fondo y texto mantenga un contraste de al menos 4.5:1. Por ejemplo, evitar texto crema sobre fondo amarillo, prefiriendo texto morado oscuro o negro sobre fondos claros.
3. **Uso de Vectores (Vector Drawables):**
   - Todos los iconos e ilustraciones simples de la aplicación deben estar en formato Vectorial XML (`res/drawable`) en lugar de formatos rasterizados (PNG/JPG). Esto garantiza escalabilidad perfecta sin pixelación y reduce el peso de descarga del APK.
4. **Carga Diferida de Red (Lazy Image Loading):**
   - Usar la librería Coil (`AsyncImage`) para la carga de fotos desde Firebase Storage.
   - Es obligatorio proveer placeholders visuales sencillos (ej. una caja con un color de la paleta) y animaciones de carga mientras la imagen es descargada, manejando estados de error de forma no intrusiva.
