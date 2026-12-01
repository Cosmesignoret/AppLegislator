package com.duoc.app.viewmodel

import com.duoc.app.data.model.Note
import com.duoc.app.data.repository.NoteRepository
import com.duoc.app.errorHttp
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

/**
 * Lo que se ve en "Mis notas" es siempre la respuesta del servidor:
 * después de crear o borrar, el ViewModel vuelve a pedir GET /notes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelSpec : DescribeSpec({

    val nota1 = Note("srv-1", "Art. 19", "Igual protección", "Constitución", "30/11/2026")
    val nota2 = Note("srv-2", "Art. 5", "Soberanía", "Constitución", "30/11/2026")

    beforeEach { Dispatchers.setMain(StandardTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    describe("cargarNotas") {

        it("muestra las notas que tiene el servidor") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.getNotes() } returns listOf(nota1, nota2)
                val viewModel = NoteViewModel(repo)

                viewModel.cargarNotas()
                advanceUntilIdle()

                viewModel.notesState.value shouldContainExactly listOf(nota1, nota2)
                viewModel.error.value.shouldBeNull()
            }
        }

        it("con token vencido (401) pide iniciar sesión y no muestra notas") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.getNotes() } throws errorHttp(401)
                val viewModel = NoteViewModel(repo)

                viewModel.cargarNotas()
                advanceUntilIdle()

                viewModel.notesState.value.shouldBeEmpty()
                viewModel.error.value shouldBe "Tu sesión expiró. Vuelve a iniciar sesión."
            }
        }
    }

    describe("addNote") {

        it("crea en el servidor y luego vuelve a pedir la lista para confirmarlo") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.create(any(), any(), any(), any(), any()) } returns nota2
                coEvery { repo.getNotes() } returns listOf(nota1, nota2)
                val viewModel = NoteViewModel(repo)

                viewModel.addNote("Art. 5", "Soberanía", "Constitución", "30/11/2026", null)
                advanceUntilIdle()

                coVerifyOrder {
                    repo.create("Art. 5", "Soberanía", "Constitución", "30/11/2026", null)
                    repo.getNotes()
                }
                viewModel.notesState.value shouldContainExactly listOf(nota1, nota2)
            }
        }

        it("si el servidor no guarda, avisa el error y no inventa la nota en la lista") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.getNotes() } returns listOf(nota1)
                coEvery { repo.create(any(), any(), any(), any(), any()) } throws IOException("Sin conexión")
                val viewModel = NoteViewModel(repo)
                viewModel.cargarNotas()
                advanceUntilIdle()

                viewModel.addNote("Art. 5", "Soberanía", "Constitución", "30/11/2026", null)
                advanceUntilIdle()

                viewModel.notesState.value shouldContainExactly listOf(nota1)
                viewModel.error.value shouldBe
                    "No se pudo conectar con el servidor. Revisa tu conexión a internet."
                coVerify(exactly = 1) { repo.getNotes() } // solo la carga inicial
            }
        }
    }

    describe("deleteNote") {

        it("borra en el servidor con su id y recarga la lista") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.delete(any()) } just Runs
                coEvery { repo.getNotes() } returns listOf(nota1)
                val viewModel = NoteViewModel(repo)

                viewModel.deleteNote(nota2)
                advanceUntilIdle()

                coVerifyOrder {
                    repo.delete("srv-2")
                    repo.getNotes()
                }
                viewModel.notesState.value shouldContainExactly listOf(nota1)
            }
        }

        it("si la nota ya no existe en el servidor (404) se informa") {
            runTest {
                val repo = mockk<NoteRepository>()
                coEvery { repo.delete(any()) } throws errorHttp(404)
                val viewModel = NoteViewModel(repo)

                viewModel.deleteNote(nota2)
                advanceUntilIdle()

                viewModel.error.value shouldBe "El servidor no encontró la información solicitada."
            }
        }
    }
})
