# Supabase — La Mar 2020

Esta carpeta contiene la base de datos y los datos demo para conectar la app Android con un proyecto **nuevo y exclusivo** de Supabase.

> **Regla de seguridad:** no ejecutes estos scripts en un proyecto que ya uses para otra cosa. Todo se crea dentro del esquema aislado `condominio`, pero el proyecto debe ser dedicado a esta app.

---

## 1. Crear el proyecto nuevo

1. Entra a <https://supabase.com/dashboard>.
2. Pulsa **New project**.
3. Elige tu organización.
4. Nombre sugerido: `condominio-control-edificio`.
5. Genera una contraseña fuerte para la base de datos y guárdala.
6. Elige la región más cercana (por ejemplo, `South America (São Paulo)`).
7. Crea el proyecto y espera a que termine el aprovisionamiento.

No toques ni elimines ningún proyecto anterior.

---

## 2. Ejecutar el esquema

1. En el proyecto nuevo, abre **SQL Editor**.
2. Crea una consulta nueva.
3. Copia todo el contenido de:
   `supabase/migrations/20261215000100_condominio_schema.sql`
4. Pega y ejecuta **una sola vez**.

El script:

- crea el esquema `condominio`;
- crea tablas, índices, funciones y políticas RLS;
- crea el bucket privado `incidencias` para las fotos;
- **no elimina** tablas, datos ni proyectos existentes.

Si aparece un error, no vuelvas a ejecutarlo a ciegas: revisa el mensaje y pide ayuda antes de continuar.

---

## 3. Exponer el esquema a la API

La app usa la API REST de Supabase. El esquema `condominio` debe estar expuesto:

1. Ve a **Project Settings → API** (o **Data API → Settings**, según la versión del dashboard).
2. Busca **Exposed schemas**.
3. Agrega `condominio` a la lista, además de `public`.
4. Guarda los cambios.

Sin este paso, la app recibirá errores como `The schema must be one of the following` o `permission denied for schema condominio`.

---

## 4. Crear los usuarios demo

Ve a **Authentication → Users → Add user** y crea estas cuatro cuentas. Marca **Auto Confirm User** para que puedan iniciar sesión sin correo de confirmación.

| Nombre | Correo | Contraseña | Rol | Depto. |
|---|---|---|---|---|
| Administradora General | `admin@edificio.pe` | `admin123` | admin | — |
| Conserje del Edificio | `conserje@edificio.pe` | `conserje123` | conserje | — |
| María Torres | `propietario@edificio.pe` | `propietario123` | propietario | 101 |
| Carlos Ruiz | `cruiz@edificio.pe` | `propietario123` | propietario | 102 |

Las contraseñas son solo para el prototipo. Cámbialas antes de usar la app con datos reales.

> Los usuarios se crean primero en **Authentication**. El seed no crea usuarios de Auth; solo crea sus perfiles y datos asociados.

---

## 5. Ejecutar los datos demo (opcional)

1. Abre de nuevo **SQL Editor**.
2. Copia el contenido de `supabase/seed_demo.sql`.
3. Ejecútalo.

El seed:

- crea 12 departamentos;
- crea la plantilla del checklist;
- crea los perfiles de los usuarios que ya existan en Auth;
- agrega paquetes, visitas, reservas, gastos, anuncios e incidencias de ejemplo **solo si esas tablas están vacías**;
- no borra ni duplica datos existentes.

Si no creaste alguno de los usuarios, el seed simplemente no crea ese perfil. Puedes volver a ejecutarlo después de crearlos.

---

## 6. Conectar la app Android

En el proyecto nuevo:

1. Ve a **Project Settings → API**.
2. Copia:
   - **Project URL** — por ejemplo `https://abcdefgh.supabase.co`
   - **anon public key** o **publishable key**

La `anon`/publishable key es pública y puede ir en la app. **No uses ni compartas la `service_role` key**: esa clave omite RLS y nunca debe incluirse en Android.

