package com.duoc.app.utils

import retrofit2.HttpException
import java.io.IOException

/** Convierte errores de red/servidor en mensajes entendibles para el usuario. */
object ErroresServidor {

    fun mensaje(error: Throwable): String = when (error) {
        is HttpException -> when (error.code()) {
            401, 403 -> "Tu sesión expiró. Vuelve a iniciar sesión."
            404 -> "El servidor no encontró la información solicitada."
            in 500..599 -> "El servidor tuvo un problema (error ${error.code()}). Intenta más tarde."
            else -> "El servidor respondió con un error (${error.code()})."
        }
        is IOException -> "No se pudo conectar con el servidor. Revisa tu conexión a internet."
        else -> error.message ?: "Ocurrió un error inesperado."
    }
}
