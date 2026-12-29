package pe.condominio.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Apertura de WhatsApp mediante enlaces wa.me con mensaje prellenado. */
object WhatsApp {
    /**
     * Deja el número en formato internacional para wa.me.
     * Los celulares peruanos de 9 dígitos (empiezan por 9) reciben el prefijo 51.
     */
    fun normalizarNumero(texto: String): String {
        val digitos = texto.filter { it.isDigit() }
        return when {
            digitos.isBlank() -> ""
            digitos.startsWith("51") && digitos.length >= 11 -> digitos
            digitos.length == 9 -> "51$digitos"
            else -> digitos
        }
    }

    /** Abre un chat de WhatsApp con [numero] y el [mensaje] prellenado. */
    fun abrir(context: Context, numero: String, mensaje: String): Boolean {
        val normalizado = normalizarNumero(numero)
        if (normalizado.isBlank()) return false
        val url = "https://wa.me/$normalizado?text=${Uri.encode(mensaje)}"
        return lanzar(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    /** Abre el selector de contactos de WhatsApp para compartir un pase rápido. */
    fun compartir(context: Context, mensaje: String): Boolean {
        val url = "https://wa.me/?text=${Uri.encode(mensaje)}"
        return lanzar(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun lanzar(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
