package com.duoc.app.data.repository

import com.duoc.app.data.model.Note
import com.duoc.app.data.remote.api.NoteApi
import com.duoc.app.data.remote.dto.CreateNoteRequest
import com.duoc.app.data.remote.dto.NoteDto
import com.duoc.app.errorHttp
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import retrofit2.HttpException
import java.io.IOException

/**
 * NoteRepository solo habla con el servidor. La API (Retrofit) se reemplaza con MockK
 * para comprobar qué petición se envía y que los errores del servidor NO se esconden.
 */
class NoteRepositorySpec : DescribeSpec({

    fun dto(id: String, titulo: String = "Nota $id") = NoteDto(
        id = id,
        title = titulo,
        content = "Igual protección de la ley",
        legalReference = "Art. 19 N°2",
        dateText = "30/11/2026"
    )

    describe("getNotes") {
        it("devuelve exactamente lo que responde GET /notes") {
            val api = mockk<NoteApi>()
            coEvery { api.getNotes() } returns listOf(dto("1"), dto("2"))

            NoteRepository(api).getNotes() shouldContainExactly listOf(
                Note("1", "Nota 1", "Igual protección de la ley", "Art. 19 N°2", "30/11/2026"),
                Note("2", "Nota 2", "Igual protección de la ley", "Art. 19 N°2", "30/11/2026")
            )
        }

        it("si el servidor no responde, lanza el error (no hay datos locales de respaldo)") {
            val api = mockk<NoteApi>()
            coEvery { api.getNotes() } throws IOException("Sin conexión")

            shouldThrow<IOException> { NoteRepository(api).getNotes() }
        }
    }

    describe("create") {
        it("envía POST /notes y usa el id que asigna el servidor") {
            val api = mockk<NoteApi>()
            coEvery { api.createNote(any()) } returns dto("srv-42", "Mi nota")

            val creada = NoteRepository(api).create(
                title = "Mi nota",
                content = "Igual protección de la ley",
                legalReference = "Art. 19 N°2",
                dateText = "30/11/2026",
                imageBase64 = null
            )

            creada.id shouldBe "srv-42"
            coVerify(exactly = 1) {
                api.createNote(
                    CreateNoteRequest(
                        title = "Mi nota",
                        content = "Igual protección de la ley",
                        legalReference = "Art. 19 N°2",
                        dateText = "30/11/2026",
                        imageBase64 = null
                    )
                )
            }
        }

        it("si el servidor rechaza la nota, la creación falla") {
            val api = mockk<NoteApi>()
            coEvery { api.createNote(any()) } throws errorHttp(500)

            shouldThrow<HttpException> {
                NoteRepository(api).create("t", "c", "r", "d", null)
            }
        }
    }

    describe("delete") {
        it("envía DELETE /notes/{id} con el id del servidor") {
            val api = mockk<NoteApi>()
            coEvery { api.deleteNote(any()) } just Runs

            NoteRepository(api).delete("srv-42")

            coVerify(exactly = 1) { api.deleteNote("srv-42") }
        }

        it("si el servidor no borra, el error llega al ViewModel") {
            val api = mockk<NoteApi>()
            coEvery { api.deleteNote(any()) } throws errorHttp(404)

            shouldThrow<HttpException> { NoteRepository(api).delete("no-existe") }
        }
    }
})
