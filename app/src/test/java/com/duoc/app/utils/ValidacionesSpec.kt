package com.duoc.app.utils

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue

/**
 * Pruebas de lógica pura con Kotest (estilo FunSpec).
 * Reemplaza a los antiguos RegistroTest / ValidacionesTest (JUnit 4), que no
 * se ejecutaban porque el proyecto corre los tests sobre JUnit Platform (JUnit 5).
 */
class ValidacionesSpec : FunSpec({

    context("correoValido") {

        listOf(
            "usuario@duoc.cl",
            "nombre.apellido@gmail.com",
            "a+b@sub.dominio.org",
            "  con.espacios@mail.com  "
        ).forEach { correo ->
            test("acepta el correo '$correo'") {
                Validaciones.correoValido(correo).shouldBeTrue()
            }
        }

        listOf(
            "",
            "sin-arroba.cl",
            "usuario@",
            "@duoc.cl",
            "usuario@dominio",
            "usuario con espacio@duoc.cl"
        ).forEach { correo ->
            test("rechaza el correo '$correo'") {
                Validaciones.correoValido(correo).shouldBeFalse()
            }
        }
    }

    context("contrasenaValida") {

        listOf("Duoc2026!", "Clave123", "123456").forEach { clave ->
            test("acepta '$clave' (6 o más caracteres)") {
                Validaciones.contrasenaValida(clave).shouldBeTrue()
            }
        }

        listOf("", "123", "abc12", "12345").forEach { clave ->
            test("rechaza '$clave' (menos de 6 caracteres)") {
                Validaciones.contrasenaValida(clave).shouldBeFalse()
            }
        }
    }
})
