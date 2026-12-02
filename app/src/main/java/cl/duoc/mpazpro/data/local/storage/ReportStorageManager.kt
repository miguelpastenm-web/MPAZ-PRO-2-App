package cl.duoc.mpazpro.data.local.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Gestor utilitario de almacenamiento interno y exportacion de archivos
 *
 * Utiliza context.filesDir para persistencia interna privada bajo el sandbox de Android/Linux
 * sin requerir permisos peligrosos en el manifiesto.
 */
object ReportStorageManager {

    /**
     * Guarda el reporte en el almacenamiento interno privado de la aplicacion (context.filesDir)
     * No requiere permisos peligrosos como WRITE_EXTERNAL_STORAGE.
     */
    fun guardarEnAlmacenamientoInterno(
        context: Context,
        nombreArchivo: String,
        contenido: String
    ): Result<File> {
        return runCatching {

            val nombreBase = nombreArchivo.trim()

            require(nombreBase.isNotEmpty()) {
                "El nombre del archivo no puede estar vacío."
            }

            require(
                !nombreBase.contains("/") &&
                        !nombreBase.contains("\\") &&
                        nombreBase != "." &&
                        nombreBase != ".."
            ) {
                "El nombre del archivo contiene caracteres no permitidos."
            }

            val nombreLimpio = if (
                nombreBase.endsWith(".json", ignoreCase = true) ||
                nombreBase.endsWith(".txt", ignoreCase = true)
            ) {
                nombreBase
            } else {
                "$nombreBase.json"
            }

            val archivo = File(context.filesDir, nombreLimpio)
            FileOutputStream(archivo).use { output ->
                output.write(contenido.toByteArray(Charsets.UTF_8))
            }
            archivo
        }
    }

    /**
     * Exporta el contenido a una ubicacion elegida por el usuario mediante SAF (Storage Access Framework)
     */
    fun exportarConSAF(
        context: Context,
        uri: Uri,
        contenido: String
    ): Result<Boolean> {
        return runCatching {
            // Abrimos el archivo seleccionado por el usuario.
            val outputStream = context.contentResolver
                .openOutputStream(uri, "wt")
                ?: error("No se pudo abrir el archivo para exportar.")

            // Escribimos el contenido y cerramos el archivo.
            outputStream.use { archivo ->
                archivo.write(contenido.toByteArray(Charsets.UTF_8))
                archivo.flush()
            }

            // Confirmamos que la escritura terminó.
            true
        }
    }
}
