package pe.condominio.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.ArticuloReglamento
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.ChecklistItem
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.EstadoDano
import pe.condominio.app.data.model.EstadoEntrega
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoFisico
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.MantenimientoDetalle
import pe.condominio.app.data.model.MonedaLavanderia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.ReporteDano
import pe.condominio.app.data.model.SolicitudReposicion
import pe.condominio.app.data.model.TelefonoEmergencia
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudServicio
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.VinculoInventarioCompra
import pe.condominio.app.data.model.Visita
import pe.condominio.app.domain.cerrarPendientesDe
import pe.condominio.app.domain.codigosActivos
import pe.condominio.app.domain.conCantidadAgregada
import pe.condominio.app.domain.formatearMonto
import pe.condominio.app.domain.generarCodigoAcceso
import pe.condominio.app.domain.pendienteDe
import pe.condominio.app.domain.puedeAtenderSolicitudReposicion
import pe.condominio.app.domain.puedeCambiarA
import pe.condominio.app.domain.puedeSolicitarReposicion
import pe.condominio.app.domain.vinculoInventarioValido
import pe.condominio.app.domain.puedeAutorizarRecojoPaquete
import pe.condominio.app.domain.puedeConfirmarReservas
import pe.condominio.app.domain.puedeConfirmarRecepcionPaquete
import pe.condominio.app.domain.puedeGestionarReglamento
import pe.condominio.app.domain.puedeGestionarTelefonosEmergencia
import pe.condominio.app.domain.puedeLiquidarMonedasLavanderia
import pe.condominio.app.domain.puedeRegistrarMantenimientoDetalle
import pe.condominio.app.domain.puedeRegistrarMonedasLavanderia
import pe.condominio.app.domain.puedeReportarDanos
import pe.condominio.app.domain.puedeResolverDanos
import pe.condominio.app.domain.puedeCrearUsuarios
import pe.condominio.app.domain.puedeEditarPlantilla
import pe.condominio.app.domain.puedeGestionarCompras
import pe.condominio.app.domain.puedeGestionarDirectorio
import pe.condominio.app.domain.puedeGestionarGastos
import pe.condominio.app.domain.puedeGestionarInventario
import pe.condominio.app.domain.puedeGestionarPadron
import pe.condominio.app.domain.puedeGestionarPaquetes
import pe.condominio.app.domain.puedePublicarAnuncios
import pe.condominio.app.domain.puedePublicarMedidores
import pe.condominio.app.domain.puedeRegistrarEntregaReserva
import pe.condominio.app.domain.puedeRegistrarMedidores
import pe.condominio.app.domain.puedePreRegistrarVisitas
import pe.condominio.app.domain.puedeRegistrarReembolso
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.puedeResolverIncidencias
import pe.condominio.app.domain.puedeValidarIngreso
import pe.condominio.app.domain.puedeSolicitarServicios
import pe.condominio.app.domain.puedeVerChecklist
import pe.condominio.app.domain.vigente
import pe.condominio.app.domain.veTodoElEdificio
import pe.condominio.app.util.Fechas
import java.io.File

/**
 * Repositorio único del prototipo.
 *
 * - Mantiene el estado en [data] y la sesión activa en [sesion].
 * - Persiste todo en filesDir/condominio_db.json (equivalente al localStorage web).
 * - Valida permisos en cada acción (no solo oculta botones).
 * - Genera la bitácora automáticamente en cada operación.
 *
 * Para producción se reemplaza por Supabase/Postgres + Auth + Storage + RLS
 * manteniendo esta misma interfaz de operaciones.
 */
class CondominioRepository(context: Context) {
    private val appContext: Context = context.applicationContext
    private val archivoDb = File(appContext.filesDir, "condominio_db.json")
    private val prefs = appContext.getSharedPreferences("condominio_sesion", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _data = MutableStateFlow(cargarDatosIniciales())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _sesion = MutableStateFlow(cargarSesionInicial(_data.value))
    val sesion: StateFlow<Usuario?> = _sesion.asStateFlow()

    private var ultimoId: Long = maxOf(System.currentTimeMillis(), maxId(_data.value))

    /* ============ SESIÓN ============ */

    fun login(email: String, password: String): String? {
        val usuario = _data.value.usuarios.firstOrNull {
            it.email.equals(email.trim(), ignoreCase = true) && it.password == password
        } ?: return "Correo o contraseña incorrectos."

        if (usuario.rol == Rol.INQUILINO) {
            val inquilino = _data.value.inquilinos.firstOrNull {
                it.usuarioId == usuario.id || it.email.equals(usuario.email, ignoreCase = true)
            }
            if (inquilino == null || !inquilino.vigente()) {
                return "Tu acceso como inquilino temporal venció. Contacta al propietario."
            }
        }

        _sesion.value = usuario
        prefs.edit().putString("usuario_id", usuario.id).apply()
        registrarEvento("Acceso", "${usuario.nombre} (${usuario.rol.label}) inició sesión")
        persistir()
        return null
    }

    fun logout() {
        _sesion.value = null
        prefs.edit().remove("usuario_id").apply()
    }

    /**
     * Autoregistro: valida que el correo pertenezca a un propietario del padrón o a un
     * inquilino temporal vigente. No requiere que el conserje reparta claves.
     */
    fun registrarPropietario(nombre: String, email: String, password: String): String? {
        val correoLimpio = email.trim().lowercase()
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isBlank()) return "Ingresa tu nombre completo."
        if (correoLimpio.isBlank() || !correoLimpio.contains("@")) return "Ingresa un correo válido."
        if (password.length < 6) return "La contraseña debe tener al menos 6 caracteres."
        if (_data.value.usuarios.any { it.email.equals(correoLimpio, ignoreCase = true) }) {
            return "Ya existe una cuenta con ese correo. Inicia sesión."
        }

        val depto = _data.value.departamentos.firstOrNull {
            it.correo.equals(correoLimpio, ignoreCase = true)
        }
        val inquilino = _data.value.inquilinos.firstOrNull {
            it.email.equals(correoLimpio, ignoreCase = true) && it.vigente()
        }
        if (depto == null && inquilino == null) {
            return "Ese correo no figura en el padrón del edificio. Pide al conserje que te registre."
        }

        val usuario = Usuario(
            id = "u_${nextId()}",
            nombre = nombreLimpio,
            email = correoLimpio,
            password = password,
            rol = if (depto != null) Rol.PROPIETARIO else Rol.INQUILINO,
            depto = depto?.numero ?: inquilino?.depto,
        )
        actualizar { datos ->
            datos.copy(
                usuarios = datos.usuarios + usuario,
                departamentos = datos.departamentos.map {
                    if (it.numero == usuario.depto) it.copy(propietario = if (depto != null) nombreLimpio else it.propietario) else it
                },
                inquilinos = datos.inquilinos.map {
                    if (inquilino != null && it.id == inquilino.id) it.copy(usuarioId = usuario.id) else it
                },
            )
        }
        registrarEvento("Acceso", "Activó su cuenta de ${usuario.rol.label} ($correoLimpio)")
        persistir()

        _sesion.value = usuario
        prefs.edit().putString("usuario_id", usuario.id).apply()
        return null
    }

    /* ============ MI PERFIL ============ */

