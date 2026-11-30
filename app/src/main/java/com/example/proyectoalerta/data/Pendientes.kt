package com.example.proyectoalerta.data

import android.content.Context

class Pendientes(context: Context) {
    private val prefs = context.getSharedPreferences("pendientes_alertas", Context.MODE_PRIVATE)

    fun leer(): List<String> = (prefs.getString("cola", "") ?: "").split("\n").filter { it.isNotBlank() }

    fun guardar(linea: String) {
        prefs.edit().putString("cola", (leer() + linea).joinToString("\n")).apply()
    }

    /** 'enviar' devuelve true si el dato llegó bien. Lo que falle queda pendiente. */
    fun sincronizar(enviar: (String) -> Boolean) {
        val restantes = leer().filterNot { enviar(it) }
        prefs.edit().putString("cola", restantes.joinToString("\n")).apply()
    }
}