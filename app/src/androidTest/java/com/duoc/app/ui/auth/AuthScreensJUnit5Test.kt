package com.duoc.app.ui.auth

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import de.mannodermaus.junit5.compose.createComposeExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * Los mismos tipos de prueba de UI, pero escritos con JUnit 5 (Jupiter).
 *
 * ComposeTestRule es una @Rule de JUnit 4 y no existe en JUnit 5; su equivalente es
 * la ComposeExtension (android-test-compose). Dentro de `extension.use { }` se usan
 * exactamente las mismas funciones: setContent, onNodeWithText, performClick, etc.
 *
 * Requiere un emulador/dispositivo con Android 8.0 (API 26) o superior.
 */
@OptIn(ExperimentalTestApi::class)
@DisplayName("Pantallas de autenticación (JUnit 5)")
class AuthScreensJUnit5Test {

    @JvmField
    @RegisterExtension
    val extension = createComposeExtension()

    @Test
    @DisplayName("Login con campos vacíos muestra error y no llama al servidor")
    fun loginCamposVacios() = extension.use {
        var llamado: Pair<String, String>? = null
        setContent {
            LoginValidadoScreen(
                ingresar = { correo, clave -> llamado = correo to clave; Result.success(Unit) },
                volver = {}
            )
        }

        onNodeWithText("Iniciar sesión").performClick()

        onNodeWithText("Por favor, completa los campos").assertIsDisplayed()
        assertNull(llamado)
    }

    @Test
    @DisplayName("Login con error del servidor muestra el mensaje recibido")
    fun loginErrorServidor() = extension.use {
        var llamado: Pair<String, String>? = null
        setContent {
            LoginValidadoScreen(
                ingresar = { correo, clave ->
                    llamado = correo to clave
                    Result.failure(Exception("Credenciales inválidas"))
                },
                volver = {}
            )
        }

        onNodeWithTag(AuthTestTags.LOGIN_CORREO).performTextInput("ana@duoc.cl")
        onNodeWithTag(AuthTestTags.LOGIN_CONTRASENA).performTextInput("secreto1")
        onNodeWithText("Iniciar sesión").performClick()

        onNodeWithText("Credenciales inválidas").assertIsDisplayed()
        assertEquals("ana@duoc.cl" to "secreto1", llamado)
    }

    @Test
    @DisplayName("Pantalla de inicio navega a login y registro")
    fun pantallaInicioNavega() = extension.use {
        var destino = ""
        setContent {
            PantallaInicio(irLogin = { destino = "login" }, irRegistro = { destino = "registro" })
        }

        onNodeWithText("Iniciar sesión").performClick()
        onNodeWithText("¡Bienvenido!").assertIsDisplayed()
        assertEquals("login", destino)

        onNodeWithText("Registrarse").performClick()
        onNodeWithText("¡Bienvenido!").assertIsDisplayed()
        assertEquals("registro", destino)
    }
}
