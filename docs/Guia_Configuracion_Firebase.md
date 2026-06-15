# Guía de Configuración de Firebase: "BacheWatch"

Este documento contiene los pasos detallados para configurar la consola de **Firebase** y conectar correctamente la aplicación Android de **BacheWatch**, incluyendo la configuración de bases de datos, almacenamiento de archivos, autenticación y reglas de seguridad.

---

## 1. Crear el Proyecto en Firebase

1. Ingresa a la consola de [Firebase Console](https://console.firebase.google.com/).
2. Haz clic en **Agregar proyecto** (o *Create a project*).
3. Introduce el nombre de tu proyecto (ej. `BacheWatch`) y presiona **Continuar**.
4. *(Opcional)* Habilita o deshabilita Google Analytics según tus preferencias, y haz clic en **Crear proyecto**.

---

## 2. Registrar la Aplicación Android

Una vez creado el proyecto en la consola de Firebase, debemos enlazar la app Android:

1. En la pantalla de bienvenida del proyecto en Firebase, haz clic en el icono de **Android** para agregar la plataforma.
2. Llena los datos solicitados:
   - **Nombre del paquete de Android:** Debe coincidir exactamente con el de la aplicación: 
     ```
     com.pecheverriam.bachewatch
     ```
   - **Apodo de la app (opcional):** `BacheWatch Android Client`.
   - **Certificado de firma de depuración SHA-1 (opcional):** Es muy recomendado agregarlo para la autenticación. Puedes obtenerlo ejecutando en la consola de tu proyecto:
     ```bash
     ./gradlew signingReport
     ```
     Copia el código **SHA-1** de la variante `debug` y pégalo en el formulario.
3. Haz clic en **Registrar app**.

---

## 3. Descargar y Colocar `google-services.json`

1. En el paso 2 de la consola de Firebase, descarga el archivo de configuración llamado **`google-services.json`**.
2. Abre el explorador de archivos y dirígete a la carpeta raíz de tu proyecto.
3. Coloca el archivo descargado dentro del módulo de la aplicación móvil en la ruta:
   [app/google-services.json](file:///d:/ESCUELA/Coso%20de%20Android%20studio/BacheWatch/app/google-services.json) *(reemplazando el archivo plantilla actual)*.

> [!WARNING]
> **Seguridad del archivo de configuración:**
> El archivo `google-services.json` contiene identificadores únicos del proyecto en Firebase. No expongas este archivo de forma pública en repositorios de Git si el proyecto se vuelve de código abierto.

---

## 4. Configurar Servicios en Firebase Console

Para que la aplicación funcione correctamente, debes activar los siguientes tres servicios en el panel izquierdo de Firebase Console:

### A. Firebase Authentication (Sesiones Anónimas)
1. En el menú izquierdo, navega a **Build > Authentication**.
2. Haz clic en **Comenzar** (*Get Started*).
3. En la pestaña **Método de inicio de sesión** (*Sign-in method*), selecciona el proveedor **Anónimo** (*Anonymous*).
4. Habilítalo y haz clic en **Guardar**.

---

### B. Cloud Firestore (Base de Datos NoSQL)
1. Navega a **Build > Firestore Database**.
2. Haz clic en **Crear base de datos**.
3. Selecciona la ubicación de tu servidor de base de datos (se sugiere una cercana a tu ubicación geográfica, ej. `nam5 (us-central)`).
4. Elige **Iniciar en modo de prueba** (esto habilitará lecturas y escrituras temporales por 30 días para desarrollo rápido) o **Iniciar en modo de producción**.
5. Ve a la pestaña **Reglas** (*Rules*) en la parte superior y pega las siguientes reglas de seguridad de BacheWatch:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /reports/{reportId} {
      // Cualquier usuario autenticado (incluido anónimo) puede leer los reportes
      allow read: if request.auth != null;
      
      // Solo el creador del reporte puede registrar el documento original
      // Se valida que la descripción sea menor o igual a 200 caracteres
      allow create: if request.auth != null 
                    && request.resource.data.reporterId == request.auth.uid
                    && request.resource.data.description.size() <= 200;
                    
      // Las modificaciones y eliminaciones están deshabilitadas para clientes comunes
      allow update, delete: if false; 
    }
  }
}
```
6. Haz clic en **Publicar** (*Publish*).

---

### C. Cloud Storage (Almacenamiento de Fotos)
1. Navega a **Build > Storage**.
2. Haz clic en **Comenzar** (*Get Started*).
3. Selecciona las configuraciones por defecto y presiona **Listo**.
4. Ve a la pestaña **Reglas** (*Rules*) en la parte superior de la consola de Storage y pega las siguientes reglas restrictivas:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /reports/{userId}/{reportId} {
      // El usuario autenticado solo puede subir archivos a su propia carpeta personal
      // Se limita el tamaño máximo a 5MB por fotografía y se valida que sea formato imagen
      allow write: if request.auth != null 
                    && request.auth.uid == userId
                    && request.resource.size < 5 * 1024 * 1024 
                    && request.resource.contentType.matches('image/.*');
                    
      // Cualquier usuario con sesión activa puede leer las imágenes de evidencias
      allow read: if request.auth != null;
    }
  }
}
```
5. Haz clic en **Publicar** (*Publish*).

---

## 5. Pruebas de Funcionamiento

Una vez configurado Firebase:
1. Abre tu proyecto en **Android Studio**.
2. Asegúrate de conectar tu emulador o dispositivo físico a Internet.
3. Ejecuta la aplicación.
4. Al abrir, la app solicitará silenciosamente una sesión anónima en segundo plano. Puedes ir a la consola de Firebase en **Authentication > Users** y comprobar que se ha registrado una nueva sesión del tipo *Anonymous*.
5. Crea un reporte subiendo una imagen y completando la descripción.
6. Verifica en **Firestore Database** que se ha creado la colección `reports` con los metadatos y el Geohash, y en **Storage** que la imagen comprimida se ha cargado en la carpeta `reports/{userId}/`.
