-- =====================================================================
-- La Mar 2020 — Mi Perfil: foto, teléfono y edición del propio perfil
-- Proyecto Supabase: xrbknhwccovxixjczloe (esquema condominio)
--
-- 1. Agrega foto_url y telefono a condominio.perfiles (opcionales).
-- 2. Permite a cada usuario autenticado actualizar su propia fila
--    (id = auth.uid()) sin poder cambiar rol, depto, email ni creado.
-- 3. Habilita en Storage (bucket privado "incidencias") la subida y
--    reemplazo de la foto de perfil en perfiles/<uid>.jpg.
-- =====================================================================

begin;

-- ---------------------------------------------------------------------
-- 1. Columnas nuevas del perfil
-- ---------------------------------------------------------------------
alter table condominio.perfiles add column if not exists foto_url text;
alter table condominio.perfiles add column if not exists telefono text;

-- ---------------------------------------------------------------------
-- 2. RLS: cada usuario puede actualizar su propio perfil
-- ---------------------------------------------------------------------
drop policy if exists "condominio_perfiles_update_propio" on condominio.perfiles;
create policy "condominio_perfiles_update_propio" on condominio.perfiles
    for update to authenticated
    using (id = auth.uid())
    with check (id = auth.uid());

-- Protege los campos administrativos: un usuario no admin solo puede
-- cambiar nombre, telefono y foto_url de su propia fila.
create or replace function condominio.proteger_campos_perfil()
returns trigger
language plpgsql
security definer
set search_path = condominio, auth, pg_temp
as $$
begin
    if auth.uid() is null or condominio.es_admin() then
        return new;
    end if;
    if new.id is distinct from old.id
       or new.email is distinct from old.email
       or new.rol is distinct from old.rol
       or new.depto is distinct from old.depto
       or new.creado is distinct from old.creado then
        raise exception 'No puedes modificar tu rol, departamento ni correo desde Mi Perfil'
            using errcode = '42501';
    end if;
    return new;
end;
$$;

drop trigger if exists trg_perfiles_proteger_campos on condominio.perfiles;
create trigger trg_perfiles_proteger_campos
    before update on condominio.perfiles
    for each row execute function condominio.proteger_campos_perfil();

-- ---------------------------------------------------------------------
-- 3. Storage: foto de perfil en perfiles/<uid>.jpg
--    (el bucket "incidencias" es privado; la lectura ya está cubierta
--    por la política SELECT existente para rutas fuera de depto/daños)
-- ---------------------------------------------------------------------
drop policy if exists "condominio_storage_fotos_insert_perfil" on storage.objects;
create policy "condominio_storage_fotos_insert_perfil" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'incidencias'
        and name = 'perfiles/' || (auth.uid())::text || '.jpg'
    );

drop policy if exists "condominio_storage_fotos_update_perfil" on storage.objects;
create policy "condominio_storage_fotos_update_perfil" on storage.objects
    for update to authenticated
    using (
        bucket_id = 'incidencias'
        and name = 'perfiles/' || (auth.uid())::text || '.jpg'
    )
    with check (
        bucket_id = 'incidencias'
        and name = 'perfiles/' || (auth.uid())::text || '.jpg'
    );

commit;
