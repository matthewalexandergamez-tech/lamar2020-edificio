package pe.condominio.app.domain

import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Visita
import kotlin.random.Random

/** Contacto del departamento con WhatsApp válido para avisos operativos. */
data class ContactoWhatsApp(
    val nombre: String,
    val numero: String,
)

/**
 * Códigos de acceso de pases rápidos que siguen activos (programados o dentro del edificio).
 * Los pases retirados liberan su código para futuros pre-registros.
 */
fun List<Visita>.codigosActivos(): Set<String> = asSequence()
    .filter { it.estado == EstadoAcceso.PROGRAMADO || it.estado == EstadoAcceso.EN_EDIFICIO }
    .map { it.codigoAcceso.trim() }
    .filter { it.length == 4 && it.all(Char::isDigit) }
    .toSet()

/** Genera un código numérico de 4 dígitos que no esté ocupado por otro pase activo. */
fun generarCodigoAcceso(ocupados: Set<String>, random: Random = Random.Default): String {
    val usados = ocupados.filter { it.length == 4 && it.all(Char::isDigit) }.toSet()
    require(usados.size < 10000) { "No hay códigos de acceso de 4 dígitos disponibles" }
    while (true) {
        val codigo = random.nextInt(10000).toString().padStart(4, '0')
        if (codigo !in usados) return codigo
    }
}

/**
 * Busca el WhatsApp del propietario o del inquilino vigente del departamento.
 * Si se indica [nombrePreferido] (destinatario del paquete o autorizador de la visita),
 * se prioriza su número antes de caer al resto de contactos del departamento.
 */
fun pe.condominio.app.data.model.AppData.contactoWhatsAppDe(
    depto: String,
    nombrePreferido: String = "",
): ContactoWhatsApp? {
    val ficha = departamento(depto)
    val integrantes = integrantesDe(depto)
    val inquilino = inquilinoVigenteDe(depto)
    val buscado = nombrePreferido.trim()

    fun conNumero(valor: String): Boolean = valor.any { it.isDigit() }

    fun contacto(nombre: String, whatsapp: String): ContactoWhatsApp =
        ContactoWhatsApp(nombre.trim().ifBlank { "residente" }, whatsapp.trim())

    val candidatos = buildList {
        if (buscado.isNotBlank()) {
            integrantes.firstOrNull {
                it.nombre.trim().equals(buscado, ignoreCase = true) && conNumero(it.whatsapp)
            }?.let { add(contacto(it.nombre, it.whatsapp)) }
            inquilino?.takeIf {
                it.nombre.trim().equals(buscado, ignoreCase = true) && conNumero(it.whatsapp)
            }?.let { add(contacto(it.nombre, it.whatsapp)) }
        }
        integrantes.firstOrNull {
            it.rolParentesco.trim().equals("Propietario", ignoreCase = true) && conNumero(it.whatsapp)
        }?.let { add(contacto(it.nombre, it.whatsapp)) }
        ficha?.takeIf { conNumero(it.whatsapp) }?.let { add(contacto(it.propietario, it.whatsapp)) }
        inquilino?.takeIf { conNumero(it.whatsapp) }?.let { add(contacto(it.nombre, it.whatsapp)) }
        integrantes.firstOrNull { conNumero(it.whatsapp) }?.let { add(contacto(it.nombre, it.whatsapp)) }
    }
    return candidatos.firstOrNull()
}

/** Mensaje prellenado para avisar al residente que llegó un paquete o correspondencia. */
fun mensajeAvisoPaquete(
    nombre: String,
    tipo: TipoPaquete,
    condicion: CondicionPaquete,
    depto: String,
): String {
    val saludo = nombre.trim().ifBlank { "residente" }
    val condicionTexto = if (condicion == CondicionPaquete.PERECIBLE) "Perecible" else "No perecible"
    return "Hola $saludo, te informamos desde portería de La Mar 2020 que acaba de llegar un " +
        "${tipo.label} ($condicionTexto) para el Depto. ${depto.trim()}."
}

/** Mensaje prellenado para avisar al residente que su visita está en recepción. */
fun mensajeAvisoVisita(nombre: String, visitante: String, depto: String): String {
    val saludo = nombre.trim().ifBlank { "residente" }
    return "Hola $saludo, está en recepción de La Mar 2020 ${visitante.trim()} solicitando ingreso " +
        "al Depto. ${depto.trim()}. ¿Confirmas su pase?"
}

/** Mensaje para compartir el pase rápido con el invitado. */
fun mensajePaseRapido(
    visitante: String,
    depto: String,
    tipo: String,
    programadoPara: String,
    autorizadoPor: String,
    codigo: String,
): String = buildString {
    appendLine("Hola ${visitante.trim()}, te comparto tu pase rápido para La Mar 2020.")
    appendLine("Código de acceso: $codigo")
    appendLine("Departamento: ${depto.trim()}")
    appendLine("Tipo: $tipo")
    if (programadoPara.isNotBlank()) appendLine("Programado: $programadoPara")
    if (autorizadoPor.isNotBlank()) appendLine("Autoriza: $autorizadoPor")
    append("Preséntalo en portería; el conserje verificará tu documento antes de tu ingreso.")
}

fun mensajePaseRapido(visita: Visita): String = mensajePaseRapido(
    visitante = visita.visitante,
    depto = visita.depto,
    tipo = visita.tipo.label,
    programadoPara = visita.programadoPara.ifBlank { visita.fecha },
    autorizadoPor = visita.autorizadoPor,
    codigo = visita.codigoAcceso,
)
