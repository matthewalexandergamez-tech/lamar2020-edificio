# 🏢 La Mar 2020 — Control de Edificio (Android)

Prototipo funcional nativo de la app **La Mar 2020 — Control de Edificio**, construido con **Kotlin + Jetpack Compose + Material 3** a partir de `ESTRUCTURA_APP.md` e `index.html`.

- **Paquete:** `pe.condominio.app`
- **Versión:** `1.1.0-prototype` (debug)
- **minSdk:** 26 (Android 8.0) · **targetSdk / compileSdk:** 37
- **APK generado:** `app/build/outputs/apk/debug/app-debug.apk`

---

## Modos de ejecución

La app elige el backend automáticamente al compilar:

| Modo | Cuándo se activa | Persistencia |
|---|---|---|
| **Supabase** | `SUPABASE_URL` y `SUPABASE_ANON_KEY` están definidos en `local.properties` (o variables de entorno) | Supabase Auth + Postgres (`condominio`) + Storage privado (`incidencias`) |
| **Local demo** | Faltan las credenciales de Supabase | JSON en `filesDir/condominio_db.json` + fotos en `filesDir/photos` |

> Si el proyecto Supabase aún no está listo, la app sigue funcionando en modo local con las cuentas demo. Para activar Supabase, sigue `supabase/README.md` y vuelve a compilar.

### Configuración de Supabase

1. Crea un proyecto **nuevo y dedicado** en Supabase.
2. Ejecuta `supabase/migrations/20261215000100_condominio_schema.sql` en el SQL Editor.
3. Agrega `condominio` a **Exposed schemas** en la configuración de la API.
4. Crea los 4 usuarios demo en **Authentication → Users** con **Auto Confirm**.
5. Ejecuta `supabase/seed_demo.sql` (opcional, pero recomendado para datos y perfiles).
6. Agrega a `local.properties` (ignorado por Git):

```properties
SUPABASE_URL=https://tu-proyecto.supabase.co
SUPABASE_ANON_KEY=tu_anon_o_publishable_key
```

7. Recompila e instala la APK.

**Nunca** incluyas la `service_role` en la app ni en `local.properties`. La guía detallada está en [`supabase/README.md`](supabase/README.md).

---

## Cuentas demo

| Rol | Correo | Clave | Depto. |
|---|---|---|---|
| Admin | `admin@edificio.pe` | `admin123` | — |
| Conserje | `conserje@edificio.pe` | `conserje123` | — |
| Propietario | `propietario@edificio.pe` | `propietario123` | 101 |
| Propietario | `cruiz@edificio.pe` | `propietario123` | 102 |

En la pantalla de login se puede tocar una cuenta demo para autocompletar las credenciales. En modo Supabase, estas cuentas deben existir en **Authentication** y tener su perfil creado por el seed.

---

## Qué incluye este prototipo

- **Login** con sesión persistente: Supabase Auth en modo remoto o `SharedPreferences` en modo local; cierre de sesión desde el menú lateral.
- **Drawer lateral azul noche** con ítems filtrados según el rol.
- **Navegación compacta:** barra inferior con 4 accesos (Inicio, Operación, Comunidad, Más) y drawer lateral con logo real y 4 categorías desplegables (Recepción y control, Edificio y comunidad, Mantenimiento y stock, Mi espacio privado).
- **Panel de control** con KPIs visuales por rol, accesos rápidos de un toque, últimos anuncios y, para el propietario, la tarjeta **Mi Inquilino** (alta y baja del inquilino temporal).
- **Plano comercial nativo (osmdroid):** mapa OpenStreetMap centrado en el edificio, marcador «La Mar 2020 — Aquí estás», pines por rubro, distancia Haversine en cada tarjeta y botón «Cómo llegar (GPS)».
- **Paquetes y correspondencia:** conserje/admin registran y marcan entregas; el propietario solo ve su departamento.
- **Visitas:** conserje/admin registran; el propietario solo ve las de su departamento.
- **Reservas de áreas comunes:** todos solicitan (el propietario queda fijado a su depto.); admin/conserje confirman o cancelan.
- **Gastos y cuotas:** admin crea cargos y marca pagos; conserje ve todo en solo lectura; propietario ve solo su depto.
- **Anuncios:** admin publica; todos leen.
- **Checklist diario (admin/conserje):** turnos Mañana/Tarde/Noche, fecha, tareas con hora exacta al marcarse, barra de progreso, nota, finalización que bloquea la edición, historial y plantilla editable solo por admin.
- **Incidencias con fotos:** cámara del sistema (vía `FileProvider`) o galería (`PickVisualMedia`), compresión a máx. 1000 px y JPEG ~70 %, miniaturas, visor ampliado (lightbox), agregar fotos a incidencias existentes y resolver (solo admin).
  - En modo Supabase las fotos se suben al bucket privado `incidencias` y se descargan a `filesDir/photos` como caché local.
  - **Historial permanente:** se eliminó por completo la purga automática y manual a 15 días; las fotos de incidencias y de daños/luminarias quedan como historial permanente para administración (RLS sin borrado de filas ni de objetos en Storage).
- **Bitácora de auditoría (solo admin):** registro automático de cada acción (RPC `condominio.registrar_evento` en Supabase), filtros por tipo y fecha, insignias de rol y **exportación CSV** (UTF-8 con BOM) mediante el diálogo de compartir.
- **Usuarios y departamentos (solo admin):** vista de solo lectura.
- **Seguridad remota:** RLS en todas las tablas del esquema `condominio`; medidores (registro de lecturas) y directorio (locales/delivery/servicios) son exclusivos del conserje (admin solo lectura en directorio y publicación de costos en medidores); padrón y residentes quedan ocultos y bloqueados para propietarios e inquilinos; la bitácora y la gestión de gastos/anuncios/plantilla quedan restringidas al admin; la matriz de permisos también se valida en la app antes de guardar.

