package com.duoc.app.utils

object Validaciones {

    const val LONGITUD_MINIMA_CONTRASENA = 6

    // Misma expresión que android.util.Patterns.EMAIL_ADDRESS, pero en Kotlin puro
    // para que se pueda probar en tests unitarios (JVM) sin depender del framework Android.
    private val PATRON_CORREO = Regex(
        "[a-zA-Z0-9+._%\\-]{1,256}" +
            "@" +
            "[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}" +
            "(\\.[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25})+"
    )

    fun correoValido(correo: String): Boolean {
        return PATRON_CORREO.matches(correo.trim())
    }

    fun contrasenaValida(contrasena: String): Boolean {
        return contrasena.length >= LONGITUD_MINIMA_CONTRASENA
    }
}
