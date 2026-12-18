package pe.condominio.app.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import pe.condominio.app.MainActivity
import pe.condominio.app.R

/**
 * Notificaciones y alarmas locales para el módulo privado del conserje.
 * Todo se programa en el propio dispositivo con AlarmManager; no requiere backend.
 */
object AlarmasLocales {
    const val CANAL = "conserje_alertas"
    const val EXTRA_ID = "alarma_id"
    const val EXTRA_TITULO = "alarma_titulo"
    const val EXTRA_TEXTO = "alarma_texto"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CANAL) == null) {
                val channel = NotificationChannel(
                    CANAL,
                    "Alertas del conserje",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Recordatorios de llaves de paso, cisternas y mantenimientos."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /** Programa (o reprograma) una notificación local para el momento indicado. */
    fun programar(context: Context, id: Long, titulo: String, texto: String, disparaEl: String): Boolean {
        val instante = Fechas.parseFechaHora(disparaEl) ?: return false
        val cuando = instante.toEpochMilli()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = pendingIntent(context, id, titulo, texto)
        return try {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cancelar(context: Context, id: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = PendingIntent.getBroadcast(
            context,
            requestCode(id),
            Intent(context, AlarmaReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendiente != null) {
            manager.cancel(pendiente)
            pendiente.cancel()
        }
    }

    fun notificarAhora(context: Context, id: Long, titulo: String, texto: String) {
        crearCanal(context)
        val abrirApp = PendingIntent.getActivity(
            context,
            requestCode(id),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrirApp)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(requestCode(id), notificacion)
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS: se omite silenciosamente.
        }
    }

    private fun pendingIntent(context: Context, id: Long, titulo: String, texto: String): PendingIntent {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITULO, titulo)
            putExtra(EXTRA_TEXTO, texto)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestCode(id: Long): Int = (id and 0x7FFFFFFF).toInt()
}

/** Recibe la alarma del sistema y muestra la notificación local. */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmasLocales.EXTRA_ID, 0L)
        val titulo = intent.getStringExtra(AlarmasLocales.EXTRA_TITULO) ?: "Recordatorio de conserjería"
        val texto = intent.getStringExtra(AlarmasLocales.EXTRA_TEXTO) ?: ""
        AlarmasLocales.notificarAhora(context, id, titulo, texto)
    }
}
