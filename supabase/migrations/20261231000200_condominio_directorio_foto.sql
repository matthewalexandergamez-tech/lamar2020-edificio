-- =====================================================================
-- La Mar 2020 — Directorio y Plano Comercial: foto del local
-- Proyecto Supabase: xrbknhwccovxixjczloe (esquema condominio)
--
-- 1. Agrega foto_url (opcional) a condominio.directorio para guardar la
--    ruta del objeto en Storage (bucket privado "incidencias").
-- 2. Permite al personal (admin / conserje) subir y reemplazar fotos de
--    locales en directorio/<timestamp>.jpg.
--    La lectura ya está permitida por la política SELECT existente del
--    bucket "incidencias" y el borrado por la política DELETE de admin.
-- =====================================================================

begin;

alter table condominio.directorio add column if not exists foto_url text;

drop policy if exists "condominio_storage_fotos_insert_directorio" on storage.objects;
create policy "condominio_storage_fotos_insert_directorio" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'incidencias'
        and name ~ '^directorio/[0-9]+\.jpg$'
        and condominio.es_staff()
    );

drop policy if exists "condominio_storage_fotos_update_directorio" on storage.objects;
create policy "condominio_storage_fotos_update_directorio" on storage.objects
    for update to authenticated
    using (
        bucket_id = 'incidencias'
        and name ~ '^directorio/[0-9]+\.jpg$'
        and condominio.es_staff()
    )
    with check (
        bucket_id = 'incidencias'
        and name ~ '^directorio/[0-9]+\.jpg$'
        and condominio.es_staff()
    );

commit;
