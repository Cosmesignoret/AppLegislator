package com.duoc.app.viewmodel

import com.duoc.app.utils.ErroresServidor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Ejecuta una llamada al servidor marcando "cargando" y guardando el mensaje de error.
 * Devuelve el resultado, o null si el servidor falló.
 */
internal suspend fun <T> consultarServidor(
    cargando: MutableStateFlow<Boolean>,
    error: MutableStateFlow<String?>,
    llamada: suspend () -> T
): T? {
    cargando.value = true
    error.value = null
    return try {
        llamada()
    } catch (e: CancellationException) {
        throw e // la pantalla se cerró: no es un error del servidor
    } catch (e: Exception) {
        error.value = ErroresServidor.mensaje(e)
        null
    } finally {
        cargando.value = false
    }
}
