package pe.condominio.app.data.local

import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.CategoriaInventario
import pe.condominio.app.data.model.ChecklistItem
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.EstadoFisico
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudServicio
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoDirectorio
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.util.Fechas

/** Datos demo equivalentes al seed del prototipo web (index.html). */
object SeedData {
    fun crear(): AppData {
        val hoy = Fechas.hoy()
        val ayer = Fechas.hoyMasDias(-1)
        val enCincoDias = Fechas.hoyMasDias(5)
        val periodo = hoy.take(7)

        val usuarios = listOf(
            Usuario(
                id = "u1",
                nombre = "Administradora General",
                email = "admin@edificio.pe",
                password = "admin123",
                rol = Rol.ADMIN,
                depto = "301",
            ),
            Usuario(
                id = "u2",
                nombre = "Juan Conserje",
                email = "conserje@edificio.pe",
                password = "conserje123",
                rol = Rol.CONSERJE,
            ),
            Usuario(
                id = "u3",
                nombre = "María Torres",
                email = "propietario@edificio.pe",
                password = "propietario123",
                rol = Rol.PROPIETARIO,
                depto = "101",
            ),
            Usuario(
                id = "u4",
                nombre = "Carlos Ruiz",
                email = "cruiz@edificio.pe",
                password = "propietario123",
                rol = Rol.PROPIETARIO,
                depto = "102",
            ),
            Usuario(
                id = "u5",
                nombre = "Lucía Ramos",
                email = "inquilino@edificio.pe",
                password = "inquilino123",
                rol = Rol.INQUILINO,
                depto = "101",
            ),
        )

        val fichas = listOf(
            Ficha("101", "María Torres", "propietario@edificio.pe", "987 654 321", "1", "E-01", "Sí, 1 gato", "Pedro Torres · 999 111 222", "Depto. con vista al mar.", "Entregar paquetes en horario de oficina."),
            Ficha("102", "Carlos Ruiz", "cruiz@edificio.pe", "987 111 222", "1", "E-02", "No", "Ana Ruiz · 999 333 444", "", ""),
            Ficha("103", "Rosa Mendoza", "rosa.mendoza@correo.pe", "987 222 333", "0", "", "Sí, 1 perro pequeño", "Luis Mendoza · 999 555 666", "", ""),
            Ficha("104", "Jorge Salazar", "jsalazar@correo.pe", "987 333 444", "1", "E-03", "No", "", "", ""),
            Ficha("201", "Elena Paredes", "eparedes@correo.pe", "987 444 555", "1", "E-04", "No", "", "", ""),
            Ficha("202", "Miguel Chávez", "mchavez@correo.pe", "987 555 666", "0", "", "Sí, 2 gatos", "", "", ""),
            Ficha("203", "Sandra Vega", "svega@correo.pe", "987 666 777", "1", "E-05", "No", "", "", ""),
            Ficha("204", "Raúl Herrera", "rherrera@correo.pe", "987 777 888", "0", "", "No", "", "", ""),
            Ficha("301", "Administradora General", "admin@edificio.pe", "987 888 999", "1", "E-06", "No", "Administración · 999 000 111", "Departamento de la administración.", "Coordinar visitas con administración."),
            Ficha("302", "Patricia Núñez", "pnunez@correo.pe", "987 999 000", "0", "", "No", "", "", ""),
            Ficha("401", "Luis Cabrera", "lcabrera@correo.pe", "986 111 222", "1", "E-07", "Sí, 1 perro", "", "", ""),
            Ficha("402", "Verónica Ríos", "vrios@correo.pe", "986 222 333", "0", "", "No", "", "", ""),
        )

        val ocupados = setOf("101", "102", "103", "104", "201", "202", "203", "204", "301", "302")
        val integrantesDemo = mapOf(
            "101" to listOf(
                Triple("María Torres", "Propietario", "987 654 321"),
                Triple("Pedro Torres", "Cónyuge", "999 111 222"),
                Triple("Camila Torres", "Hijo/a", "999 111 333"),
            ),
            "102" to listOf(
                Triple("Carlos Ruiz", "Propietario", "987 111 222"),
                Triple("Ana Ruiz", "Cónyuge", "999 333 444"),
            ),
            "103" to listOf(
                Triple("Rosa Mendoza", "Propietario", "987 222 333"),
                Triple("Luis Mendoza", "Familiar", "999 555 666"),
                Triple("Sofía Mendoza", "Hijo/a", "999 555 777"),
            ),
        )
        var integranteId = 1000L
        val departamentos = fichas.map { ficha ->
            val miembros = integrantesDemo[ficha.numero] ?: listOf(
                Triple(ficha.propietario, "Propietario", ficha.telefono),
            )
            Departamento(
                numero = ficha.numero,
                propietario = ficha.propietario,
                ocupado = ficha.numero in ocupados,
                correo = ficha.correo,
                telefono = ficha.telefono,
                whatsapp = ficha.telefono,
                estacionamientos = ficha.estacionamientos.toIntOrNull() ?: 0,
                numerosEstacionamiento = ficha.estacionamientosNumero,
                mascotas = ficha.mascotas,
                contactoEmergencia = ficha.contactoEmergencia,
                infoAdicional = ficha.infoAdicional,
                recomendacionesConserjeria = ficha.recomendaciones,
                integrantes = miembros.mapIndexed { indice, (nombre, rol, telefono) ->
                    integranteId += 1
                    pe.condominio.app.data.model.Integrante(
                        id = integranteId,
                        nombre = nombre,
                        rolParentesco = rol,
                        correo = if (indice == 0) ficha.correo else "",
                        telefono = telefono,
                        whatsapp = telefono,
                        activo = true,
                    )
                },
            )
        }

        val inquilinos = listOf(
            Inquilino(
                id = 1,
                depto = "101",
                nombre = "Lucía Ramos",
                email = "inquilino@edificio.pe",
                password = "inquilino123",
                telefono = "986 333 444",
                whatsapp = "986 333 444",
                fechaInicio = Fechas.hoyMasDias(-10),
                fechaFin = Fechas.hoyMasDias(80),
                recomendaciones = "Recibe paquetes solo los sábados. No usar la parrilla sin avisar.",
                activo = true,
                usuarioId = "u5",
                creado = Fechas.ahora(),
            ),
        )

        val paquetes = listOf(
            Paquete(
                id = 1,
                depto = "101",
                remitente = "Amazon / Mercado Libre",
                descripcion = "Caja mediana",
                fecha = "$hoy 09:30",
                estado = EstadoPaquete.RECIBIDO,
                registradoPor = "Juan Conserje",
                tipo = pe.condominio.app.data.model.TipoPaquete.PAQUETE,
                destinatario = "María Torres",
            ),
            Paquete(
                id = 2,
                depto = "102",
                remitente = "Serpost",
                descripcion = "Sobre",
                fecha = "$ayer 16:10",
                estado = EstadoPaquete.ENTREGADO,
                registradoPor = "Juan Conserje",
                tipo = pe.condominio.app.data.model.TipoPaquete.CORRESPONDENCIA,
                destinatario = "Carlos Ruiz",
                entregadoEl = "$ayer 16:45",
            ),
        )

        val visitas = listOf(
            Visita(
                id = 1,
                visitante = "Ana Paredes",
                depto = "201",
                motivo = "Visita familiar",
                fecha = "$hoy 18:00",
                tipo = TipoAcceso.VISITA_RESIDENTE,
                estado = EstadoAcceso.EN_EDIFICIO,
                horaIngreso = "18:00",
                registradoPor = "Juan Conserje",
                autorizadoPor = "Elena Paredes",
                registradoPorRol = "conserje",
            ),
            Visita(
                id = 2,
                visitante = "Técnico de gasfitería",
                depto = "102",
                motivo = "Reparación de fuga",
                fecha = "$ayer 10:00",
                tipo = TipoAcceso.SERVICIO_LIMPIEZA_TECNICO,
                estado = EstadoAcceso.RETIRADO,
                horaIngreso = "10:00",
                horaSalida = "12:30",
                registradoPor = "Juan Conserje",
                autorizadoPor = "Ana Ruiz",
                registradoPorRol = "conserje",
            ),
            Visita(
                id = 3,
                visitante = "Delivery de farmacia",
                depto = "101",
                motivo = "Entrega de medicinas",
                fecha = "$hoy 20:00",
                tipo = TipoAcceso.VISITA_RESIDENTE,
                estado = EstadoAcceso.PROGRAMADO,
                programadoPara = "$hoy 20:00",
                registradoPor = "María Torres",
                autorizadoPor = "María Torres",
                registradoPorRol = "propietario",
            ),
        )

        val reservas = listOf(
            Reserva(
                id = 1,
                area = "Parrilla / Azotea",
                depto = "103",
                fecha = enCincoDias,
                hora = "17:00",
                horaFin = "22:00",
                estado = EstadoReserva.PENDIENTE,
                solicitaLimpieza = true,
            ),
            Reserva(
                id = 2,
                area = "Parrilla / Azotea",
                depto = "201",
                fecha = Fechas.hoyMasDias(-3),
                hora = "15:00",
                horaFin = "19:00",
                estado = EstadoReserva.CONFIRMADA,
                solicitaLimpieza = false,
            ),
        )

        val gastos = listOf(
            Gasto(
                id = 1,
                concepto = "Cuota diciembre 2026",
                categoria = "Cuota mensual",
                monto = 120.0,
                depto = "101",
                estado = EstadoGasto.PENDIENTE,
            ),
            Gasto(
                id = 2,
                concepto = "Cuota diciembre 2026",
                categoria = "Cuota mensual",
                monto = 120.0,
                depto = "102",
                estado = EstadoGasto.PAGADO,
            ),
            Gasto(
                id = 3,
                concepto = "Reparación bomba de agua",
                categoria = "Mantenimiento",
                monto = 450.0,
                depto = "—",
                estado = EstadoGasto.PENDIENTE,
            ),
        )

        val anuncios = listOf(
            Anuncio(
                id = 1,
                titulo = "Corte de agua programado",
                texto = "Martes 16, de 9:00 a 12:00 por mantenimiento.",
                fecha = hoy,
                autor = "Administradora",
            ),
        )

        val incidencias = listOf(
            Incidencia(
                id = 1,
                titulo = "Foco quemado pasillo 2° piso",
                depto = "Común",
                estado = EstadoIncidencia.ABIERTA,
                fecha = hoy,
                horaIncidencia = "09:15",
            ),
        )

        val medidores = listOf(
            Medidor(
                id = 1,
                periodo = periodo,
                tipo = TipoMedidor.AGUA_DEPTO,
                depto = "101",
                lecturaAnterior = 120.5,
                lecturaActual = 126.8,
                registradoPor = "Juan Conserje",
                fecha = hoy,
            ),
            Medidor(
                id = 2,
                periodo = periodo,
                tipo = TipoMedidor.AGUA_DEPTO,
                depto = "102",
                lecturaAnterior = 98.0,
                lecturaActual = 102.4,
                registradoPor = "Juan Conserje",
                fecha = hoy,
            ),
            Medidor(
                id = 3,
                periodo = periodo,
                tipo = TipoMedidor.AGUA_GENERAL,
                lecturaAnterior = 540.0,
                lecturaActual = 553.7,
                registradoPor = "Juan Conserje",
                fecha = hoy,
            ),
            Medidor(
                id = 4,
                periodo = periodo,
                tipo = TipoMedidor.LUZ_GENERAL,
                lecturaAnterior = 3120.0,
                lecturaActual = 3285.0,
                registradoPor = "Juan Conserje",
                fecha = hoy,
            ),
        )

        val directorio = listOf(
            Directorio(
                id = 1,
                nombre = "Restaurante El Muelle",
                categoria = "Restaurante",
                telefono = "987 100 200",
                whatsapp = "51987100200",
                direccion = "Malecón Punta Hermosa 120",
                notas = "Delivery hasta las 22:00.",
                tipo = TipoDirectorio.LOCAL_DELIVERY,
            ),
            Directorio(
                id = 2,
                nombre = "Bodega Doña Rosa",
                categoria = "Bodega",
                telefono = "987 200 300",
                whatsapp = "51987200300",
                direccion = "Av. Del Mar 455",
                notas = "Abre de 7:00 a 23:00.",
                tipo = TipoDirectorio.LOCAL_DELIVERY,
            ),
            Directorio(
                id = 3,
                nombre = "Farmacia San Pablo",
                categoria = "Farmacia",
                telefono = "987 300 400",
                whatsapp = "51987300400",
                direccion = "Av. Central 210",
                notas = "Delivery 24 horas.",
                tipo = TipoDirectorio.LOCAL_DELIVERY,
            ),
            Directorio(
                id = 4,
                nombre = "Gas Express",
                categoria = "Gas",
                telefono = "987 400 500",
                whatsapp = "51987400500",
                direccion = "Zona industrial",
                notas = "Balón de 10 kg.",
                tipo = TipoDirectorio.LOCAL_DELIVERY,
            ),
            Directorio(
                id = 5,
                nombre = "Servicio de limpieza Rosario",
                categoria = "Limpieza",
                telefono = "987 500 600",
                whatsapp = "",
                direccion = "",
                notas = "Coordinación y comisión vía conserjería.",
                tipo = TipoDirectorio.SERVICIO_HOGAR,
            ),
            Directorio(
                id = 6,
                nombre = "Gasfitería Técnica del Sur",
                categoria = "Gasfitería",
                telefono = "987 600 700",
                whatsapp = "",
                direccion = "",
                notas = "Atención de urgencias.",
                tipo = TipoDirectorio.SERVICIO_HOGAR,
            ),
        )

        val solicitudes = listOf(
            SolicitudServicio(
                id = 1,
                servicioId = 5,
                servicioNombre = "Servicio de limpieza Rosario",
                depto = "101",
                detalle = "Limpieza profunda de departamento de 3 dormitorios.",
                estado = EstadoSolicitud.PENDIENTE_CONTACTO,
                fecha = "$hoy 08:15",
                actualizado = "$hoy 08:15",
            ),
        )

        val inventario = listOf(
            InventarioItem(
                id = 1,
                nombre = "Taladro percutor",
                categoria = CategoriaInventario.HERRAMIENTAS_EQUIPOS,
                cantidad = 1,
                estadoFisico = EstadoFisico.BUENO,
                estadoReposicion = EstadoReposicion.DISPONIBLE,
                notas = "Con maletín y 2 brocas.",
            ),
            InventarioItem(
                id = 2,
                nombre = "Lejía 1 L",
                categoria = CategoriaInventario.INSUMOS_LIMPIEZA,
                cantidad = 2,
                estadoFisico = EstadoFisico.BUENO,
                estadoReposicion = EstadoReposicion.SE_ESTA_TERMINANDO,
                notas = "",
            ),
            InventarioItem(
                id = 3,
                nombre = "Foco LED 9 W",
                categoria = CategoriaInventario.PIEZAS_REPUESTOS,
                cantidad = 0,
                estadoFisico = EstadoFisico.BUENO,
                estadoReposicion = EstadoReposicion.POR_PEDIR,
                notas = "Reponer para pasillos.",
            ),
        )

        val compras = listOf(
            Compra(
                id = 1,
                tipo = TipoCompra.COMPRA_ADMIN,
                concepto = "Insumos de limpieza (lejía, detergente, paños)",
                monto = 85.50,
                fecha = "$ayer 11:20",
                estado = EstadoCompra.PAGADO,
                registradoPor = "Administradora General",
                pagadoPor = "Administradora General",
                fechaPago = "$ayer 11:25",
            ),
            Compra(
                id = 2,
                tipo = TipoCompra.REEMBOLSO_CONSERJE,
                concepto = "Focos LED para pasillos (6 unidades)",
                monto = 54.00,
                fecha = "$hoy 09:10",
                estado = EstadoCompra.POR_PAGAR,
                registradoPor = "Juan Conserje",
            ),
        )

        val checklistPlantilla = listOf(
            "Abrir portón y verificar acceso principal",
            "Barrer y limpiar áreas comunes y pasillos",
            "Revisar presión de agua y cuarto de bombas",
            "Revisar funcionamiento del ascensor",
            "Recoger y registrar paquetes / correspondencia",
            "Revisar focos e iluminación de pasillos",
            "Botar basura a contenedor / cuarto de residuos",
            "Cerrar portón y verificar chapas (turno noche)",
        )

        val eventos = listOf(
            Evento(
                id = 1,
                fecha = "$hoy 09:30",
                actor = "Juan Conserje",
                rol = "conserje",
                tipo = "Paquete",
                detalle = "Registró paquete para Depto. 101 (Amazon / Mercado Libre)",
            ),
        )

        return AppData(
            usuarios = usuarios,
            departamentos = departamentos,
            inquilinos = inquilinos,
            paquetes = paquetes,
            visitas = visitas,
            reservas = reservas,
            gastos = gastos,
            anuncios = anuncios,
            incidencias = incidencias,
            medidores = medidores,
            directorio = directorio,
            solicitudesServicio = solicitudes,
            inventario = inventario,
            compras = compras,
            checklistPlantilla = checklistPlantilla,
            checklistRegistros = emptyList<ChecklistRegistro>(),
            eventos = eventos,
        )
    }

    private data class Ficha(
        val numero: String,
        val propietario: String,
        val correo: String,
        val telefono: String,
        val estacionamientos: String,
        val estacionamientosNumero: String,
        val mascotas: String,
        val contactoEmergencia: String,
        val infoAdicional: String,
        val recomendaciones: String,
    )

    /** Útil para vistas previas y pruebas: un registro de checklist de ejemplo. */
    fun registroEjemplo(plantilla: List<String>): ChecklistRegistro = ChecklistRegistro(
        id = 999,
        fecha = Fechas.hoy(),
        turno = Turno.MANANA,
        encargado = "Juan Conserje",
        items = plantilla.mapIndexed { index, texto ->
            ChecklistItem(texto = texto, hecho = index < 2, hora = if (index < 2) "08:0$index" else null)
        },
        nota = "",
        estado = EstadoChecklist.EN_CURSO,
        creado = Fechas.ahora(),
    )
}