    fun actualizarPerfil(nombre: String, telefono: String): Boolean {
        val actual = _sesion.value ?: return false
        val nombreLimpio = nombre.trim().ifBlank { return false }
        val telefonoLimpio = telefono.trim().takeIf { it.isNotBlank() }
        val actualizado = actual.copy(
            nombre = nombreLimpio,
            telefono = telefonoLimpio,
            fotoVersion = System.currentTimeMillis(),
        )
        actualizar { datos ->
            datos.copy(usuarios = datos.usuarios.map { if (it.id == actual.id) actualizado else it })
        }
        _sesion.value = actualizado
        registrarEvento("Perfil", "${actual.nombre} actualizó sus datos personales")
        persistir()
        return true
    }

    fun actualizarFotoPerfil(archivo: String?): Boolean {
        val actual = _sesion.value ?: return false
        val actualizado = actual.copy(
            fotoArchivo = archivo,
            fotoUrl = archivo?.let { "local://$it" },
            fotoVersion = System.currentTimeMillis(),
        )
        actualizar { datos ->
            datos.copy(usuarios = datos.usuarios.map { if (it.id == actual.id) actualizado else it })
        }
        _sesion.value = actualizado
        registrarEvento("Perfil", "${actual.nombre} actualizó su foto de perfil")
        persistir()
        return true
    }

    fun cambiarPassword(actualPass: String, nueva: String): String? {
        val actual = _sesion.value ?: return "Sesión no disponible."
        if (nueva.length < 6) return "La nueva contraseña debe tener al menos 6 caracteres."
        if (actual.password.isNotEmpty() && actual.password != actualPass) {
            return "La contraseña actual no es correcta."
        }
        val actualizado = actual.copy(password = nueva)
        actualizar { datos ->
            datos.copy(usuarios = datos.usuarios.map { if (it.id == actual.id) actualizado else it })
        }
        _sesion.value = actualizado
        registrarEvento("Perfil", "${actual.nombre} cambió su contraseña")
        persistir()
        return null
    }

    /* ============ PADRÓN DE RESIDENTES ============ */

