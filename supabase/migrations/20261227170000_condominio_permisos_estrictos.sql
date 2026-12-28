-- =====================================================================
-- La Mar 2020 — Permisos estrictos y fotos como historial permanente
-- Proyecto Supabase: xrbknhwccovxixjczloe (esquema condominio)
--
-- 1. Medidores: solo conserjería registra lecturas (INSERT).
--    Administración conserva lectura y publicación de costos (UPDATE).
-- 2. Directorio: solo conserjería crea/edita/elimina; el resto solo lee.
-- 3. Padrón: las escrituras de departamentos/integrantes siguen reservadas
--    al staff; propietarios e inquilinos solo ven su propio departamento
--    (lo necesario para sus flujos de visitas/paquetes/Mi Inquilino) y los
--    inquilinos ya no listan la tabla de inquilinos.
-- 4. Fotos de incidencias y de daños/luminarias: sin borrado (ni de filas
--    ni de objetos en Storage) para que queden como historial permanente
--    visible para administración.
-- =====================================================================

begin;

-- ---------------------------------------------------------------------
-- 1. MEDIDORES: registrar lecturas es exclusivo del conserje
-- ---------------------------------------------------------------------
drop policy if exists "condominio_medidores_insert" on condominio.medidores;
create policy "condominio_medidores_insert" on condominio.medidores
    for insert to authenticated
    with check (
        condominio.mi_rol() = 'conserje'
        and registrado_por = auth.uid()
    );

-- ---------------------------------------------------------------------
-- 2. DIRECTORIO: gestión exclusiva del conserje (admin solo lectura)
-- ---------------------------------------------------------------------
drop policy if exists "condominio_directorio_insert" on condominio.directorio;
drop policy if exists "condominio_directorio_update" on condominio.directorio;
drop policy if exists "condominio_directorio_delete" on condominio.directorio;

create policy "condominio_directorio_insert" on condominio.directorio
    for insert to authenticated
    with check (condominio.mi_rol() = 'conserje');

create policy "condominio_directorio_update" on condominio.directorio
    for update to authenticated
    using (condominio.mi_rol() = 'conserje')
    with check (condominio.mi_rol() = 'conserje');

create policy "condominio_directorio_delete" on condominio.directorio
    for delete to authenticated
    using (condominio.mi_rol() = 'conserje');

-- ---------------------------------------------------------------------
-- 3. PADRÓN Y RESIDENTES: fuera del alcance de propietarios/inquilinos
--    (solo ven su propio departamento; la gestión sigue siendo del staff)
-- ---------------------------------------------------------------------
drop policy if exists "condominio_departamentos_select" on condominio.departamentos;
create policy "condominio_departamentos_select" on condominio.departamentos
    for select to authenticated
    using (
        condominio.es_staff()
        or (condominio.mi_rol() = 'propietario' and numero = condominio.mi_depto())
    );

drop policy if exists "condominio_integrantes_select" on condominio.integrantes;
create policy "condominio_integrantes_select" on condominio.integrantes
    for select to authenticated
    using (
        condominio.es_staff()
        or (condominio.mi_rol() in ('propietario', 'inquilino') and depto = condominio.mi_depto())
    );

drop policy if exists "condominio_inquilinos_select" on condominio.inquilinos;
create policy "condominio_inquilinos_select" on condominio.inquilinos
    for select to authenticated
    using (
        condominio.es_staff()
        or (condominio.mi_rol() = 'propietario' and depto = condominio.mi_depto())
    );

-- ---------------------------------------------------------------------
-- 4. FOTOS DE INCIDENCIAS Y DAÑOS: historial permanente (sin purga)
-- ---------------------------------------------------------------------
drop policy if exists "condominio_fotos_admin_delete" on condominio.incidencia_fotos;
drop policy if exists "condominio_danos_admin_delete" on condominio.reporte_danos_reparaciones;
drop policy if exists "condominio_incidencias_admin_delete" on condominio.incidencias;

-- Storage: el admin puede limpiar fotos de otros módulos, pero nunca los
-- objetos de incidencias ({uid}/{incidenciaId}/archivo) ni de daños ({uid}/danos/...).
drop policy if exists "condominio_storage_fotos_delete_admin" on storage.objects;
create policy "condominio_storage_fotos_delete_admin" on storage.objects
    for delete to authenticated
    using (
        bucket_id = 'incidencias'
        and condominio.es_admin()
        and coalesce((storage.foldername(name))[2], '') <> 'danos'
        and coalesce((storage.foldername(name))[2], '') !~ '^[0-9]+$'
    );

commit;