---

## Estructura del proyecto

```
app/src/main/java/pe/condominio/app/
├── MainActivity.kt
├── data/
│   ├── model/Models.kt                  # modelos serializables, enums y catálogos
│   ├── local/SeedData.kt                # datos demo equivalentes al prototipo web
│   ├── repository/CondominioRepository.kt # backend local: estado, permisos, JSON, fotos
│   ├── backend/
│   │   ├── CondominioBackend.kt         # fachada común (suspend)
│   │   ├── LocalCondominioBackend.kt    # adaptador del repositorio local
│   │   └── SupabaseCondominioBackend.kt # Auth + PostgREST + Storage
│   └── remote/
│       ├── SupabaseConfig.kt            # lectura de BuildConfig
│       ├── SupabaseClientProvider.kt    # cliente único (esquema condominio)
│       └── SupabaseDtos.kt              # DTOs de lectura e inserción
├── domain/Reglas.kt                     # permisos, visibilidad por rol, distancia Haversine, formato
├── util/
│   ├── Fechas.kt                        # formato/parseo local e ISO de Supabase
│   ├── PhotoManager.kt                  # compresión/guardado/descarga de fotos
│   └── CsvExporter.kt                   # generación y compartición de CSV
└── ui/
    ├── CondominioViewModel.kt           # selección de backend y operaciones asíncronas
    ├── CondominioApp.kt                 # carga inicial / login / app
    ├── theme/                           # colores, tipografía y tema Material 3
    ├── components/                      # tarjetas, KPIs, pills, campos, selector, fotos
    ├── navigation/                      # AppDestination + MainScaffold (barra inferior + drawer acordeón + NavHost)
    └── screens/                         # Login, Panel, Paquetes, Visitas, Reservas,
                                         # Gastos, Anuncios, Checklist, Incidencias,
                                         # Bitácora, Usuarios
supabase/
├── migrations/20261215000100_condominio_schema.sql
├── seed_demo.sql
└── README.md
```

Pruebas unitarias:
- `app/src/test/java/pe/condominio/app/domain/ReglasTest.kt` (permisos, visibilidad por rol, distancia Haversine y datos demo).
- `app/src/test/java/pe/condominio/app/util/FechasTest.kt` (parseo ISO de Supabase, horas y fechas).

---

## Compilar e instalar

Requisitos ya instalados en esta máquina: JDK 17 (`E:\Android\jdk-17`), Android SDK (`E:\Android\Sdk`) y Gradle (`E:\Android\gradle`).

```powershell
$env:JAVA_HOME='E:\Android\jdk-17'
$env:ANDROID_HOME='E:\Android\Sdk'
$env:ANDROID_SDK_ROOT='E:\Android\Sdk'
$env:GRADLE_HOME='E:\Android\gradle'
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:GRADLE_HOME\bin;$env:Path"

Set-Location 'E:\opencode-project\condominio-android'
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

Salida: `app/build/outputs/apk/debug/app-debug.apk` (APK debug firmado automáticamente).

Si cambias `SUPABASE_URL` o `SUPABASE_ANON_KEY` en `local.properties`, vuelve a ejecutar `assembleDebug` para regenerar `BuildConfig`.

Para instalar en un dispositivo conectado con depuración USB:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

---

## Alcance y limitaciones actuales (fase prototipo)

- **Integración Supabase preparada pero pendiente de prueba remota:** el código compila y usa Supabase cuando hay credenciales, pero aún no se ha validado contra un proyecto real porque falta crear el proyecto y ejecutar el SQL. Hasta entonces, la app usa el modo local.
- **Sin migración automática del modo local a Supabase:** los datos creados en `condominio_db.json` no se suben al proyecto; el seed de Supabase es independiente.
- **Escrituras remotas requieren conexión:** Supabase no tiene cola offline; las fotos descargadas quedan en caché local, pero las operaciones de escritura necesitan red.
- **Fotos permanentes:** las fotos de incidencias y de daños/luminarias no se borran ni automática ni manualmente; por RLS tampoco pueden eliminarse sus filas ni sus objetos en Storage. El admin conserva la lectura completa como historial.
- **Contraseñas demo en texto plano** en el modo local para las cuentas de prueba. En modo Supabase las contraseñas las gestiona Auth; cámbialas antes de usar datos reales.
- **No hay notificaciones push** ni recuperación de contraseña desde la app.
- **Usuarios y departamentos** son de solo lectura en este prototipo, igual que en el prototipo web.
- **Roles fijos:** 1 admin, 1 conserje y propietarios por departamento según los datos demo.
- **La APK generada es debug.** Para publicar en Play Store falta firma release, política de privacidad y pruebas en dispositivos reales.
- No se solicitó permiso `CAMERA` porque se usa la cámara del sistema mediante `TakePicture` + `FileProvider`; la galería usa el selector de fotos del sistema (`PickVisualMedia`), que no requiere permisos de almacenamiento. En modo Supabase se añadió `INTERNET`.

---

## Próximos pasos sugeridos

1. Crear el proyecto Supabase nuevo, ejecutar la migración/seed y colocar las credenciales en `local.properties`.
2. Probar en un dispositivo real: login de los 4 roles, filtrado por depto, creación de datos, bitácora, fotos, mapa osmdroid y navegación inferior/drawer.
3. Añadir notificaciones (nuevo paquete, anuncio, reserva pendiente, incidencia resuelta).
4. Gestión completa de usuarios/departamentos desde admin y recuperación de contraseña.
5. Firma release (keystore), pruebas instrumentadas/UI y publicación.
