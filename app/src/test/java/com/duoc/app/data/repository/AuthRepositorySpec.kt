package com.duoc.app.data.repository

import com.duoc.app.data.remote.api.AuthApi
import com.duoc.app.data.remote.dto.LoginRequestDto
import com.duoc.app.data.remote.dto.LoginResponseDto
import com.duoc.app.data.remote.dto.RegisterRequestDto
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException

/**
 * AuthRepository probado sin servidor AWS ni SharedPreferences:
 * la API (Retrofit) y el SesionManager se reemplazan con mocks de MockK.
 */
class AuthRepositorySpec : BehaviorSpec({

    Given("un usuario que inicia sesión") {

        When("el servidor responde con un token") {
            Then("el login es exitoso y el token se guarda en la sesión") {
                val api = mockk<AuthApi>()
                val sesion = mockk<SesionManager>(relaxed = true)
                coEvery {
                    api.login(LoginRequestDto("ana@duoc.cl", "secreto1"))
                } returns LoginResponseDto(token = "jwt-123")

                val resultado = AuthRepository(api, sesion).login("ana@duoc.cl", "secreto1")

                resultado.shouldBeSuccess()
                verify(exactly = 1) { sesion.guardarToken("jwt-123") }
            }
        }

        When("no hay conexión con el servidor") {
            Then("devuelve un fallo y no guarda ningún token") {
                val api = mockk<AuthApi>()
                val sesion = mockk<SesionManager>(relaxed = true)
                coEvery { api.login(any()) } throws IOException("Sin conexión")

                val resultado = AuthRepository(api, sesion).login("ana@duoc.cl", "secreto1")

                val error = resultado.shouldBeFailure<IOException>()
                error.message shouldBe "Sin conexión"
                verify(exactly = 0) { sesion.guardarToken(any()) }
            }
        }
    }

    Given("un usuario que se registra") {

        When("el servidor acepta el registro") {
            Then("envía nombre, correo y contraseña a la API") {
                val api = mockk<AuthApi>()
                val sesion = mockk<SesionManager>(relaxed = true)
                coEvery { api.register(any()) } just Runs

                val resultado = AuthRepository(api, sesion)
                    .register("Ana Pérez", "ana@duoc.cl", "secreto1")

                resultado.shouldBeSuccess()
                coVerify(exactly = 1) {
                    api.register(RegisterRequestDto("Ana Pérez", "ana@duoc.cl", "secreto1"))
                }
            }
        }

        When("el servidor rechaza el registro") {
            Then("el error llega como Result.failure") {
                val api = mockk<AuthApi>()
                val sesion = mockk<SesionManager>(relaxed = true)
                coEvery { api.register(any()) } throws IllegalStateException("Correo ya registrado")

                val resultado = AuthRepository(api, sesion)
                    .register("Ana Pérez", "ana@duoc.cl", "secreto1")

                resultado.shouldBeFailure<IllegalStateException>()
            }
        }
    }
})
