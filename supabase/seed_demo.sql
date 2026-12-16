-- =====================================================================
-- CONDOMINIO — Datos demo iniciales para Supabase
--
-- IMPORTANTE:
--   * Ejecutar SOLO después de la migración del esquema.
--   * Ejecutar SOLO en el proyecto nuevo y dedicado a La Mar 2020.
--   * Antes de ejecutarlo, crea los 4 usuarios en Authentication > Users.
--   * No crea usuarios Auth ni elimina datos existentes.
--   * Es idempotente: se puede volver a ejecutar sin duplicar los datos
--     base, aunque los INSERT de demo solo se hacen si la tabla está vacía.
-- =====================================================================

begin;

-- ---------------------------------------------------------------------
-- 1. Departamentos del edificio
-- ---------------------------------------------------------------------
insert into condominio.departamentos (numero, propietario, ocupado)
values
    ('101', '—', true),
    ('102', '—', true),
    ('201', '—', false),
    ('202', '—', false),
    ('301', '—', false),
    ('302', '—', false),
    ('401', '—', false),
    ('402', '—', false),
    ('501', '—', false),
    ('502', '—', false),
    ('601', '—', false),
    ('602', '—', false)
on conflict (numero) do nothing;

-- ---------------------------------------------------------------------
-- 2. Plantilla del checklist diario (solo si aún no existe)
-- ---------------------------------------------------------------------
insert into condominio.checklist_plantilla (texto, orden, activo)
select v.texto, v.orden, true
from (values
    ('Revisar puertas y accesos', 1),
    ('Verificar luces de pasillos', 2),
    ('Revisar ascensores', 3),
    ('Limpiar áreas comunes', 4),
    ('Revisar bombas de agua', 5),
    ('Verificar cámaras de seguridad', 6),
    ('Revisar contenedores de basura', 7),
    ('Comprobar puertas de estacionamiento', 8)
) as v(texto, orden)
where not exists (select 1 from condominio.checklist_plantilla);

-- ---------------------------------------------------------------------
-- 3. Perfiles vinculados a los usuarios de Supabase Auth
--
--    Crea primero estos usuarios en Authentication > Users:
--      admin@edificio.pe        / admin123
--      conserje@edificio.pe     / conserje123
--      propietario@edificio.pe  / propietario123   (Depto. 101)
--      cruiz@edificio.pe        / propietario123   (Depto. 102)
--
--    Este bloque no inventa usuarios: solo crea el perfil de los que ya
--    existan en auth.users. Si aún no existen, no inserta nada y no falla.
-- ---------------------------------------------------------------------
with datos(nombre, email, rol, depto) as (
    values
        ('Administradora General', 'admin@edificio.pe', 'admin', null::text),
        ('Conserje del Edificio', 'conserje@edificio.pe', 'conserje', null::text),
        ('María Torres', 'propietario@edificio.pe', 'propietario', '101'),
        ('Carlos Ruiz', 'cruiz@edificio.pe', 'propietario', '102')
)
insert into condominio.perfiles (id, nombre, email, rol, depto)
select u.id, d.nombre, u.email, d.rol, d.depto
from datos d
join auth.users u on lower(u.email) = lower(d.email)
on conflict (id) do update
set nombre = excluded.nombre,
    email = excluded.email,
    rol = excluded.rol,
    depto = excluded.depto;

-- Refleja el nombre del propietario en los departamentos 101 y 102.
update condominio.departamentos d
set propietario = p.nombre
from condominio.perfiles p
where p.depto = d.numero;

-- ---------------------------------------------------------------------
-- 4. Datos demo operativos (solo si la tabla está vacía)
-- ---------------------------------------------------------------------

-- Paquetes
with staff as (
    select id, nombre
    from condominio.perfiles
    where email = 'conserje@edificio.pe'
), datos(depto, remitente, descripcion, fecha, estado) as (
    values
        ('101', 'Amazon', 'Caja mediana', now() - interval '2 hours', 'Recibido'),
        ('102', 'Mercado Libre', 'Sobre documentado', now() - interval '1 day', 'Entregado')
)
insert into condominio.paquetes
    (depto, remitente, descripcion, fecha, estado, registrado_por, registrado_por_nombre)
