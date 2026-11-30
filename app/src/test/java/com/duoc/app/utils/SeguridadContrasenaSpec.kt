package com.duoc.app.utils

import android.util.Base64
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic

/**
 * SeguridadContrasena usa android.util.Base64, que en tests unitarios (JVM) no existe
 * de verdad. Con MockK (mockkStatic) redirigimos esas llamadas a java.util.Base64,
 * así probamos el hashing PBKDF2 real sin emulador.
 */
class SeguridadContrasenaSpec : DescribeSpec({

    beforeSpec {
        mockkStatic(Base64::class)
        every { Base64.encodeToString(any(), any()) } answers {
            java.util.Base64.getEncoder().encodeToString(firstArg<ByteArray>())
        }
        every { Base64.decode(any<String>(), any()) } answers {
            java.util.Base64.getDecoder().decode(firstArg<String>())
        }
    }

    afterSpec {
        unmockkStatic(Base64::class)
    }

    describe("generarSalt") {
        it("genera 16 bytes aleatorios codificados en Base64") {
            val salt = SeguridadContrasena.generarSalt()
            java.util.Base64.getDecoder().decode(salt).size shouldBe 16
        }

        it("no repite el salt entre llamadas") {
            SeguridadContrasena.generarSalt() shouldNotBe SeguridadContrasena.generarSalt()
        }
    }

    describe("generarHash") {
        it("es determinista para la misma contraseña y salt") {
            val salt = SeguridadContrasena.generarSalt()
            SeguridadContrasena.generarHash("Duoc2026!", salt) shouldBe
                SeguridadContrasena.generarHash("Duoc2026!", salt)
        }

        it("cambia si cambia el salt") {
            val hash1 = SeguridadContrasena.generarHash("Duoc2026!", SeguridadContrasena.generarSalt())
            val hash2 = SeguridadContrasena.generarHash("Duoc2026!", SeguridadContrasena.generarSalt())
            hash1 shouldNotBe hash2
        }

        it("produce un hash de 256 bits (32 bytes)") {
            val hash = SeguridadContrasena.generarHash("clave", SeguridadContrasena.generarSalt())
            java.util.Base64.getDecoder().decode(hash).size shouldBe 32
        }
    }

    describe("verificar") {
        it("acepta la contraseña correcta") {
            val salt = SeguridadContrasena.generarSalt()
            val hash = SeguridadContrasena.generarHash("Duoc2026!", salt)
            SeguridadContrasena.verificar("Duoc2026!", salt, hash).shouldBeTrue()
        }

        it("rechaza una contraseña incorrecta") {
            val salt = SeguridadContrasena.generarSalt()
            val hash = SeguridadContrasena.generarHash("Duoc2026!", salt)
            SeguridadContrasena.verificar("duoc2026!", salt, hash).shouldBeFalse()
        }
    }
})
