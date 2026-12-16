package pe.condominio.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Fotos de incidencias (§5):
 * - Se capturan con la cámara del sistema (vía FileProvider) o el selector de galería.
 * - Se comprimen a máx. 1000 px de lado y JPEG calidad ~70.
 * - Se guardan como archivo en filesDir/photos; en la base solo se guarda el nombre.
 */
object PhotoManager {
    private const val MAX_DIM = 1000
    private const val CALIDAD_JPEG = 70

    fun directorioFotos(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

    fun archivoDeFoto(context: Context, archivo: String): File = File(directorioFotos(context), archivo)

    fun nuevoArchivoCamara(context: Context): File {
        val carpeta = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(carpeta, "captura_${System.currentTimeMillis()}.jpg")
    }

    fun uriParaArchivo(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    fun eliminarFoto(context: Context, archivo: String) {
        runCatching { archivoDeFoto(context, archivo).delete() }
    }

    /** Guarda una foto descargada de Supabase Storage en la caché local. */
    fun guardarBytes(context: Context, bytes: ByteArray, nombre: String): Boolean {
        val seguro = File(nombre).name
        if (seguro.isBlank()) return false
        return try {
            File(directorioFotos(context), seguro).writeBytes(bytes)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Comprime una imagen elegida de la galería (content://) y devuelve el nombre del archivo guardado. */
    fun comprimirDesdeUri(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM)
            }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null

            val orientacion = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            guardarBitmap(context, aplicarOrientacion(bitmap, orientacion))
        } catch (_: Exception) {
            null
        }
    }

    /** Comprime una captura temporal de la cámara y devuelve el nombre del archivo guardado. */
    fun comprimirDesdeArchivo(context: Context, origen: File): String? {
        if (!origen.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(origen.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM)
            }
            val bitmap = BitmapFactory.decodeFile(origen.absolutePath, opts) ?: return null
            val orientacion = runCatching {
                ExifInterface(origen).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            guardarBitmap(context, aplicarOrientacion(bitmap, orientacion))
        } catch (_: Exception) {
            null
        }
    }

    /** Miniatura muestreada para listas (no bloquea con imágenes de 1000 px). */
    fun cargarMiniatura(context: Context, archivo: String, tamanoMax: Int = 256): Bitmap? {
        val file = archivoDeFoto(context, archivo)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcularInSampleSize(bounds.outWidth, bounds.outHeight, tamanoMax)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    /** Imagen completa para el visor (lightbox). */
    fun cargarCompleta(context: Context, archivo: String): Bitmap? {
        val file = archivoDeFoto(context, archivo)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun calcularInSampleSize(ancho: Int, alto: Int, maximo: Int): Int {
        var sample = 1
        while (max(ancho, alto) / (sample * 2) >= maximo) sample *= 2
        return sample
    }

    private fun aplicarOrientacion(bitmap: Bitmap, orientacion: Int): Bitmap {
        val matrix = Matrix()
        when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            val rotado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotado !== bitmap) bitmap.recycle()
            rotado
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun guardarBitmap(context: Context, bitmap: Bitmap): String? {
        var final: Bitmap = bitmap
        val ladoMayor = max(bitmap.width, bitmap.height)
        if (ladoMayor > MAX_DIM) {
            val escala = MAX_DIM.toFloat() / ladoMayor
            val ancho = max(1, (bitmap.width * escala).roundToInt())
            val alto = max(1, (bitmap.height * escala).roundToInt())
            final = Bitmap.createScaledBitmap(bitmap, ancho, alto, true)
            if (final !== bitmap) bitmap.recycle()
        }

        val nombre = "inc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val destino = File(directorioFotos(context), nombre)
        return try {
            FileOutputStream(destino).use { salida ->
                if (!final.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)) {
                    destino.delete()
                    return null
                }
            }
            nombre
        } catch (_: Exception) {
            destino.delete()
            null
        } finally {
            if (!final.isRecycled) final.recycle()
        }
    }
}
