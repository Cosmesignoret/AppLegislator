package com.duoc.app.ui.common

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La tarjeta que aparece cuando el servidor de AWS no responde. */
@RunWith(AndroidJUnit4::class)
class EstadoServidorComposeRuleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun errorServidor_muestraMensajeYReintentaAlPresionar() {
        var reintentos = 0
        composeTestRule.setContent {
            ErrorServidor(
                mensaje = "No se pudo conectar con el servidor. Revisa tu conexión a internet.",
                onReintentar = { reintentos++ }
            )
        }

        composeTestRule
            .onNodeWithText("No se pudo conectar con el servidor. Revisa tu conexión a internet.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag(EstadoServidorTags.REINTENTAR).performClick()

        composeTestRule.waitForIdle()
        assertEquals(1, reintentos)
    }

    @Test
    fun cargandoServidor_muestraIndicador() {
        composeTestRule.setContent { CargandoServidor() }

        composeTestRule.onNodeWithTag(EstadoServidorTags.CARGANDO).assertIsDisplayed()
    }
}
