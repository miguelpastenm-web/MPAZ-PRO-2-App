package cl.duoc.mpazpro.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk

/**
 * Contexto de prueba con SharedPreferences en memoria (en JVM no existe el real).
 * Guarda textos, enteros, booleanos y conjuntos de texto, que es lo que usa ConfiguracionEvaluacion.
 */
fun contextoConPreferenciasEnMemoria(): Context {
    val almacen = mutableMapOf<String, Any?>()
    val editor = mockk<SharedPreferences.Editor>()
    every { editor.putString(any(), any()) } answers { almacen[firstArg()] = secondArg<String?>(); editor }
    every { editor.putInt(any(), any()) } answers { almacen[firstArg()] = secondArg<Int>(); editor }
    every { editor.putBoolean(any(), any()) } answers { almacen[firstArg()] = secondArg<Boolean>(); editor }
    every { editor.putStringSet(any(), any()) } answers { almacen[firstArg()] = secondArg<Set<String>?>(); editor }
    every { editor.apply() } just Runs

    val prefs = mockk<SharedPreferences>()
    every { prefs.edit() } returns editor
    every { prefs.getString(any(), any()) } answers { almacen[firstArg()] as String? ?: secondArg() }
    every { prefs.getInt(any(), any()) } answers { almacen[firstArg()] as Int? ?: secondArg() }
    every { prefs.getBoolean(any(), any()) } answers { almacen[firstArg()] as Boolean? ?: secondArg() }
    @Suppress("UNCHECKED_CAST")
    every { prefs.getStringSet(any(), any()) } answers { almacen[firstArg()] as Set<String>? ?: secondArg() }

    val contexto = mockk<Context>()
    every { contexto.applicationContext } returns contexto
    every { contexto.getSharedPreferences(any(), any()) } returns prefs
    return contexto
}