select d.depto, d.remitente, d.descripcion, d.fecha, d.estado, s.id, s.nombre
from datos d
cross join staff s
where not exists (select 1 from condominio.paquetes);

-- Visitas
with staff as (
    select id, nombre
    from condominio.perfiles
    where email = 'conserje@edificio.pe'
), datos(visitante, depto, motivo, fecha) as (
    values
        ('Técnico de ascensores', '101', 'Mantenimiento preventivo', now() - interval '4 hours')
)
insert into condominio.visitas
    (visitante, depto, motivo, fecha, registrado_por, registrado_por_nombre)
select d.visitante, d.depto, d.motivo, d.fecha, s.id, s.nombre
from datos d
cross join staff s
where not exists (select 1 from condominio.visitas);

-- Reservas
with solicitante as (
    select id, nombre
    from condominio.perfiles
    where email = 'propietario@edificio.pe'
), datos(area, depto, fecha, hora, estado) as (
    values
        ('Parrilla', '101', current_date + 5, time '17:00', 'Pendiente')
)
insert into condominio.reservas
    (area, depto, fecha, hora, estado, solicitado_por, solicitado_por_nombre)
select d.area, d.depto, d.fecha, d.hora, d.estado, s.id, s.nombre
from datos d
cross join solicitante s
where not exists (select 1 from condominio.reservas);

-- Gastos y cuotas
with admin as (
    select id, nombre
    from condominio.perfiles
    where email = 'admin@edificio.pe'
), datos(concepto, categoria, monto, depto, estado) as (
    values
        ('Mantenimiento de ascensor', 'Mantenimiento', 350.00, null::text, 'Pendiente'),
        ('Limpieza de áreas comunes', 'Limpieza', 180.00, null::text, 'Pagado'),
        ('Cuota extraordinaria depto 101', 'Cuota', 120.00, '101', 'Pendiente')
)
insert into condominio.gastos
    (concepto, categoria, monto, depto, estado, creado_por, creado_por_nombre)
select d.concepto, d.categoria, d.monto, d.depto, d.estado, a.id, a.nombre
from datos d
cross join admin a
where not exists (select 1 from condominio.gastos);

-- Anuncios
with admin as (
    select id, nombre
    from condominio.perfiles
    where email = 'admin@edificio.pe'
), datos(titulo, texto, fecha) as (
    values
        ('Mantenimiento programado', 'El ascensor principal estará en mantenimiento el viernes de 9:00 a 13:00.', now() - interval '3 hours')
)
insert into condominio.anuncios (titulo, texto, fecha, autor, autor_nombre)
select d.titulo, d.texto, d.fecha, a.id, a.nombre
from datos d
cross join admin a
where not exists (select 1 from condominio.anuncios);

-- Incidencias
with conserje as (
    select id, nombre
    from condominio.perfiles
    where email = 'conserje@edificio.pe'
), datos(titulo, depto, estado, fecha) as (
    values
        ('Luz del pasillo del 2.º piso', 'Común', 'Abierta', now() - interval '1 day')
)
insert into condominio.incidencias
    (titulo, depto, estado, fecha, reportado_por, reportado_por_nombre)
select d.titulo, d.depto, d.estado, d.fecha, c.id, c.nombre
from datos d
cross join conserje c
where not exists (select 1 from condominio.incidencias);

-- Evento de bitácora inicial (solo si la bitácora está vacía)
insert into condominio.eventos (actor, actor_nombre, rol, tipo, detalle)
select p.id, p.nombre, p.rol, 'Anuncio',
       'Publicó el anuncio "Mantenimiento programado"'
from condominio.perfiles p
where p.email = 'admin@edificio.pe'
  and not exists (select 1 from condominio.eventos);

commit;

-- =====================================================================
-- Verificación rápida:
--   select * from condominio.departamentos order by numero;
--   select id, nombre, email, rol, depto from condominio.perfiles;
--   select * from condominio.checklist_plantilla order by orden;
-- =====================================================================
