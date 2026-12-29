-- =====================================================================
-- LA MAR 2020 — Control de Edificio
-- Migración incremental: Pase Rápido Opcional y Verificación en Portería.
--
--   * visitas.codigo_acceso: código único numérico de 4 dígitos generado
--     al pre-registrar una visita o servicio técnico. Los códigos activos
--     (Programado / En edificio) no se repiten.
--   * visitas.foto_documento: ruta en Storage (bucket "incidencias") de la
--     foto opcional del documento/DNI cotejado en portería.
--   * RPC pre_registrar_visita_codigo: igual que pre_registrar_visita pero
--     genera y devuelve el código del pase rápido de forma atómica.
--
-- Ejecutar DESPUÉS de 20261217000100_condominio_integrantes_accesos.sql.
-- No elimina tablas ni datos existentes. Todo vive en el esquema
-- "condominio" del proyecto dedicado La Mar 2020.
-- =====================================================================

begin;

-- =====================================================================
-- 1. COLUMNAS NUEVAS EN VISITAS
-- =====================================================================

alter table condominio.visitas
    add column if not exists codigo_acceso text not null default '',
    add column if not exists foto_documento text not null default '';

-- Un código de 4 dígitos solo puede estar activo en un pase a la vez.
-- Los pases retirados liberan su código para futuros pre-registros.
create unique index if not exists visitas_codigo_acceso_activo_uidx
    on condominio.visitas (codigo_acceso)
    where estado in ('Programado', 'En edificio')
      and codigo_acceso is not null
      and codigo_acceso <> '';

-- =====================================================================
-- 2. RPC: PRE-REGISTRO CON CÓDIGO DE PASE RÁPIDO
--    Mismas validaciones que pre_registrar_visita. Genera un código
--    numérico único de 4 dígitos entre los pases activos y devuelve
--    una fila con el código generado.
-- =====================================================================

create or replace function condominio.pre_registrar_visita_codigo(
    p_visitante text,
    p_depto text,
    p_motivo text,
    p_tipo text,
    p_autorizado_por text,
    p_programado_para timestamptz
) returns table (codigo text)
language plpgsql
security definer
set search_path = condominio, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_rol text;
    v_depto text;
    v_email text;
    v_nombre text;
    v_visitante text := trim(coalesce(p_visitante, ''));
    v_autoriza text := trim(coalesce(p_autorizado_por, ''));
    v_motivo text := trim(coalesce(p_motivo, ''));
    v_depto_final text;
    v_id bigint;
    v_codigo text;
    v_intentos integer := 0;
begin
    if v_uid is null then
        raise exception 'No autenticado';
    end if;

    select rol, depto, email, nombre
      into v_rol, v_depto, v_email, v_nombre
    from condominio.perfiles
    where id = v_uid;

    if v_rol is null or v_rol not in ('propietario', 'inquilino', 'admin', 'conserje') then
        raise exception 'Sin permiso para pre-registrar visitas';
    end if;

    if v_visitante = '' then
        raise exception 'Ingresa el nombre del visitante';
    end if;
    if v_autoriza = '' then
        raise exception 'Selecciona el integrante que autorizó la visita';
    end if;
    if p_programado_para is null then
        raise exception 'Indica la fecha y hora programada';
    end if;
    if p_tipo is null or p_tipo not in ('Visita residente', 'Servicio / técnico') then
        raise exception 'Tipo de acceso inválido';
    end if;

    if v_rol in ('propietario', 'inquilino') then
        if v_depto is null or v_depto = '' then
            raise exception 'Tu usuario no tiene un departamento asignado';
        end if;
        if v_rol = 'inquilino' and not exists (
            select 1
            from condominio.inquilinos
            where depto = v_depto
              and lower(email) = lower(v_email)
              and activo
              and current_date <= fecha_fin
        ) then
            raise exception 'Tu estadía como inquilino no está vigente';
        end if;
        v_depto_final := v_depto;
    else
        v_depto_final := trim(coalesce(p_depto, ''));
        if v_depto_final = ''
           or not exists (select 1 from condominio.departamentos where numero = v_depto_final) then
            raise exception 'Selecciona un departamento válido';
        end if;
    end if;

    -- Serializa la generación de códigos para evitar colisiones concurrentes.
    perform pg_advisory_xact_lock(hashtext('condominio.visitas.codigo_acceso'));

    loop
        v_intentos := v_intentos + 1;
        v_codigo := lpad((floor(random() * 10000))::int::text, 4, '0');
        exit when not exists (
            select 1
            from condominio.visitas v
            where v.codigo_acceso = v_codigo
              and v.estado in ('Programado', 'En edificio')
        );
        if v_intentos >= 500 then
            raise exception 'No hay códigos de pase rápido disponibles';
        end if;
    end loop;

    insert into condominio.visitas (
        visitante,
        depto,
        motivo,
        tipo,
        estado,
        hora_ingreso,
        registrado_por,
        registrado_por_nombre,
        autorizado_por,
        programado_para,
        registrado_por_rol,
        codigo_acceso
    ) values (
        v_visitante,
        v_depto_final,
        v_motivo,
        p_tipo,
        'Programado',
        null,
        v_uid,
        v_nombre,
        v_autoriza,
        p_programado_para,
        v_rol,
        v_codigo
    ) returning id into v_id;

    return query select v_codigo;
end;
$$;

revoke all on function condominio.pre_registrar_visita_codigo(text, text, text, text, text, timestamptz) from public;
grant execute on function condominio.pre_registrar_visita_codigo(text, text, text, text, text, timestamptz) to authenticated;

commit;
