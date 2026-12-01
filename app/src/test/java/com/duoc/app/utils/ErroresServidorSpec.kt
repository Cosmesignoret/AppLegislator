package com.duoc.app.utils

import com.duoc.app.errorHttp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.IOException
import java.net.SocketTimeoutException

class ErroresServidorSpec : FunSpec({

    test("sin conexión con el servidor") {
        ErroresServidor.mensaje(IOException("Failed to connect to /3.81.226.195:8080")) shouldBe
            "No se pudo conectar con el servidor. Revisa tu conexión a internet."
    }

    test("el servidor tardó demasiado (timeout también es IOException)") {
        ErroresServidor.mensaje(SocketTimeoutException("timeout")) shouldContain "No se pudo conectar"
    }

    test("401 o 403: el token ya no es válido") {
        ErroresServidor.mensaje(errorHttp(401)) shouldBe "Tu sesión expiró. Vuelve a iniciar sesión."
        ErroresServidor.mensaje(errorHttp(403)) shouldBe "Tu sesión expiró. Vuelve a iniciar sesión."
    }

    test("404: el recurso no existe en el servidor") {
        ErroresServidor.mensaje(errorHttp(404)) shouldBe "El servidor no encontró la información solicitada."
    }

    test("500: error interno del servidor") {
        ErroresServidor.mensaje(errorHttp(500)) shouldContain "error 500"
    }

    test("otros errores HTTP muestran el código") {
        ErroresServidor.mensaje(errorHttp(409)) shouldBe "El servidor respondió con un error (409)."
    }
})
