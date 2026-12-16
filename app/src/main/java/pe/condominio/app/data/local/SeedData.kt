package pe.condominio.app.data.local

import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.ChecklistItem
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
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

        val usuarios = listOf(
            Usuario(
                id = "u1",
                nombre = "Administradora General",
                email = "admin@edificio.pe",
                password = "admin123",
                rol = Rol.ADMIN,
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
        )

        val ocupados = setOf("101", "102", "103", "104", "201", "202", "203", "204", "301", "302")
        val departamentos = listOf(
            "101", "102", "103", "104", "201", "202", "203", "204", "301", "302", "401", "402",
        ).map { numero ->
            Departamento(
                numero = numero,
                propietario = usuarios.firstOrNull { it.depto == numero }?.nombre ?: "—",
                ocupado = numero in ocupados,
            )
        }

        val paquetes = listOf(
            Paquete(
                id = 1,
                depto = "101",
                remitente = "Amazon / Mercado Libre",
                descripcion = "Caja mediana",
                fecha = "$hoy 09:30",
                estado = EstadoPaquete.RECIBIDO,
                registradoPor = "Juan Conserje",
            ),
            Paquete(
                id = 2,
                depto = "102",
                remitente = "Serpost",
                descripcion = "Sobre",
                fecha = "$ayer 16:10",
                estado = EstadoPaquete.ENTREGADO,
                registradoPor = "Juan Conserje",
            ),
        )

        val visitas = listOf(
            Visita(
                id = 1,
                visitante = "Ana Paredes",
                depto = "201",
                motivo = "Visita familiar",
                fecha = "$hoy 18:00",
            ),
        )

        val reservas = listOf(
            Reserva(
                id = 1,
                area = "Sala de usos múltiples",
                depto = "103",
                fecha = enCincoDias,
                hora = "17:00",
                estado = EstadoReserva.PENDIENTE,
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
            paquetes = paquetes,
            visitas = visitas,
            reservas = reservas,
            gastos = gastos,
            anuncios = anuncios,
            incidencias = incidencias,
            checklistPlantilla = checklistPlantilla,
            checklistRegistros = emptyList<ChecklistRegistro>(),
            eventos = eventos,
        )
    }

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
