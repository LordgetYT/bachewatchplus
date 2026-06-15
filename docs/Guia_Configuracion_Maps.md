# Guía de Configuración: Google Maps SDK para Android

Esta guía detalla los pasos necesarios para obtener una clave de API (API Key) de Google Maps e integrarla de forma segura en **BacheWatch**.

---

## Paso 1: Crear un proyecto en Google Cloud Console

1. Ingresa a [Google Cloud Console](https://console.cloud.google.com/).
2. Inicia sesión con tu cuenta de Google.
3. En la barra superior, haz clic en el selector de proyectos y selecciona **Crear proyecto** (New Project).
4. Dale un nombre identificable (ej. `BacheWatch`) y haz clic en **Crear**.

---

## Paso 2: Habilitar el SDK de Google Maps para Android

1. Con tu proyecto seleccionado, abre el menú lateral izquierdo y ve a **API y servicios** (APIs & Services) > **Biblioteca** (Library).
2. En la barra de búsqueda, escribe **Maps SDK for Android**.
3. Selecciona **Maps SDK for Android** en los resultados de búsqueda.
4. Haz clic en el botón **Habilitar** (Enable).

---

## Paso 3: Generar la Clave de API (API Key)

1. En el menú lateral de **API y servicios**, ve a la sección **Credenciales** (Credentials).
2. Haz clic en el botón superior **+ Crear credenciales** (+ Create Credentials) y selecciona **Clave de API** (API Key).
3. Se generará una clave de API en una ventana emergente. Cópiala y guárdala temporalmente.

---

## Paso 4: (Opcional pero Recomendado) Restringir la API Key

Para evitar que otras personas utilicen tu API Key en otros proyectos, es una buena práctica restringirla para que solo funcione en tu aplicación:

1. En la lista de credenciales, haz clic en el icono de lápiz (Editar) al lado de la API Key que acabas de crear.
2. En **Restricciones de aplicaciones** (Application restrictions), selecciona **Aplicaciones de Android** (Android apps).
3. Haz clic en **Agregar** (Add).
4. Introduce los siguientes datos:
   - **Nombre del paquete:** `com.pecheverriam.bachewatch`
   - **Huella digital SHA-1:** Necesitas la huella de tu firma de desarrollo (Debug keystore).
     - *Cómo obtener el SHA-1 de Debug en Android Studio:*
       1. Abre la terminal en Android Studio o tu sistema operativo.
       2. Ejecuta el comando según tu sistema:
          - **Windows:** 
            ```bash
            keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
            ```
          - **macOS / Linux:**
            ```bash
            keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
            ```
       3. Copia el valor etiquetado como `SHA1` (ej. `45:B5:E9...`) y pégalo en la consola de Google Cloud.
5. En **Restricciones de API** (API restrictions), puedes restringir la clave para que solo llame a **Maps SDK for Android**.
6. Haz clic en **Guardar** (Save).

---

## Paso 5: Integrar la API Key en el Proyecto

Abre el archivo [AndroidManifest.xml](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/app/src/main/AndroidManifest.xml) en tu proyecto de Android Studio y busca el bloque `<meta-data>` bajo el tag `<application>`:

```xml
<!-- Google Maps API Key -->
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="TU_API_KEY_AQUÍ" />
```

Reemplaza `TU_API_KEY_AQUÍ` con la clave de API generada en el **Paso 3**.

---

## Solución de Problemas (FAQ)

### 1. ¿Por qué el mapa se sigue mostrando en blanco después de configurar la clave?
- **Tiempo de propagación:** Google Cloud puede tardar hasta 5 minutos en activar la clave tras habilitar la API.
- **API no habilitada:** Asegúrate de que **Maps SDK for Android** esté habilitado en el proyecto correcto de Google Cloud Console.
- **Clave incorrecta:** Verifica que no haya espacios en blanco alrededor de la clave en el `AndroidManifest.xml`.
- **Facturación no activa:** Google Cloud requiere una cuenta de facturación vinculada al proyecto para usar Maps SDK (aunque el uso de desarrollo suele estar cubierto por la cuota gratuita mensual de $200 USD).