Agrega ambos valores a `condominio-android/local.properties` (archivo ignorado por Git). Conserva la línea `sdk.dir` que ya existe:

```properties
sdk.dir=E\:\\Android\\Sdk
SUPABASE_URL=https://abcdefgh.supabase.co
SUPABASE_ANON_KEY=tu_anon_o_publishable_key
```

Luego recompila la app:

```powershell
Set-Location 'E:\opencode-project\condominio-android'
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

- Si `SUPABASE_URL` y `SUPABASE_ANON_KEY` están completos, la app usa **Supabase Auth + esquema `condominio` + Storage**.
- Si faltan o están vacíos, la app usa automáticamente el **modo local demo** y no se rompe.
- `local.properties` no debe subirse a Git ni compartirse con la `service_role`.

---

## 7. Verificación rápida

En **SQL Editor**:

```sql
select * from condominio.departamentos order by numero;
select id, nombre, email, rol, depto from condominio.perfiles order by rol, nombre;
select * from condominio.checklist_plantilla order by orden;
select id, titulo, fecha from condominio.anuncios;
```

Debes ver 12 departamentos, los perfiles de las cuentas que hayas creado y la plantilla del checklist.

El SQL Editor se ejecuta con permisos administrativos y **omite RLS**. Para probar los permisos reales, usa la app con cada cuenta:

1. Compila e instala la APK con `SUPABASE_URL` y `SUPABASE_ANON_KEY` en `local.properties`.
2. Inicia sesión como `admin@edificio.pe`.
3. Registra un paquete, crea una incidencia con foto y revisa la bitácora: debe aparecer el evento correspondiente y la foto en el bucket privado `incidencias`.
4. Cierra sesión e inicia como `propietario@edificio.pe`: en Paquetes, Visitas, Reservas y Gastos solo deben aparecer los datos del Depto. 101.
5. Inicia como `conserje@edificio.pe`: no debe ver Bitácora, Gastos editables ni Usuarios.
6. Vuelve a iniciar como admin y prueba **Purgar ahora fotos de más de 15 días**; debe registrar un evento `Mantenimiento` del `Sistema`.

---

## 8. Problemas frecuentes

| Mensaje | Causa probable | Solución |
|---|---|---|
| `schema "condominio" does not exist` | No se ejecutó la migración | Ejecuta el archivo de migración |
| `permission denied for schema condominio` | Falta `grant` o el esquema no está expuesto | Revisa el paso 3 |
| `The schema must be one of the following` | `condominio` no está en Exposed schemas | Agrégalo y guarda |
| `new row violates row-level security policy` | El usuario no tiene perfil o su rol no permite la operación | Ejecuta el seed después de crear los usuarios |
| `duplicate key value violates unique constraint "perfiles_email_key"` | Ya existe un perfil con ese correo y otro `id` | No borres nada; revisa `perfiles` y avísame |
| No puedo iniciar sesión | El usuario no está confirmado | En Authentication, confirma el usuario o usa Auto Confirm |
| La app no ve datos | La sesión no tiene perfil o el seed no se ejecutó | Revisa `perfiles` y vuelve a ejecutar el seed |
| La app sigue usando datos locales | Faltan `SUPABASE_URL` o `SUPABASE_ANON_KEY`, o no se recompiló | Revisa `local.properties` y ejecuta `assembleDebug` otra vez |

---

## 9. Notas de diseño

- **Aislamiento:** todo vive en `condominio`; no se crean tablas en `public`.
- **RLS:** las políticas limitan por rol y departamento. La app nunca decide sola los permisos.
- **Fotos:** bucket privado `incidencias`. Las rutas deben empezar por `{auth.uid()}/...`.
- **Bitácora:** solo el admin puede leer `condominio.eventos`. La app registra eventos mediante la función `condominio.registrar_evento(...)`.
- **Purga de fotos:** se hará desde la app/Storage para fotos con más de 15 días; el evento se registra como `Mantenimiento` del `Sistema`.
- **Sin operaciones destructivas:** esta guía no incluye `DROP`, truncados ni eliminación de proyectos.
