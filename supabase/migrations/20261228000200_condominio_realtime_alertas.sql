-- =====================================================================
-- LA MAR 2020 — Control de Edificio
-- Migración incremental: Realtime para alertas locales.
--
--   * Agrega a la publicación "supabase_realtime" las tablas que
--     disparan alertas en tiempo real:
--       - paquetes y reservas (avisos a propietario/inquilino)
--       - visitas y solicitudes_servicio (avisos al conserje)
--       - reporte_danos_reparaciones y compras (avisos al admin)
--   * Es idempotente: solo agrega cada tabla si aún no forma parte de
--     la publicación. No modifica datos ni políticas RLS: cada cliente
--     solo recibe los cambios que su rol puede leer (SELECT).
--
-- Ejecutar DESPUÉS de 20261228000100_condominio_pase_rapido.sql.
-- Proyecto dedicado La Mar 2020 (esquema "condominio").
-- =====================================================================

begin;

do $$
declare
    v_tabla text;
    v_tablas text[] := array[
        'paquetes',
        'reservas',
        'visitas',
        'solicitudes_servicio',
        'reporte_danos_reparaciones',
        'compras'
    ];
begin
    if not exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        create publication supabase_realtime;
    end if;

    foreach v_tabla in array v_tablas loop
        if not exists (
            select 1
            from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'condominio'
              and tablename = v_tabla
        ) then
            execute format(
                'alter publication supabase_realtime add table condominio.%I',
                v_tabla
            );
        end if;
    end loop;
end
$$;

commit;