    fun guardarDepartamento(departamento: Departamento): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPadron()) return false
        val numero = departamento.numero.trim().ifBlank { return false }

        val existente = _data.value.departamentos.firstOrNull { it.numero == numero }
        val ficha = departamento.copy(
            numero = numero,
            integrantes = departamento.integrantes.map { integrante ->
                if (integrante.id == 0L) integrante.copy(id = nextId()) else integrante
            },
        )
        actualizar { datos ->
            val lista = if (existente == null) {
                datos.departamentos + ficha
            } else {
                datos.departamentos.map { if (it.numero == numero) ficha else it }
            }
            datos.copy(departamentos = lista.sortedBy { it.numero })
        }
        registrarEvento(
            "Padrón",
            if (existente == null) "Creó la ficha del Depto. $numero" else "Actualizó la ficha del Depto. $numero",
        )
        persistir()
        return true
    }

    fun crearInquilino(inquilino: Inquilino): Boolean {
        val usuario = _sesion.value ?: return false
        val depto = inquilino.depto.trim()
        if (depto.isBlank()) return false
        val permitido = when (usuario.rol) {
            Rol.ADMIN, Rol.CONSERJE -> true
            Rol.PROPIETARIO -> usuario.depto == depto
            else -> false
        }
        if (!permitido) return false
        if (inquilino.nombre.isBlank() || inquilino.email.isBlank()) return false
        if (inquilino.fechaInicio.isBlank() || inquilino.fechaFin.isBlank()) return false
        if (inquilino.fechaFin < inquilino.fechaInicio) return false

        val id = nextId()
        val nuevoUsuario = if (_data.value.usuarios.none {
                it.email.equals(inquilino.email.trim(), ignoreCase = true)
            }
        ) {
            Usuario(
                id = "u_inq_$id",
                nombre = inquilino.nombre.trim(),
                email = inquilino.email.trim().lowercase(),
                password = inquilino.password.ifBlank { "inquilino123" },
                rol = Rol.INQUILINO,
                depto = depto,
            )
        } else {
            null
        }

        val registro = inquilino.copy(
            id = id,
            depto = depto,
            email = inquilino.email.trim().lowercase(),
            activo = true,
            usuarioId = nuevoUsuario?.id,
            creado = Fechas.ahora(),
        )
        actualizar { datos ->
            datos.copy(
                inquilinos = datos.inquilinos + registro,
                usuarios = if (nuevoUsuario != null) datos.usuarios + nuevoUsuario else datos.usuarios,
            )
        }
        registrarEvento(
            "Inquilino",
            "Registró inquilino temporal en Depto. $depto: ${registro.nombre} (${registro.fechaInicio} → ${registro.fechaFin})",
        )
        persistir()
        return true
    }

    fun desactivarInquilino(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        val inquilino = _data.value.inquilinos.firstOrNull { it.id == id } ?: return false
        val permitido = when (usuario.rol) {
            Rol.ADMIN, Rol.CONSERJE -> true
            Rol.PROPIETARIO -> usuario.depto == inquilino.depto
            else -> false
        }
        if (!permitido) return false

        actualizar { datos ->
            datos.copy(
                inquilinos = datos.inquilinos.map {
                    if (it.id == id) it.copy(activo = false) else it
                },
                usuarios = datos.usuarios.filterNot { u ->
                    u.id == inquilino.usuarioId || (u.rol == Rol.INQUILINO && u.email.equals(inquilino.email, true))
                },
            )
        }
        if (_sesion.value?.email.equals(inquilino.email, ignoreCase = true)) logout()
        registrarEvento("Inquilino", "Desactivó el acceso del inquilino ${inquilino.nombre} (Depto. ${inquilino.depto})")
        persistir()
        return true
    }

    /**
     * Creación manual de cuentas por staff (admin o conserje).
     * En el prototipo local incluye la contraseña; en Supabase usa la RPC segura.
     */
    fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: Rol,
        depto: String?,
    ): Boolean {
        val actual = _sesion.value ?: return false
        if (!actual.rol.puedeCrearUsuarios()) return false
        if (actual.rol == Rol.CONSERJE && rol == Rol.ADMIN) return false
        val nombreLimpio = nombre.trim().ifBlank { return false }
        val correoLimpio = email.trim().lowercase()
        if (!correoLimpio.contains("@")) return false
        if (password.length < 6) return false
        if (_data.value.usuarios.any { it.email.equals(correoLimpio, ignoreCase = true) }) return false
        val deptoLimpio = depto?.trim()?.takeIf { it.isNotBlank() }
        if (rol == Rol.PROPIETARIO || rol == Rol.INQUILINO) {
            if (deptoLimpio == null || _data.value.departamentos.none { it.numero == deptoLimpio }) return false
        }

        val usuario = Usuario(
            id = "u_${nextId()}",
            nombre = nombreLimpio,
            email = correoLimpio,
            password = password,
            rol = rol,
            depto = deptoLimpio,
        )
        actualizar { datos ->
            datos.copy(
                usuarios = datos.usuarios + usuario,
                departamentos = datos.departamentos.map {
                    if (rol == Rol.PROPIETARIO && it.numero == deptoLimpio) {
                        it.copy(propietario = nombreLimpio, correo = correoLimpio)
                    } else {
                        it
                    }
                },
            )
        }
        registrarEvento("Usuario", "Creó cuenta manual (${rol.label}) para $correoLimpio")
        persistir()
        return true
    }

    /* ============ PAQUETES ============ */

    fun registrarPaquete(
        depto: String,
        tipo: TipoPaquete,
        destinatario: String,
        remitente: String,
        descripcion: String,
        foto: FotoIncidencia? = null,
        condicion: CondicionPaquete = CondicionPaquete.NO_PERECIBLE,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val deptoLimpio = depto.trim().ifBlank { return false }
        val destinatarioLimpio = destinatario.trim().ifBlank { return false }
        val remLimpio = remitente.trim().ifBlank { return false }
        val descLimpia = descripcion.trim()

        val paquete = Paquete(
            id = nextId(),
            depto = deptoLimpio,
            remitente = remLimpio,
            descripcion = descLimpia,
            fecha = Fechas.ahora(),
            estado = EstadoPaquete.RECIBIDO,
            registradoPor = usuario.nombre,
            foto = foto,
            tipo = tipo,
            destinatario = destinatarioLimpio,
            condicion = condicion,
        )
        actualizar { it.copy(paquetes = it.paquetes + paquete) }
        registrarEvento(
            "Paquete",
            "Registró ${tipo.label.lowercase()} (${condicion.label}) para Depto. $deptoLimpio ($remLimpio) · destinatario: $destinatarioLimpio",
        )
        persistir()
        return true
    }

    /** El propietario indica quién recogerá su paquete (integrante, inquilino o tercero). */
    fun autorizarRecojoPaquete(id: Long, personaRecoge: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeAutorizarRecojoPaquete()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (usuario.depto != paquete.depto) return false
        if (paquete.estado == EstadoPaquete.ENTREGADO) return false
        val persona = personaRecoge.trim().ifBlank { return false }

        actualizar { datos ->
            datos.copy(
                paquetes = datos.paquetes.map {
                    if (it.id == id) it.copy(
                        personaRecoge = persona,
                        autorizadoRecojoPor = usuario.nombre,
                        fechaAutorizacionRecojo = Fechas.ahora(),
                    ) else it
                },
            )
        }
        registrarEvento("Paquete", "${usuario.nombre} autorizó recojo del paquete del Depto. ${paquete.depto}: $persona")
        persistir()
        return true
    }

    /** El propietario/inquilino destinatario confirma que recibió su paquete. */
    fun confirmarRecepcionPaquete(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeConfirmarRecepcionPaquete()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (usuario.depto != paquete.depto) return false
        if (paquete.confirmadoPorResidente) return true

        actualizar { datos ->
            datos.copy(
                paquetes = datos.paquetes.map {
                    if (it.id == id) it.copy(
                        confirmadoPorResidente = true,
                        fechaConfirmacion = Fechas.ahora(),
                        confirmadoPorNombre = usuario.nombre,
                    ) else it
                },
            )
        }
        registrarEvento(
            "Paquete",
            "El residente ${usuario.nombre} confirmó recepción del ${paquete.tipo.label.lowercase()} del Depto. ${paquete.depto}",
        )
        persistir()
        return true
    }

    fun entregarPaquete(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (paquete.estado == EstadoPaquete.ENTREGADO) return true

        actualizar { datos ->
            datos.copy(
                paquetes = datos.paquetes.map {
                    if (it.id == id) it.copy(
                        estado = EstadoPaquete.ENTREGADO,
                        entregadoEl = Fechas.ahora(),
                    ) else it
                },
            )
        }
        registrarEvento("Paquete", "Entregó paquete del Depto. ${paquete.depto} (${paquete.remitente})")
        persistir()
        return true
    }

    /* ============ CONTROL DE ACCESOS ============ */

    fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso = TipoAcceso.VISITA_RESIDENTE,
        autorizadoPor: String = "",
        fotoDocumento: FotoIncidencia? = null,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val nombre = visitante.trim().ifBlank { return false }
        val deptoLimpio = depto.trim().ifBlank { return false }

        val visita = Visita(
            id = nextId(),
            visitante = nombre,
            depto = deptoLimpio,
            motivo = motivo.trim(),
            fecha = Fechas.ahora(),
            tipo = tipo,
            estado = EstadoAcceso.EN_EDIFICIO,
            horaIngreso = Fechas.horaActual(),
            registradoPor = usuario.nombre,
            autorizadoPor = autorizadoPor.trim(),
            registradoPorRol = usuario.rol.label,
            fotoDocumento = fotoDocumento,
        )
        actualizar { it.copy(visitas = it.visitas + visita) }
        registrarEvento("Acceso", "Ingreso de $nombre (${tipo.label}) al Depto. $deptoLimpio")
        persistir()
        return true
    }

    /** Propietario/inquilino (o staff) pre-registra una visita o servicio programado. */
    fun preRegistrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        programadoPara: String,
    ): String? {
        val usuario = _sesion.value ?: return null
        if (!usuario.rol.puedePreRegistrarVisitas()) return null
        val nombre = visitante.trim().ifBlank { return null }
        val deptoFinal = if (usuario.rol.veTodoElEdificio()) {
            depto.trim().ifBlank { return null }
        } else {
            usuario.depto ?: return null
        }
        val autoriza = autorizadoPor.trim().ifBlank { return null }
        val programado = programadoPara.trim().ifBlank { return null }
        if (usuario.rol == Rol.PROPIETARIO || usuario.rol == Rol.INQUILINO) {
            if (deptoFinal != usuario.depto) return null
        }
        val codigo = generarCodigoAcceso(_data.value.visitas.codigosActivos())

        val visita = Visita(
            id = nextId(),
            visitante = nombre,
            depto = deptoFinal,
            motivo = motivo.trim(),
            fecha = programado,
            tipo = tipo,
            estado = EstadoAcceso.PROGRAMADO,
            horaIngreso = "",
            registradoPor = usuario.nombre,
            autorizadoPor = autoriza,
            programadoPara = programado,
            registradoPorRol = usuario.rol.label,
            codigoAcceso = codigo,
        )
        actualizar { it.copy(visitas = it.visitas + visita) }
        registrarEvento(
            "Acceso",
            "Pre-registró ${tipo.label.lowercase()} programado: $nombre · Depto. $deptoFinal · $programado " +
                "(autoriza $autoriza) · Pase rápido $codigo",
        )
        persistir()
        return codigo
    }

    /** El conserje valida el ingreso de una visita pre-registrada (con foto opcional del DNI). */
    fun validarIngreso(id: Long, fotoDocumento: FotoIncidencia? = null): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeValidarIngreso()) return false
        val visita = _data.value.visitas.firstOrNull { it.id == id } ?: return false
        if (visita.estado != EstadoAcceso.PROGRAMADO) return false

        actualizar { datos ->
            datos.copy(
                visitas = datos.visitas.map {
                    if (it.id == id) it.copy(
                        estado = EstadoAcceso.EN_EDIFICIO,
                        horaIngreso = Fechas.horaActual(),
                        fotoDocumento = fotoDocumento ?: it.fotoDocumento,
                    ) else it
                },
            )
        }
        registrarEvento(
            "Acceso",
            "Validó ingreso de ${visita.visitante} (${visita.tipo.label}) al Depto. ${visita.depto}" +
                if (fotoDocumento != null) " · documento fotografiado" else "",
        )
        persistir()
        return true
    }

    fun marcarSalida(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val visita = _data.value.visitas.firstOrNull { it.id == id } ?: return false
        if (visita.estado == EstadoAcceso.RETIRADO) return true

        val salida = Fechas.horaActual()
        actualizar { datos ->
            datos.copy(
                visitas = datos.visitas.map {
                    if (it.id == id) it.copy(estado = EstadoAcceso.RETIRADO, horaSalida = salida) else it
                },
            )
        }
        registrarEvento("Acceso", "Salida de ${visita.visitante} del Depto. ${visita.depto} ($salida)")
        persistir()
        return true
    }

    /* ============ RESERVAS ============ */

    fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        solicitaLimpieza: Boolean,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val deptoFinal = when (usuario.rol) {
            Rol.PROPIETARIO, Rol.INQUILINO -> usuario.depto ?: return false
            else -> depto.trim().ifBlank { return false }
        }
        if (area.isBlank() || fecha.isBlank() || horaInicio.isBlank() || horaFin.isBlank()) return false
        if (area.trim() !in Catalogos.areasComunes) return false
        if (horaFin <= horaInicio) return false

        val reserva = Reserva(
            id = nextId(),
            area = area.trim(),
            depto = deptoFinal,
            fecha = fecha.trim(),
            hora = horaInicio.trim(),
            horaFin = horaFin.trim(),
            estado = EstadoReserva.PENDIENTE,
            solicitaLimpieza = solicitaLimpieza,
        )
        actualizar { it.copy(reservas = it.reservas + reserva) }
        registrarEvento(
            "Reserva",
            "Solicitó reserva: ${reserva.area} · Depto. $deptoFinal · ${reserva.fecha} " +
                "${reserva.hora}–${reserva.horaFin}${if (solicitaLimpieza) " · pidió limpieza" else ""}",
        )
        persistir()
        return true
    }

    fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeConfirmarReservas()) return false
        val reserva = _data.value.reservas.firstOrNull { it.id == id } ?: return false
        if (reserva.estado == estado) return true
        if (reserva.estado != EstadoReserva.PENDIENTE) return false

        actualizar { datos ->
            datos.copy(
                reservas = datos.reservas.map {
                    if (it.id == id) it.copy(estado = estado) else it
                },
            )
        }
        registrarEvento(
            "Reserva",
            "${reserva.estado.label} → ${estado.label}: ${reserva.area} · Depto. ${reserva.depto}",
        )
        persistir()
        return true
    }

    fun registrarEntregaReserva(
        id: Long,
        estadoEntrega: EstadoEntrega,
        fotos: List<FotoIncidencia>,
        observaciones: String,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarEntregaReserva()) return false
        val reserva = _data.value.reservas.firstOrNull { it.id == id } ?: return false
        if (reserva.estado != EstadoReserva.CONFIRMADA) return false

        actualizar { datos ->
            datos.copy(
                reservas = datos.reservas.map {
                    if (it.id == id) it.copy(
                        estadoEntrega = estadoEntrega,
                        observacionesEntrega = observaciones.trim(),
                        fotosEntrega = fotos,
                        entregaReportadaPor = usuario.nombre,
                        entregaEl = Fechas.ahora(),
                    ) else it
                },
            )
        }
        registrarEvento(
            "Reserva",
            "Reportó entrega de ${reserva.area} (Depto. ${reserva.depto}): ${estadoEntrega.label} · ${fotos.size} foto(s)",
        )
        persistir()
        return true
    }

    /* ============ GASTOS Y CUOTAS ============ */

    fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val conceptoLimpio = concepto.trim().ifBlank { return false }
        if (categoria.isBlank() || monto <= 0.0) return false
        val deptoFinal = depto.trim().ifBlank { Catalogos.SIN_DEPTO }

        val gasto = Gasto(
            id = nextId(),
            concepto = conceptoLimpio,
            categoria = categoria.trim(),
            monto = monto,
            depto = deptoFinal,
            estado = EstadoGasto.PENDIENTE,
        )
        actualizar { it.copy(gastos = it.gastos + gasto) }
        registrarEvento(
            "Gasto",
            "Creó cargo \"$conceptoLimpio\" S/ ${formatearMonto(monto)} · Depto. $deptoFinal",
        )
        persistir()
        return true
    }

    fun marcarPagado(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val gasto = _data.value.gastos.firstOrNull { it.id == id } ?: return false
        if (gasto.estado == EstadoGasto.PAGADO) return true

        actualizar { datos ->
            datos.copy(
                gastos = datos.gastos.map {
                    if (it.id == id) it.copy(estado = EstadoGasto.PAGADO) else it
                },
            )
        }
        registrarEvento("Pago", "Pendiente → Pagado: ${gasto.concepto} · Depto. ${gasto.depto}")
        persistir()
        return true
    }

    /* ============ ANUNCIOS ============ */

    fun publicarAnuncio(titulo: String, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedePublicarAnuncios()) return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val textoLimpio = texto.trim().ifBlank { return false }

        val anuncio = Anuncio(
            id = nextId(),
            titulo = tituloLimpio,
            texto = textoLimpio,
            fecha = Fechas.hoy(),
            autor = usuario.nombre,
        )
        actualizar { it.copy(anuncios = it.anuncios + anuncio) }
        registrarEvento("Anuncio", "Publicó anuncio: $tituloLimpio")
        persistir()
        return true
    }

    /* ============ INCIDENCIAS Y FOTOS ============ */

    fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        horaIncidencia: String,
        fotos: List<FotoIncidencia>,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (usuario.rol == Rol.CONSERJE) return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val lugar = ubicacion.trim().ifBlank { "Común" }
        val horaLimpia = horaIncidencia.trim().ifBlank { return false }

        val incidencia = Incidencia(
            id = nextId(),
            titulo = tituloLimpio,
            depto = lugar,
            estado = EstadoIncidencia.PENDIENTE,
            fecha = Fechas.hoy(),
            fotos = fotos.toList(),
            horaIncidencia = horaLimpia,
            reportadoPorId = usuario.id,
            reportadoPorNombre = usuario.nombre,
            deptoReportante = usuario.depto.orEmpty(),
        )
        actualizar { it.copy(incidencias = it.incidencias + incidencia) }
        val sufijo = if (fotos.isNotEmpty()) " con ${fotos.size} foto(s)" else ""
        registrarEvento("Incidencia", "Reportó incidencia: $tituloLimpio ($lugar) a las $horaLimpia$sufijo")
        persistir()
        return true
    }

    fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (usuario.rol == Rol.CONSERJE) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        val esSuya = usuario.rol == Rol.ADMIN || incidencia.reportadoPorId == usuario.id ||
            (usuario.depto != null && incidencia.deptoReportante == usuario.depto)
        if (!esSuya) return false

        actualizar { datos ->
            datos.copy(
                incidencias = datos.incidencias.map {
                    if (it.id == id) it.copy(fotos = it.fotos + foto) else it
                },
            )
        }
        registrarEvento("Incidencia", "Agregó foto(s) a incidencia: ${incidencia.titulo}")
        persistir()
        return true
    }

    /** Solo el administrador cambia el estado de una incidencia. */
    fun cambiarEstadoIncidencia(id: Long, estado: EstadoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverIncidencias()) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        if (incidencia.estado == estado) return true

        val anterior = incidencia.estado
        actualizar { datos ->
            datos.copy(
                incidencias = datos.incidencias.map {
                    if (it.id == id) it.copy(estado = estado) else it
                },
            )
        }
        registrarEvento(
            "Incidencia",
            "${anterior.label} → ${estado.label}: ${incidencia.titulo} · Depto. ${incidencia.depto}",
        )
        persistir()
        return true
    }

    /* ============ MEDIDORES Y CONSUMOS ============ */

    fun guardarMedidor(medidor: Medidor): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMedidores()) return false
        if (medidor.periodo.isBlank()) return false
        if (medidor.tipo == TipoMedidor.AGUA_DEPTO && medidor.depto.isNullOrBlank()) return false
        if (medidor.lecturaActual < 0) return false

        val anterior = medidor.lecturaAnterior ?: _data.value.medidores
            .filter { it.id != medidor.id && it.tipo == medidor.tipo && it.depto == medidor.depto }
            .maxByOrNull { it.id }
            ?.lecturaActual

        val registro = medidor.copy(
            id = if (medidor.id == 0L) nextId() else medidor.id,
            lecturaAnterior = anterior,
            registradoPor = medidor.registradoPor.ifBlank { usuario.nombre },
            fecha = medidor.fecha.ifBlank { Fechas.ahora() },
        )
        actualizar { datos ->
            val existe = datos.medidores.any { it.id == registro.id }
            datos.copy(
                medidores = if (existe) {
                    datos.medidores.map { if (it.id == registro.id) registro else it }
                } else {
                    datos.medidores + registro
                },
            )
        }
        registrarEvento(
            "Medidor",
            "Registró lectura ${registro.tipo.label} ${registro.depto ?: "general"} · ${registro.periodo}: " +
                "${registro.lecturaActual}",
        )
        persistir()
        return true
    }

    fun publicarMedidor(id: Long, costo: Double?, notas: String, generarCargo: Boolean): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedePublicarMedidores()) return false
        val medidor = _data.value.medidores.firstOrNull { it.id == id } ?: return false
        val costoFinal = costo?.takeIf { it > 0.0 }

        actualizar { datos ->
            datos.copy(
                medidores = datos.medidores.map {
                    if (it.id == id) it.copy(costo = costoFinal, notas = notas.trim(), publicado = true) else it
                },
            )
        }
        if (generarCargo && costoFinal != null && !medidor.depto.isNullOrBlank()) {
            crearGasto(
                concepto = "${medidor.tipo.label} ${medidor.periodo}",
                categoria = if (medidor.tipo == TipoMedidor.LUZ_GENERAL) "Consumo de luz" else "Consumo de agua",
                monto = costoFinal,
                depto = medidor.depto,
            )
        }
        registrarEvento(
            "Medidor",
            "Publicó ${medidor.tipo.label} ${medidor.depto ?: "general"} ${medidor.periodo}" +
                (costoFinal?.let { " · S/ ${formatearMonto(it)}" } ?: ""),
        )
        persistir()
        return true
    }

    /* ============ DIRECTORIO Y SERVICIOS ============ */

    fun guardarDirectorio(item: Directorio): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        if (item.nombre.isBlank() || item.categoria.isBlank()) return false

        val registro = item.copy(
            id = if (item.id == 0L) nextId() else item.id,
            nombre = item.nombre.trim(),
            categoria = item.categoria.trim(),
        )
        actualizar { datos ->
            val existe = datos.directorio.any { it.id == registro.id }
            datos.copy(
                directorio = if (existe) {
                    datos.directorio.map { if (it.id == registro.id) registro else it }
                } else {
                    datos.directorio + registro
                },
            )
        }
        registrarEvento("Directorio", "Guardó contacto: ${registro.nombre} (${registro.tipo.label})")
        persistir()
        return true
    }

    fun eliminarDirectorio(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        val item = _data.value.directorio.firstOrNull { it.id == id } ?: return false
        actualizar { datos -> datos.copy(directorio = datos.directorio.filterNot { it.id == id }) }
        registrarEvento("Directorio", "Eliminó contacto: ${item.nombre}")
        persistir()
        return true
    }

    /* ============ REGLAMENTO Y POLÍTICAS DE CONVIVENCIA ============ */

    fun guardarArticuloReglamento(articulo: ArticuloReglamento): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarReglamento()) return false
        val seccion = articulo.seccion.trim().ifBlank { "General" }
        val titulo = articulo.titulo.trim().ifBlank { return false }
        val contenido = articulo.contenido.trim().ifBlank { return false }
        val registro = articulo.copy(
            id = if (articulo.id == 0L) nextId() else articulo.id,
            seccion = seccion,
            titulo = titulo,
            contenido = contenido,
            orden = if (articulo.orden == 0) (_data.value.reglamento.maxOfOrNull { it.orden } ?: 0) + 1 else articulo.orden,
            actualizado = Fechas.ahora(),
        )
        actualizar { datos ->
            val existe = datos.reglamento.any { it.id == registro.id }
            datos.copy(
                reglamento = if (existe) {
                    datos.reglamento.map { if (it.id == registro.id) registro else it }
                } else {
                    datos.reglamento + registro
                },
            )
        }
        registrarEvento("Reglamento", "Guardó artículo: ${registro.titulo}")
        persistir()
        return true
    }

    fun eliminarArticuloReglamento(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarReglamento()) return false
        val articulo = _data.value.reglamento.firstOrNull { it.id == id } ?: return false
        actualizar { datos -> datos.copy(reglamento = datos.reglamento.filterNot { it.id == id }) }
        registrarEvento("Reglamento", "Eliminó artículo: ${articulo.titulo}")
        persistir()
        return true
    }

    /* ============ TELÉFONOS DE EMERGENCIA ============ */

    fun guardarTelefonoEmergencia(telefono: TelefonoEmergencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarTelefonosEmergencia()) return false
        val nombre = telefono.nombre.trim().ifBlank { return false }
        val numero = telefono.telefono.trim().ifBlank { return false }
        val registro = telefono.copy(
            id = if (telefono.id == 0L) nextId() else telefono.id,
            nombre = nombre,
            telefono = numero,
            orden = if (telefono.orden == 0) (_data.value.telefonosEmergencia.maxOfOrNull { it.orden } ?: 0) + 1 else telefono.orden,
        )
        actualizar { datos ->
            val existe = datos.telefonosEmergencia.any { it.id == registro.id }
            datos.copy(
                telefonosEmergencia = if (existe) {
                    datos.telefonosEmergencia.map { if (it.id == registro.id) registro else it }
                } else {
                    datos.telefonosEmergencia + registro
                },
            )
        }
        registrarEvento("Emergencias", "Guardó teléfono: ${registro.nombre}")
        persistir()
        return true
    }

    fun eliminarTelefonoEmergencia(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarTelefonosEmergencia()) return false
        val telefono = _data.value.telefonosEmergencia.firstOrNull { it.id == id } ?: return false
        actualizar { datos -> datos.copy(telefonosEmergencia = datos.telefonosEmergencia.filterNot { it.id == id }) }
        registrarEvento("Emergencias", "Eliminó teléfono: ${telefono.nombre}")
        persistir()
        return true
    }

    /* ============ MONEDAS DE LAVANDERÍA ============ */

    fun registrarMonedasLavanderia(depto: String, cantidad: Int, notas: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMonedasLavanderia()) return false
        val deptoLimpio = depto.trim().ifBlank { return false }
        if (cantidad <= 0) return false
        if (_data.value.departamentos.none { it.numero == deptoLimpio }) return false
        val registro = MonedaLavanderia(
            id = nextId(),
            depto = deptoLimpio,
            cantidad = cantidad,
            fecha = Fechas.ahora(),
            notas = notas.trim(),
            registradoPor = usuario.nombre,
        )
        actualizar { datos -> datos.copy(monedasLavanderia = datos.monedasLavanderia + registro) }
        registrarEvento("Lavandería", "Registró $cantidad moneda(s) para Depto. $deptoLimpio")
        persistir()
        return true
    }

    /** El admin liquida las monedas pendientes del depto y genera la cuota en Gastos. */
    fun liquidarMonedasLavanderia(depto: String, precioPorMoneda: Double): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeLiquidarMonedasLavanderia()) return false
        if (precioPorMoneda <= 0.0) return false
        val pendientes = _data.value.monedasLavanderia.filter { it.depto == depto && !it.liquidado }
        if (pendientes.isEmpty()) return false
        val totalMonedas = pendientes.sumOf { it.cantidad }
        val monto = totalMonedas * precioPorMoneda
        val gastoId = nextId()
        val ahora = Fechas.ahora()
        val gasto = Gasto(
            id = gastoId,
            concepto = "Lavandería · $totalMonedas moneda(s) · Depto. $depto",
            categoria = "Lavandería",
            monto = monto,
            depto = depto,
            estado = EstadoGasto.PENDIENTE,
        )
        actualizar { datos ->
            datos.copy(
                gastos = datos.gastos + gasto,
                monedasLavanderia = datos.monedasLavanderia.map { moneda ->
                    if (moneda.depto == depto && !moneda.liquidado) {
                        moneda.copy(
                            precioUnitario = precioPorMoneda,
                            liquidado = true,
                            liquidadoEl = ahora,
                            liquidadoPor = usuario.nombre,
                            gastoId = gastoId,
                        )
                    } else moneda
                },
            )
        }
        registrarEvento(
            "Lavandería",
            "Liquidó $totalMonedas moneda(s) del Depto. $depto · S/ ${formatearMonto(monto)} (cuota generada)",
        )
        persistir()
        return true
    }

    /* ============ LUMINARIAS DAÑADAS / OBJETOS AVERIADOS ============ */

    fun reportarDano(objeto: String, ubicacion: String, descripcion: String, foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeReportarDanos()) return false
        val objetoLimpio = objeto.trim().ifBlank { return false }
        val ubicacionLimpia = ubicacion.trim().ifBlank { return false }
        if (foto.archivo.isBlank()) return false
        val reporte = ReporteDano(
            id = nextId(),
            objeto = objetoLimpio,
            ubicacion = ubicacionLimpia,
            descripcion = descripcion.trim(),
            foto = foto,
            estado = EstadoDano.REPORTADO,
            fechaReporte = Fechas.ahora(),
            reportadoPor = usuario.nombre,
            creado = Fechas.ahoraIso(),
        )
        actualizar { datos -> datos.copy(reportesDanos = datos.reportesDanos + reporte) }
        registrarEvento("Daños", "Reportó daño: $objetoLimpio ($ubicacionLimpia) con foto")
        persistir()
        return true
    }

    fun marcarDanoReparado(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverDanos()) return false
        val reporte = _data.value.reportesDanos.firstOrNull { it.id == id } ?: return false
        if (reporte.estado == EstadoDano.REPARADO) return true
        actualizar { datos ->
            datos.copy(
                reportesDanos = datos.reportesDanos.map {
                    if (it.id == id) it.copy(
                        estado = EstadoDano.REPARADO,
                        fechaReparacion = Fechas.ahora(),
                        reparadoPor = usuario.nombre,
                    ) else it
                },
            )
        }
        registrarEvento("Daños", "Marcó como REPARADO: ${reporte.objeto} (${reporte.ubicacion})")
        persistir()
        return true
    }

    /* ============ MANTENIMIENTOS TÉCNICOS DETALLADOS ============ */

    fun registrarMantenimientoDetalle(
        categoria: String,
        servicio: String,
        detalle: String,
        fecha: String,
        proximaRecarga: String,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMantenimientoDetalle()) return false
        if (servicio.isBlank()) return false
        val fechaLimpia = fecha.trim().ifBlank { Fechas.hoy() }
        if (servicio == "EXTINTORES_RECARGA") {
            if (detalle.isBlank() || proximaRecarga.isBlank()) return false
        }
        val registro = MantenimientoDetalle(
            id = nextId(),
            categoria = categoria.trim(),
            servicio = servicio.trim(),
            detalle = detalle.trim(),
            fecha = fechaLimpia,
            proximaRecarga = if (servicio == "EXTINTORES_RECARGA") proximaRecarga.trim() else "",
            registradoPor = usuario.nombre,
        )
        actualizar { datos -> datos.copy(mantenimientosDetalle = datos.mantenimientosDetalle + registro) }
        registrarEvento("Mantenimientos", "Registró visita técnica: ${servicio} ($fechaLimpia)")
        persistir()
        return true
    }

    fun solicitarServicio(servicioId: Long, depto: String, detalle: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeSolicitarServicios()) return false
        val servicio = _data.value.directorio.firstOrNull { it.id == servicioId } ?: return false
        val deptoFinal = if (usuario.rol.veTodoElEdificio()) {
            depto.trim().ifBlank { usuario.depto ?: return false }
        } else {
            usuario.depto ?: return false
        }
        if (detalle.isBlank()) return false

        val solicitud = SolicitudServicio(
            id = nextId(),
            servicioId = servicio.id,
            servicioNombre = servicio.nombre,
            depto = deptoFinal,
            detalle = detalle.trim(),
            estado = EstadoSolicitud.PENDIENTE_CONTACTO,
            fecha = Fechas.ahora(),
            actualizado = Fechas.ahora(),
        )
        actualizar { it.copy(solicitudesServicio = it.solicitudesServicio + solicitud) }
        registrarEvento("Servicio", "Solicitó ${servicio.nombre} para Depto. $deptoFinal")
        persistir()
        return true
    }

    fun cambiarEstadoSolicitud(id: Long, estado: EstadoSolicitud): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        val solicitud = _data.value.solicitudesServicio.firstOrNull { it.id == id } ?: return false
        actualizar { datos ->
            datos.copy(
                solicitudesServicio = datos.solicitudesServicio.map {
                    if (it.id == id) it.copy(estado = estado, actualizado = Fechas.ahora()) else it
                },
            )
        }
        registrarEvento(
            "Servicio",
            "Solicitud #$id (${solicitud.servicioNombre}) → ${estado.label}",
        )
        persistir()
        return true
    }

    /* ============ INVENTARIO ============ */

    fun guardarInventario(item: InventarioItem): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarInventario()) return false
        if (item.nombre.isBlank()) return false

        val registro = item.copy(
            id = if (item.id == 0L) nextId() else item.id,
            nombre = item.nombre.trim(),
            cantidad = item.cantidad.coerceAtLeast(0),
        )
        actualizar { datos ->
            val existe = datos.inventario.any { it.id == registro.id }
            datos.copy(
                inventario = if (existe) {
                    datos.inventario.map { if (it.id == registro.id) registro else it }
                } else {
                    datos.inventario + registro
                },
            )
        }
        registrarEvento("Inventario", "Guardó ítem: ${registro.nombre} (${registro.categoria.label})")
        persistir()
        return true
    }

    fun eliminarInventario(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarInventario()) return false
        val item = _data.value.inventario.firstOrNull { it.id == id } ?: return false
        actualizar { datos -> datos.copy(inventario = datos.inventario.filterNot { it.id == id }) }
        registrarEvento("Inventario", "Eliminó ítem: ${item.nombre}")
        persistir()
        return true
    }

    fun crearSolicitudReposicion(item: InventarioItem, cantidadSolicitada: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeSolicitarReposicion()) return false
        if (cantidadSolicitada <= 0) return false
        val actual = _data.value.inventario.firstOrNull { it.id == item.id } ?: return false
        if (actual.estadoReposicion != EstadoReposicion.POR_PEDIR) return false
        if (_data.value.solicitudesReposicion.pendienteDe(actual) != null) return false

        val solicitud = SolicitudReposicion(
            id = nextId(),
            itemId = actual.id,
            nombreProducto = actual.nombre,
            categoria = actual.categoria,
            fotoUrl = actual.foto?.storagePath ?: actual.foto?.archivo,
            cantidadSolicitada = cantidadSolicitada,
            fecha = Fechas.ahora(),
            estado = EstadoSolicitudReposicion.PENDIENTE,
            solicitadoPorId = usuario.id,
            solicitadoPorNombre = usuario.nombre,
            foto = actual.foto,
        )
        actualizar { it.copy(solicitudesReposicion = it.solicitudesReposicion + solicitud) }
        registrarEvento("Inventario", "Solicitó reposición: ${actual.nombre} × $cantidadSolicitada")
        persistir()
        return true
    }

    fun actualizarEstadoSolicitudReposicion(id: Long, estado: EstadoSolicitudReposicion): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeAtenderSolicitudReposicion()) return false
        val solicitud = _data.value.solicitudesReposicion.firstOrNull { it.id == id } ?: return false
        if (!solicitud.puedeCambiarA(estado)) return false

        actualizar { datos ->
            datos.copy(
                solicitudesReposicion = datos.solicitudesReposicion.map {
                    if (it.id == id) it.copy(estado = estado) else it
                },
            )
        }
        registrarEvento(
            "Inventario",
            "Solicitud de reposición #$id (${solicitud.nombreProducto}) → ${estado.label}",
        )
        persistir()
        return true
    }

    /* ============ COMPRAS Y REEMBOLSOS ============ */

    fun registrarCompra(
        compra: Compra,
        vinculoInventario: VinculoInventarioCompra = VinculoInventarioCompra.Ninguno,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val esAdmin = usuario.rol.puedeGestionarCompras()
        val esReembolso = usuario.rol.puedeRegistrarReembolso()
        if (!esAdmin && !esReembolso) return false
        if (compra.concepto.isBlank() || compra.monto <= 0.0) return false
        if (esReembolso && !esAdmin && compra.tipo != TipoCompra.REEMBOLSO_CONSERJE) return false

        val aplicaInventario = esReembolso && !esAdmin &&
            compra.tipo == TipoCompra.REEMBOLSO_CONSERJE &&
            vinculoInventario != VinculoInventarioCompra.Ninguno
        if (vinculoInventario != VinculoInventarioCompra.Ninguno && !aplicaInventario) return false
        if (aplicaInventario && !vinculoInventarioValido(vinculoInventario, _data.value.inventario)) {
            return false
        }

        val registro = compra.copy(
            id = nextId(),
            concepto = compra.concepto.trim(),
            fecha = compra.fecha.ifBlank { Fechas.ahora() },
            estado = if (compra.tipo == TipoCompra.COMPRA_ADMIN) EstadoCompra.PAGADO else EstadoCompra.POR_PAGAR,
            registradoPor = usuario.nombre,
            pagadoPor = if (compra.tipo == TipoCompra.COMPRA_ADMIN) usuario.nombre else null,
            fechaPago = if (compra.tipo == TipoCompra.COMPRA_ADMIN) Fechas.ahora() else null,
        )
        var detalleInventario: String? = null
        actualizar { datos ->
            var inventario = datos.inventario
            var solicitudes = datos.solicitudesReposicion
            if (aplicaInventario) {
                when (val vinculo = vinculoInventario) {
                    is VinculoInventarioCompra.SumarExistente -> {
                        val actual = inventario.firstOrNull { it.id == vinculo.itemId }
                        if (actual != null) {
                            inventario = inventario.map {
                                if (it.id == actual.id) actual.conCantidadAgregada(vinculo.cantidad) else it
                            }
                            solicitudes = solicitudes.cerrarPendientesDe(actual.id, actual.nombre)
                            detalleInventario = "${actual.nombre} +${vinculo.cantidad}"
                        }
                    }
                    is VinculoInventarioCompra.CrearNuevo -> {
                        val nuevo = InventarioItem(
                            id = nextId(),
                            nombre = registro.concepto,
                            categoria = vinculo.categoria,
                            cantidad = vinculo.cantidad,
                            estadoFisico = EstadoFisico.BUENO,
                            estadoReposicion = EstadoReposicion.DISPONIBLE,
                            foto = registro.fotoProducto,
                            notas = "Ingresado desde compra de reembolso.",
                        )
                        inventario = inventario + nuevo
                        solicitudes = solicitudes.cerrarPendientesDe(nuevo.id, nuevo.nombre)
                        detalleInventario = "${nuevo.nombre} +${vinculo.cantidad}"
                    }
                    VinculoInventarioCompra.Ninguno -> Unit
                }
            }
            datos.copy(
                compras = datos.compras + registro,
                inventario = inventario,
                solicitudesReposicion = solicitudes,
            )
        }
        registrarEvento(
            "Compra",
            "Registró ${registro.tipo.label}: ${registro.concepto} · S/ ${formatearMonto(registro.monto)}",
        )
        detalleInventario?.let { registrarEvento("Inventario", "Ingreso por reembolso: $it") }
        persistir()
        return true
    }

    fun actualizarPagoCompra(
        id: Long,
        voucher: String,
        numeroOperacion: String,
        pagado: Boolean,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val compra = _data.value.compras.firstOrNull { it.id == id } ?: return false
        val permitido = usuario.rol.puedeGestionarCompras() ||
            (usuario.rol == Rol.CONSERJE && compra.tipo == TipoCompra.REEMBOLSO_CONSERJE)
        if (!permitido) return false

        actualizar { datos ->
            datos.copy(
                compras = datos.compras.map {
                    if (it.id == id) it.copy(
                        voucher = voucher.trim(),
                        numeroOperacion = numeroOperacion.trim(),
                        estado = if (pagado) EstadoCompra.PAGADO else it.estado,
                        pagadoPor = if (pagado) usuario.nombre else it.pagadoPor,
                        fechaPago = if (pagado) Fechas.ahora() else it.fechaPago,
                    ) else it
                },
            )
        }
        registrarEvento(
            "Compra",
            "Actualizó ${compra.tipo.label} #$id" + if (pagado) " → Pagado" else " (datos de pago)",
        )
        persistir()
        return true
    }

    /* ============ CHECKLIST DIARIO ============ */

    fun iniciarTurno(fecha: String, turno: Turno): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val fechaLimpia = fecha.trim().ifBlank { return false }
        if (_data.value.checklistRegistros.any { it.fecha == fechaLimpia && it.turno == turno }) return true

        val registro = ChecklistRegistro(
            id = nextId(),
            fecha = fechaLimpia,
            turno = turno,
            encargado = usuario.nombre,
            items = _data.value.checklistPlantilla.map { ChecklistItem(texto = it, id = nextId()) },
            nota = "",
            estado = EstadoChecklist.EN_CURSO,
            creado = Fechas.ahora(),
        )
        actualizar { it.copy(checklistRegistros = it.checklistRegistros + registro) }
        registrarEvento("Checklist", "Inició checklist ${turno.label} del $fechaLimpia")
        persistir()
        return true
    }

    fun toggleChecklistItem(registroId: Long, indice: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false
        val item = registro.items.getOrNull(indice) ?: return false

        val ahoraHecho = !item.hecho
        val nuevoItem = item.copy(
            hecho = ahoraHecho,
            hora = if (ahoraHecho) Fechas.horaActual() else null,
        )
        val nuevosItems = registro.items.toMutableList().also { it[indice] = nuevoItem }
        val actualizado = registro.copy(items = nuevosItems)

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) actualizado else it
                },
            )
        }
        if (ahoraHecho && nuevosItems.isNotEmpty() && nuevosItems.all { it.hecho }) {
            registrarEvento(
                "Checklist",
                "Completó todas las tareas del turno ${registro.turno.label} (${registro.fecha})",
            )
        }
        persistir()
        return true
    }

    fun guardarNotaChecklist(registroId: Long, nota: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) it.copy(nota = nota) else it
                },
            )
        }
        registrarEvento(
            "Checklist",
            "Actualizó nota del turno ${registro.turno.label} (${registro.fecha}): ${nota.take(80)}",
        )
        persistir()
        return true
    }

    fun finalizarTurno(registroId: Long, nota: String?): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        val actualizado = registro.copy(
            nota = nota ?: registro.nota,
            estado = EstadoChecklist.FINALIZADO,
            cerradoPor = usuario.nombre,
            cerradoEl = Fechas.ahora(),
        )
        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) actualizado else it
                },
            )
        }
        registrarEvento(
            "Checklist",
            "Finalizó turno ${registro.turno.label} del ${registro.fecha} " +
                "(${registro.items.count { it.hecho }}/${registro.items.size} tareas)",
        )
        persistir()
        return true
    }

    fun agregarFuncionPlantilla(texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeEditarPlantilla()) return false
        val funcion = texto.trim().ifBlank { return false }

        actualizar { it.copy(checklistPlantilla = it.checklistPlantilla + funcion) }
        registrarEvento("Checklist", "Agregó función a la plantilla: $funcion")
        persistir()
        return true
    }

    /** Agrega un ítem al turno actual (permitido incluso si el turno ya fue finalizado). */
    fun agregarItemChecklist(registroId: Long, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val limpio = texto.trim().ifBlank { return false }

        val nuevo = ChecklistItem(texto = limpio, hecho = false, id = nextId())
        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) it.copy(items = it.items + nuevo) else it
                },
            )
        }
        registrarEvento("Checklist", "Agregó tarea al turno ${registro.turno.label}: $limpio")
        persistir()
        return true
    }

    /** Edita el texto de un ítem del turno, en cualquier momento. */
    fun editarItemChecklist(registroId: Long, indice: Int, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val limpio = texto.trim().ifBlank { return false }
        val item = registro.items.getOrNull(indice) ?: return false

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map { actual ->
                    if (actual.id != registroId) actual
                    else actual.copy(
                        items = actual.items.mapIndexed { i, original ->
                            if (i == indice) original.copy(texto = limpio) else original
                        },
                    )
                },
            )
        }
        registrarEvento("Checklist", "Editó tarea del turno ${registro.turno.label}: \"${item.texto}\" → \"$limpio\"")
        persistir()
        return true
    }

    /** Quita un ítem del turno, en cualquier momento. */
    fun eliminarItemChecklist(registroId: Long, indice: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val item = registro.items.getOrNull(indice) ?: return false

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map { actual ->
                    if (actual.id != registroId) actual
                    else actual.copy(items = actual.items.filterIndexed { i, _ -> i != indice })
                },
            )
        }
        registrarEvento("Checklist", "Quitó tarea del turno ${registro.turno.label}: ${item.texto}")
        persistir()
        return true
    }

    /* ============ INTERNOS ============ */

    private fun actualizar(transformacion: (AppData) -> AppData) {
        _data.value = transformacion(_data.value)
    }

    private fun registrarEvento(
        tipo: String,
        detalle: String,
        actor: String? = null,
        rol: String? = null,
    ) {
        val usuario = _sesion.value
        val evento = Evento(
            id = nextId(),
            fecha = Fechas.ahora(),
            actor = actor ?: usuario?.nombre ?: "—",
            rol = rol ?: usuario?.rol?.label ?: "—",
            tipo = tipo,
            detalle = detalle,
        )
        _data.value = _data.value.copy(eventos = _data.value.eventos + evento)
    }

    private fun nextId(): Long {
        val ahora = System.currentTimeMillis()
        ultimoId = maxOf(ahora, ultimoId + 1)
        return ultimoId
    }

    private fun cargarDatosIniciales(): AppData {
        val guardado = if (archivoDb.exists()) {
            runCatching { json.decodeFromString<AppData>(archivoDb.readText()) }.getOrNull()
        } else {
            null
        }
        if (guardado != null && guardado.usuarios.isNotEmpty()) return guardado

        val demo = SeedData.crear()
        guardarDatos(demo)
        return demo
    }

    private fun cargarSesionInicial(datos: AppData): Usuario? {
        val id = prefs.getString("usuario_id", null) ?: return null
        return datos.usuarios.firstOrNull { it.id == id }
    }

    private fun persistir() {
        guardarDatos(_data.value)
    }

    private fun guardarDatos(datos: AppData) {
        runCatching {
            val texto = json.encodeToString(datos)
            val temporal = File(appContext.filesDir, "condominio_db.json.tmp")
            temporal.writeText(texto)
            if (archivoDb.exists()) archivoDb.delete()
            if (!temporal.renameTo(archivoDb)) {
                archivoDb.writeText(texto)
                temporal.delete()
            }
        }
    }

    private fun maxId(datos: AppData): Long = listOfNotNull(
        datos.paquetes.maxOfOrNull { it.id },
        datos.visitas.maxOfOrNull { it.id },
        datos.reservas.maxOfOrNull { it.id },
        datos.gastos.maxOfOrNull { it.id },
        datos.anuncios.maxOfOrNull { it.id },
        datos.incidencias.maxOfOrNull { it.id },
        datos.medidores.maxOfOrNull { it.id },
        datos.directorio.maxOfOrNull { it.id },
        datos.solicitudesServicio.maxOfOrNull { it.id },
        datos.inventario.maxOfOrNull { it.id },
        datos.compras.maxOfOrNull { it.id },
        datos.solicitudesReposicion.maxOfOrNull { it.id },
        datos.inquilinos.maxOfOrNull { it.id },
        datos.checklistRegistros.maxOfOrNull { it.id },
        datos.departamentos.flatMap { it.integrantes }.maxOfOrNull { it.id },
        datos.checklistRegistros.flatMap { it.items }.maxOfOrNull { it.id },
        datos.eventos.maxOfOrNull { it.id },
        datos.reglamento.maxOfOrNull { it.id },
        datos.telefonosEmergencia.maxOfOrNull { it.id },
        datos.monedasLavanderia.maxOfOrNull { it.id },
        datos.reportesDanos.maxOfOrNull { it.id },
        datos.mantenimientosDetalle.maxOfOrNull { it.id },
    ).maxOrNull() ?: 0L
}
