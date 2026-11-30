package com.duoc.app.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests de UI con ComposeTestRule (API oficial de Jetpack Compose).
 * Cada pantalla se prueba aislada: los callbacks (login, registro, navegación)
 * son lambdas falsas, así no se necesita el servidor de AWS.
 *
 * Ejecutar: ./gradlew connectedDebugAndroidTest  (con emulador o celular conectado)
 */
@RunWith(AndroidJUnit4::class)
class AuthScreensComposeRuleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun pantallaInicio_botonesLlamanASusCallbacks() {
        var clicsLogin = 0
        var clicsRegistro = 0
        composeTestRule.setContent {
            PantallaInicio(irLogin = { clicsLogin++ }, irRegistro = { clicsRegistro++ })
        }

        composeTestRule.onNodeWithText("¡Bienvenido!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Iniciar sesión").performClick()
        composeTestRule.onNodeWithText("Registrarse").performClick()

        composeTestRule.waitForIdle()
        assertEquals(1, clicsLogin)
        assertEquals(1, clicsRegistro)
    }

    @Test
    fun login_conCamposVacios_muestraErrorYNoLlamaAlServidor() {
        var llamado: Pair<String, String>? = null
        composeTestRule.setContent {
            LoginValidadoScreen(
                ingresar = { correo, clave -> llamado = correo to clave; Result.success(Unit) },
                volver = {}
            )
        }

        composeTestRule.onNodeWithText("Iniciar sesión").performClick()

        composeTestRule.onNodeWithText("Por favor, completa los campos").assertIsDisplayed()
        assertNull(llamado)
    }

    @Test
    fun login_credencialesIncorrectas_muestraMensajeDelServidor() {
        var llamado: Pair<String, String>? = null
        composeTestRule.setContent {
            LoginValidadoScreen(
                ingresar = { correo, clave ->
                    llamado = correo to clave
                    Result.failure(Exception("Credenciales inválidas"))
                },
                volver = {}
            )
        }

        composeTestRule.onNodeWithTag(AuthTestTags.LOGIN_CORREO).performTextInput("  ana@duoc.cl  ")
        composeTestRule.onNodeWithTag(AuthTestTags.LOGIN_CONTRASENA).performTextInput("secreto1")
        composeTestRule.onNodeWithText("Iniciar sesión").performClick()

        composeTestRule.onNodeWithText("Credenciales inválidas").assertIsDisplayed()
        // El correo se envía sin espacios
        assertEquals("ana@duoc.cl" to "secreto1", llamado)
    }

    @Test
    fun registro_correoInvalido_muestraError() {
        composeTestRule.setContent {
            RegistroScreen(registrar = { _, _, _ -> Result.success(Unit) }, volver = {})
        }

        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_NOMBRE).performTextInput("Ana Pérez")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CORREO).performTextInput("correo-malo")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CONTRASENA).performTextInput("secreto1")
        composeTestRule.onNodeWithText("Registrarse").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Ingresa un correo electrónico válido")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun registro_contrasenaCorta_muestraError() {
        composeTestRule.setContent {
            RegistroScreen(registrar = { _, _, _ -> Result.success(Unit) }, volver = {})
        }

        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_NOMBRE).performTextInput("Ana Pérez")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CORREO).performTextInput("ana@duoc.cl")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CONTRASENA).performTextInput("123")
        composeTestRule.onNodeWithText("Registrarse").performScrollTo().performClick()

        composeTestRule.onNodeWithText("La contraseña debe tener al menos 6 caracteres")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun registro_datosValidos_enviaDatosLimpios() {
        var enviado: Triple<String, String, String>? = null
        composeTestRule.setContent {
            RegistroScreen(
                registrar = { nombre, correo, clave ->
                    enviado = Triple(nombre, correo, clave)
                    Result.success(Unit)
                },
                volver = {}
            )
        }

        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_NOMBRE).performTextInput("  Ana Pérez ")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CORREO).performTextInput(" ana@duoc.cl ")
        composeTestRule.onNodeWithTag(AuthTestTags.REGISTRO_CONTRASENA).performTextInput("secreto1")
        composeTestRule.onNodeWithText("Registrarse").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) { enviado != null }
        assertEquals(Triple("Ana Pérez", "ana@duoc.cl", "secreto1"), enviado)
    }
}
