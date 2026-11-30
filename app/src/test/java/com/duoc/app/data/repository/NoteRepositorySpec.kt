package com.duoc.app.data.repository

import com.duoc.app.data.model.NoteDao
import com.duoc.app.data.model.NoteEntity
import com.duoc.app.data.remote.api.NoteApi
import com.duoc.app.data.remote.dto.NoteDto
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.io.IOException

/**
 * Sincronización offline-first de notas: Room (NoteDao) y la API en AWS (NoteApi)
 * se simulan con MockK, así se prueba qué pasa con y sin conexión.
 */
class NoteRepositorySpec : DescribeSpec({

    fun nota(
        id: Int = 0,
        remoteId: String? = null,
        isSynced: Boolean = false,
        titulo: String = "Art. 19 N°3"
    ) = NoteEntity(
        id = id,
        remoteId = remoteId,
        isSynced = isSynced,
        title = titulo,
        content = "Igual protección de la ley",
        legalReference = "Constitución",
        dateText = "30/11/2026"
    )

    fun dto(id: String, titulo: String = "Nota $id") = NoteDto(
        id = id,
        title = titulo,
        content = "contenido",
        legalReference = "ref",
        dateText = "30/11/2026"
    )

    /** DAO falso con comportamiento por defecto razonable. */
    fun daoFalso(): NoteDao = mockk<NoteDao>(relaxed = true).also {
        every { it.getAllNotes() } returns flowOf(emptyList())
    }

    describe("insert") {

        it("guarda local y marca como sincronizada cuando el servidor responde") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { dao.insertNote(any()) } returns 7L
            coEvery { api.createNote(any()) } returns dto("r-1")

            NoteRepository(dao, api).insert(nota())

            coVerifyOrder {
                dao.insertNote(match { !it.isSynced })
                api.createNote(any())
                dao.updateNote(match { it.id == 7 && it.remoteId == "r-1" && it.isSynced })
            }
        }

        it("sin conexión la nota queda local con isSynced = false") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { dao.insertNote(any()) } returns 8L
            coEvery { api.createNote(any()) } throws IOException("Sin conexión")

            NoteRepository(dao, api).insert(nota())

            coVerify(exactly = 1) { dao.insertNote(match { !it.isSynced }) }
            coVerify(exactly = 0) { dao.updateNote(any()) }
        }
    }

    describe("delete") {

        it("borra en Room y luego en el servidor si la nota tiene remoteId") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { api.deleteNote(any()) } just Runs
            val notaRemota = nota(id = 3, remoteId = "r-9", isSynced = true)

            NoteRepository(dao, api).delete(notaRemota)

            coVerifyOrder {
                dao.deleteNote(notaRemota)
                api.deleteNote("r-9")
            }
        }

        it("no llama al servidor si la nota nunca se sincronizó") {
            val dao = daoFalso()
            val api = mockk<NoteApi>(relaxed = true)

            NoteRepository(dao, api).delete(nota(id = 4))

            coVerify(exactly = 1) { dao.deleteNote(any()) }
            coVerify(exactly = 0) { api.deleteNote(any()) }
        }

        it("si el servidor falla, la nota igual queda borrada localmente") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { api.deleteNote(any()) } throws IOException("Timeout")

            NoteRepository(dao, api).delete(nota(id = 5, remoteId = "r-5", isSynced = true))

            coVerify(exactly = 1) { dao.deleteNote(any()) }
        }
    }

    describe("syncWithServer") {

        it("sube las notas pendientes y reemplaza la caché con lo del servidor") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { dao.getUnsyncedNotes() } returns listOf(nota(id = 1, titulo = "Pendiente"))
            coEvery { api.createNote(any()) } returns dto("r-1", "Pendiente")
            coEvery { api.getNotes() } returns listOf(dto("r-1", "Pendiente"), dto("r-2", "Otra"))

            NoteRepository(dao, api).syncWithServer()

            coVerifyOrder {
                api.createNote(match { it.title == "Pendiente" })
                dao.updateNote(match { it.id == 1 && it.remoteId == "r-1" && it.isSynced })
                api.getNotes()
                dao.deleteAllSynced()
            }
            coVerify(exactly = 1) { dao.insertNote(match { it.remoteId == "r-1" && it.isSynced }) }
            coVerify(exactly = 1) { dao.insertNote(match { it.remoteId == "r-2" && it.isSynced }) }
        }

        it("sin conexión no borra la caché local") {
            val dao = daoFalso()
            val api = mockk<NoteApi>()
            coEvery { dao.getUnsyncedNotes() } returns emptyList()
            coEvery { api.getNotes() } throws IOException("Sin conexión")

            NoteRepository(dao, api).syncWithServer()

            coVerify(exactly = 0) { dao.deleteAllSynced() }
        }
    }

    describe("allNotes") {

        it("sincroniza al empezar a observar y emite lo que hay en Room") {
            val dao = mockk<NoteDao>(relaxed = true)
            val api = mockk<NoteApi>()
            val enCache = listOf(nota(id = 1, remoteId = "r-1", isSynced = true))
            every { dao.getAllNotes() } returns flowOf(enCache)
            coEvery { dao.getUnsyncedNotes() } returns emptyList()
            coEvery { api.getNotes() } returns emptyList()

            val emitidas = NoteRepository(dao, api).allNotes.first()

            emitidas shouldContainExactly enCache
            coVerify(exactly = 1) { api.getNotes() }
        }
    }
})
