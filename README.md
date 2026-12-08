# AlbaLab Mobile

Aplicación Android desarrollada en **Kotlin y Jetpack Compose** como propuesta digital para **AlbaLab**, en el contexto de la asignatura **Desarrollo de Aplicaciones Móviles (DSY1105)**.

El proyecto integra catálogo de productos, carrito de compras, autenticación, administración, donaciones, colaboradores, solicitudes de contacto y pagos mediante **Webpay Plus**, utilizando una arquitectura **MVVM**, persistencia local **Room**, consumo de APIs externas mediante **Retrofit** y un backend propio de **microservicios Spring Boot**.

> **Alcance:** proyecto académico. Los pagos y servicios remotos requieren un backend disponible y configurado; la integración de Webpay debe utilizarse con el entorno autorizado de pruebas.

## Integrantes

- **Matias Acevedo**
- **Felipe Marchant**

## Repositorio

- **Aplicación Android:** <https://github.com/Matiiki/AlbaLab-Mobile>
- **Backend:** [repositorio albalab-backend](https://github.com/FelMar135/albalab-backend).

## Tecnologías

| Componente | Tecnologías |
| --- | --- |
| Aplicación móvil | Kotlin, Android Studio, Jetpack Compose, Material 3 |
| Arquitectura | MVVM, ViewModel, Repository, StateFlow, corrutinas |
| Red | Retrofit, OkHttp, Gson, HTTP/REST, JSON |
| Datos locales | Room (SQLite) |
| Backend | Java, Spring Boot, Spring Cloud Gateway, Spring Data JPA, MySQL |
| Seguridad y recursos nativos | Autenticación con token JWT, BiometricPrompt, cámara y FileProvider |
| Pagos | Webpay Plus mediante `webpay-service` |
| Pruebas | JUnit y pruebas de ViewModel en Android; JUnit/Mockito y pruebas de controladores y servicios en backend |
| Colaboración | Git, GitHub y Trello |

## Funcionalidades de la aplicación

### Catálogo, carrito y compras

- Consulta y visualización de productos provenientes del backend.
- Carrito con incremento y disminución de cantidades, eliminación de productos y cálculo de subtotales y total.
- Resumen de compra con datos del comprador y consulta de cotización aproximada en USD mediante una API externa.
- Inicio del pago mediante Webpay, confirmación del resultado desde el backend y pantalla de confirmación cuando corresponde.
- Historial de compras asociado al usuario mediante `historial-service`, con apoyo de persistencia local Room.
- Estados de carga, mensajes de error y animaciones de interfaz.

**Flujo de compra:** `Productos → Carrito → Resumen de compra → Webpay → Confirmación`.

> La aplicación **no considera aprobado un pago solo por el retorno del navegador**: `WebpayViewModel` solicita la confirmación al backend y evalúa el estado del pago.

### Donaciones y colaboradores

- Formulario de donación con validaciones, monto, nombre, fecha y opción de anonimato.
- Captura opcional de fotografía y confirmación biométrica cuando corresponde.
- Flujo de pago de donaciones por Webpay; el registro remoto de la colaboración se coordina tras una confirmación de pago aprobada.
- Consulta de colaboraciones del usuario autenticado y listado público de colaboradores desde el backend.
- Persistencia local Room para los registros definidos en el proyecto.

### Contacto

- Formulario con nombre, motivo, cantidad de participantes, fecha, lugar, aceptación de términos y opción de seguimiento.
- Validaciones en ViewModel.
- Almacenamiento local mediante Room.

### Autenticación y perfil

- Registro e inicio de sesión de usuarios mediante el backend.
- Edición del nombre visible desde **Perfil → Editar perfil** y cierre de sesión.
- Recuperación de contraseña con un código de ocho dígitos enviado por correo, válido por 15 minutos y de un solo uso. Tras cinco intentos incorrectos, hay que esperar a que venza el código antes de pedir otro. Configurar SMTP en `usuario-service` para probarla.
- Al registrarse o recuperar el acceso, la contraseña nueva requiere un mínimo de ocho caracteres, con al menos una letra y un número.
- Roles `USER` (usuario), `CATALOGO` (gestión de productos), `SOPORTE` (consulta de cuentas) y `ADMIN` (administración). Desde **Administración → Gestionar roles de usuarios** se asigna el rol de una cuenta registrada. La cuenta debe volver a iniciar sesión para recibir el JWT con el rol actualizado.
- Las cuentas de Catálogo y Soporte encuentran su función adicional en **Perfil**.
- Gestión de estados de sesión y respuesta ante errores de autenticación.

### Administración

- Acceso de administración mediante autenticación específica.
- Panel administrativo con **CRUD de productos**: crear, consultar, actualizar y eliminar.
- Gestión de administradores mediante endpoints del servicio de administración.
- Secciones para administrar contenido de la aplicación.

### Recursos visuales y nativos

- Navegación entre pantallas con animaciones Compose.
- Cámara del dispositivo, permisos en tiempo de ejecución y `FileProvider`.
- Biometría mediante `BiometricPrompt`, cuando el dispositivo y el flujo lo permiten.

## Arquitectura

La aplicación utiliza la separación de responsabilidades **MVVM**.

```text
UI / Jetpack Compose (Screen)
          ↓ eventos y estado
ViewModel
          ↓ operaciones
Repository / cliente Retrofit / DAO
          ├── API externa (Retrofit)
          ├── API Gateway → microservicios Spring Boot → MySQL
          └── Room (SQLite local)
```

**Carpetas del proyecto:**

| Ruta | Contenido |
| --- | --- |
| `app/src/main/` | Código y recursos de la aplicación Android |
| `app/src/test/` | Pruebas unitarias; sus paquetes reflejan los del código probado |
| `app/src/androidTest/` | Pruebas que requieren dispositivo o emulador |
| `app/release/` | APK firmado conservado para la entrega |
| `docs/evidencias/` | Capturas y evidencias de la evaluación |
| `gradle/` | Wrapper y catálogo de versiones de dependencias |

**Paquetes principales** bajo `app/src/main/java/com/example/albalab/`:

| Ruta | Responsabilidad |
| --- | --- |
| `MainActivity.kt` | Punto de entrada Android |
| `core/camera/` | Creación de URI para la cámara y FileProvider |
| `data/local/` | Base de datos Room, DAO, entidades y relaciones |
| `data/remote/` | Interfaces Retrofit, clientes HTTP y manejo de errores |
| `data/remote/dto/` | Solicitudes y respuestas específicas de las APIs |
| `data/repository/` | Acceso a datos locales y remotos |
| `model/` | Modelos de la aplicación, formularios y modelos compartidos |
| `ui/App.kt` | Navegación y composición principal |
| `ui/components/` | Componentes visuales reutilizables |
| `ui/screens/` | Pantallas agrupadas por función |
| `ui/theme/` | Colores, tipografía y tema |
| `ui/viewmodel/` | Estado y lógica de presentación |

**Grupos de pantallas** dentro de `ui/screens/`:

| Carpeta | Pantallas |
| --- | --- |
| `admin/` | Acceso, panel, productos y contenido de administración |
| `auth/` | Inicio de sesión y registro |
| `compra/` | Carrito, resumen y confirmación de compra |
| `contacto/` | Formulario de contacto |
| `donaciones/` | Donaciones, confirmación y colaboradores |
| `inicio/` | Inicio y nosotros |
| `pagos/` | Webpay |
| `perfil/` | Perfil del usuario |
| `productos/` | Catálogo de productos |

Para agregar código, utiliza el paquete que corresponda a su carpeta y coloca las pruebas en la misma estructura bajo `app/src/test/java/`. Los modelos compartidos `ProductoModel`, `ProductoRequest` y `Usuario` permanecen en `model/` porque se utilizan tanto en la aplicación como en los contratos de red.

Gradle escribe sus archivos generados en `build/` y `app/build/`. El APK firmado de entrega queda en `app/release/`.

## Persistencia local y remota

La base de datos local Room se denomina `albalab_database` y contiene entidades relacionadas con **colaboradores, donaciones, contactos y compras**. El proyecto incluye migraciones de esquema.

Los datos remotos de **usuarios, productos, administradores, colaboradores, transacciones e historial** se gestionan en el backend mediante Spring Data JPA y MySQL. No deben confundirse los datos locales de Room con las operaciones CRUD remotas.

## Backend de microservicios

El backend se distribuye en proyectos Spring Boot independientes:

| Servicio | Puerto predeterminado | Responsabilidad |
| --- | ---: | --- |
| `api-gateway` | `9090` | Entrada principal y enrutamiento de solicitudes |
| `usuario-service` | `9091` | Registro, login, usuarios y notificaciones |
| `admin-service` | `9092` | Autenticación y administración |
| `colaborador-service` | `9093` | Colaboraciones y listados públicos/privados |
| `webpay-service` | `9094` | Creación, confirmación, consulta y reembolso de pagos |
| `product-service` | `9095` | CRUD de productos |
| `historial-service` | `9096` | Registro y consulta del historial de compras |

Los servicios requieren su configuración correspondiente y, cuando aplica, bases de datos MySQL activas. Los puertos pueden cambiarse mediante variables de entorno.

### Endpoints principales

| Método | Ruta | Función |
| --- | --- | --- |
| `POST` | `/api/auth/registro` | Registrar usuario |
| `POST` | `/api/auth/login` | Autenticar usuario |
| `POST` | `/api/auth/recuperacion` | Solicitar código por correo |
| `POST` | `/api/auth/recuperacion/confirmar` | Cambiar contraseña con el código |
| `GET / PUT` | `/api/usuarios/me` | Consultar o editar el nombre del perfil propio |
| `GET` | `/api/usuarios` | Consultar cuentas (admin o soporte) |
| `PUT` | `/api/usuarios/{id}/rol` | Cambiar rol de una cuenta (admin) |
| `GET` | `/api/productos` | Consultar productos |
| `POST` | `/api/productos` | Crear producto (administración) |
| `PUT` | `/api/productos/{id}` | Modificar producto (administración) |
| `DELETE` | `/api/productos/{id}` | Eliminar producto (administración) |
| `POST` | `/api/admin/auth/login` | Inicio de sesión de administrador |
| `GET / POST / PUT / DELETE` | `/api/admin` y `/api/admin/{id}` | Gestión de administradores |
| `GET` | `/api/colaboradores/publicos` | Consultar colaboradores públicos |
| `GET` | `/api/colaboradores/mios` | Consultar colaboraciones propias |
| `POST` | `/api/colaboradores` | Registrar colaboración |
| `POST` | `/api/webpay/crear` | Crear transacción |
| `POST` | `/api/webpay/confirmar` | Confirmar transacción |
| `GET` | `/api/webpay/estado/{token}` | Consultar estado del pago |
| `POST` | `/api/webpay/reembolsar` | Solicitar reembolso desde el backend |
| `POST` | `/api/historial/compras` | Registrar compra |
| `GET` | `/api/historial/compras` | Consultar historial de compras |
| `POST` | `/api/usuarios/notificaciones/email` | Solicitar notificación por correo |

Las rutas pasan por el **Gateway `9090`** cuando se utilizan las interfaces estándar de la app. En el código revisado, el cliente de administración también define acceso directo a **`admin-service` en el puerto `9092`**. Algunas rutas requieren autenticación y autorización.

Los contratos completos, DTO y validaciones deben consultarse en las interfaces Retrofit y controladores del backend.

## Consumo de API externa con Retrofit

Además de los microservicios propios, la aplicación consume una API pública de **tipos de cambio**:

- **Proveedor:** ExchangeRate-API, endpoint público `open.er-api.com`.
- **Solicitud utilizada:** `GET https://open.er-api.com/v6/latest/CLP`.
- **Archivos:** `data/remote/ExchangeRateApi.kt`, `data/repository/MonedaRepository.kt` y `ui/viewmodel/ResumenCompraViewModel.kt`.
- **Uso visual:** mostrar una referencia aproximada del total de compra en dólares estadounidenses (USD).

El proyecto también incluye clientes para validación de correo/dominio y carga de imágenes; algunas integraciones son opcionales y requieren credenciales o configuración adicional. No es necesario activarlas para demostrar la API externa de cotización.

## Requisitos para ejecutar el proyecto

**Android:**

- Android Studio y Android SDK instalados.
- Emulador o teléfono Android (el proyecto define `minSdk = 24`).
- Conexión a Internet para APIs externas y servicios remotos.

**Backend:**

- JDK 21 o compatible con los proyectos Spring Boot.
- MySQL configurado y disponible.
- Variables de entorno y configuración de cada servicio revisadas.
- Maven Wrapper incluido en cada microservicio.

### 1. Clonar y abrir la aplicación

```powershell
git clone https://github.com/Matiiki/AlbaLab-Mobile.git
```

Abre la carpeta clonada en Android Studio, espera **Gradle Sync**, selecciona un dispositivo y ejecuta **Run**.

### 2. Iniciar el backend

Inicia **MySQL** en XAMPP y ejecuta desde la raíz del backend:

```powershell
.\start-all.bat
```

El lanzador inicia los siete servicios y comprueba que estén `UP`. El gateway expone su comprobación en [Actuator](http://localhost:9090/actuator/health). Para recuperación por correo, define la configuración SMTP antes de iniciar el servicio de usuarios, siguiendo el [README del backend](https://github.com/FelMar135/albalab-backend#6-iniciar-los-siete-servicios-en-windows).

### 3. Configurar la IP del backend en Android

Archivo: `app/src/main/java/com/example/albalab/data/remote/RetrofitClient.kt`.

La versión revisada utiliza una variable `HOST` con una IP local. Ajustarla al entorno:

```kotlin
// Ejemplo: emulador Android Studio con backend en el mismo PC
private const val HOST = "10.0.2.2"

const val BASE_URL = "http://$HOST:9090/"
const val ADMIN_BASE_URL = "http://$HOST:9092/"
```

En un **teléfono físico**, utiliza la IPv4 accesible del computador donde corre el backend y verifica que ambos dispositivos estén en la misma red y los puertos no estén bloqueados por el firewall.

Para una prueba de desarrollo en un teléfono físico por USB, puedes usar `HOST = "127.0.0.1"` y reenviar los puertos con ADB antes de compilar. Para el APK de entrega, define una dirección que el dispositivo evaluador pueda alcanzar y documenta cómo hacerlo.

```powershell
adb reverse tcp:9090 tcp:9090
adb reverse tcp:9092 tcp:9092
```

## Pruebas automatizadas

La app incluye pruebas unitarias en `app/src/test/`, entre ellas pruebas para `AppViewModel`, `AuthViewModel`, `ProductoViewModel`, `AdminViewModel`, `AdminProductoViewModel`, `FormularioViewModel2`, `ResumenCompraViewModel`, `WebpayViewModel` y componentes de red.

**Ejecutar las pruebas locales de Android** desde la raíz del repositorio:

```powershell
.\gradlew.bat testDebugUnitTest
```

**Ejecutar pruebas de un servicio backend** desde la raíz del repositorio backend:

```powershell
cd usuario-service
.\mvnw.cmd test -s ..\configuracion-maven\settings.xml
```

Los demás servicios se prueban de forma análoga. El backend incluye pruebas con JUnit y Mockito, y configuración de cobertura JaCoCo en varios módulos.

Para generar los informes HTML y XML de cobertura con JaCoCo:

```powershell
.\gradlew.bat :app:coverageDebugLogic
```

El informe HTML queda en `app/build/reports/jacoco/coverageDebugLogic/html/index.html`. La medición incluye los ViewModels, los repositorios, el código de cámara y los auxiliares de red `RetrofitClient` y `ApiErrors`. Las pantallas Compose, los DTO y el código generado quedan fuera de esta medición de lógica.

**Resultado:** 81 pruebas JVM aprobadas y 1.405 de 1.529 líneas cubiertas (**91,9 %**), sobre el 80 % exigido por la pauta. JaCoCo registró además 7.620 de 8.529 instrucciones (**89,3 %**) y 492 de 678 ramas (**72,6 %**). Se usa cobertura de líneas como métrica para el umbral.

El [informe XML de la entrega](docs/evidencias/cobertura-android.xml) conserva la medición. Para repetirla, Gradle usa un JDK 21 para las pruebas unitarias.

## APK `release` firmado

El APK `release` de entrega contiene el código actual. Se firmó con el almacén original y se verificó con `apksigner`. El certificado coincide con el del APK anterior. Esta compilación conecta al backend local mediante ADB: inicia los servicios y configura los dos redireccionamientos USB del paso 3. Para reproducir esta variante, configura `HOST = "127.0.0.1"` antes de compilar.

- **APK de entrega:** [`app/release/app-release.apk`](app/release/app-release.apk)
- **Application ID:** `com.example.albalab`
- **Build variant:** `release`
- **Alias de la llave:** `albalab`
- **Firma verificada:** `Verifies`
- **Esquema de firma APK V2:** `true`
- **Algoritmo de clave:** RSA, 2048 bits
- **Cantidad de firmantes:** 1

### Generar el APK de entrega

1. Abrir el proyecto en Android Studio.
2. Seleccionar **Build → Generate Signed App Bundle / APK → APK**.
3. Crear o seleccionar un almacén de claves JKS y configurar alias y contraseñas.
4. Seleccionar el tipo de compilación **`release`** y generar el APK.
5. Instalar el APK generado en un emulador Android y verificar su funcionamiento.
6. Ejecutar `apksigner verify --verbose --print-certs` sobre el APK y comprobar el resultado `Verifies` y firma V2 válida.

Ejemplo de verificación (ajustar ruta de Android SDK según el equipo):

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs ".\app\release\app-release.apk"
```

### Evidencias

- **Verificación de firma del APK final:** [informe de apksigner](docs/evidencias/verificacion-apk-final.txt).
- **Verificación del APK anterior:** [captura histórica](docs/evidencias/evidencia-firma-apk.png).
- **Instalación del APK final:** verificada desde cero en un Samsung SM-A107M. La aplicación abrió y mostró los dos productos del backend por USB. [Captura del catálogo con el APK final](docs/evidencias/catalogo-apk-final.png).
- **Captura que acredite la existencia del archivo `.jks`:** pendiente de agregar, sin mostrar datos sensibles.

> **Seguridad de la firma:** el archivo `albalab-release.jks` y sus contraseñas se mantienen fuera del repositorio público. El docente debe indicar un canal **privado y autorizado** para la entrega de la llave, solicitada por la rúbrica. No publicar llaves privadas, contraseñas ni tokens en el README o en GitHub.

## Trabajo colaborativo: GitHub y Trello

- **Control de versiones:** [historial Android](https://github.com/Matiiki/AlbaLab-Mobile/commits/main) e [historial backend](https://github.com/FelMar135/albalab-backend/commits/main).
- **Planificación:** [tablero AlbaLab Mobile en Trello](https://trello.com/b/FvSsandI/albalab-mobile). Comprobar que el evaluador pueda ver el tablero o adjuntar capturas con el trabajo de ambos.

## Estado de la entrega final

| Criterio | Evidencia disponible | Verificación pendiente |
| --- | --- | --- |
| Pantallas y formularios | Registro con pruebas automatizadas. Perfil, recuperación y permisos probados en Android | Repetir una prueba de instalación con el APK final |
| Microservicios Spring Boot | Siete servicios verificados con MariaDB de XAMPP | Confirmar arranque desde la copia de entrega |
| Integración y CRUD | Catálogo y permisos probados desde Android y el backend | Comprobar la compra de prueba y la conexión del APK final |
| API externa | API de tipos de cambio con Retrofit | Demostrar consulta en pantalla |
| Pruebas unitarias | 81 pruebas Android aprobadas y 91,9 % de líneas cubiertas | Conservar el XML como evidencia |
| APK firmado | Firma V2 y certificado original verificados. Instalación, arranque y catálogo comprobados en Samsung | Coordinar la entrega privada del `.jks` |
| GitHub y Trello | Historial de commits y enlace al tablero | Publicar la versión final dentro del plazo y comprobar acceso del evaluador |

## Consideraciones de seguridad y uso

- No publicar contraseñas, claves JKS, JWT secrets, API keys ni tokens de pago.
- Las IP locales y variables de entorno deben adaptarse al equipo donde se ejecute el proyecto.
- Las funcionalidades remotas dependen de que los servicios estén disponibles.
- Este proyecto es una **demostración académica**; no equivale a la publicación comercial de una aplicación de pagos.

---

**Proyecto académico — Desarrollo de Aplicaciones Móviles (DSY1105).**
