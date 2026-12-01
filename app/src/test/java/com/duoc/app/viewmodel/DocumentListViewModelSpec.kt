package com.duoc.app.viewmodel

import com.duoc.app.data.model.LegalDocument
import com.duoc.app.data.repository.DocumentRepository
import com.duoc.app.errorHttp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

/**
 * kotlinx-coroutines-test:
 *  - Dispatchers.setMain(...) reemplaza el hilo principal de Android (viewModelScope)
 *  - runTest usa un reloj virtual: delay(3_000) no espera 3 segundos reales
 *  - advanceUntilIdle / advanceTimeBy controlan cuándo avanzan las corrutinas
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentListViewModelSpec : FunSpec({

    val constitucion = LegalDocument("1", "Constitución Política", "Constitucional", "Bases de la institucionalidad")
    val codigoPenal = LegalDocument("2", "Código Penal", "Penal", "De los delitos y las penas")
    val codigoCivil = LegalDocument("3", "Código Civil", "Civil", "De las personas y contratos")
    val todos = listOf(constitucion, codigoPenal, codigoCivil)

    beforeEach { Dispatchers.setMain(StandardTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("al abrir la pantalla consulta GET /documents y muestra la respuesta") {
        runTest {
            val repo = mockk<DocumentRepository>()
            coEvery { repo.getDocuments() } returns todos

            val viewModel = DocumentListViewModel(repo)
            advanceUntilIdle()

            viewModel.documents.value shouldContainExactly todos
            viewModel.cargando.value.shouldBeFalse()
            viewModel.error.value.shouldBeNull()
            coVerify(exactly = 1) { repo.getDocuments() }
        }
    }

    test("filtra lo que respondió el servidor por título, categoría o contenido") {
        runTest {
            val repo = mockk<DocumentRepository>()
            coEvery { repo.getDocuments() } returns todos
            val viewModel = DocumentListViewModel(repo)
            advanceUntilIdle()

            viewModel.updateQuery("PENAL")
            advanceUntilIdle()
            viewModel.documents.value shouldContainExactly listOf(codigoPenal)

            viewModel.updateQuery("contratos")
            advanceUntilIdle()
            viewModel.documents.value shouldContainExactly listOf(codigoCivil)

            viewModel.updateQuery("   ")
            advanceUntilIdle()
            viewModel.documents.value shouldContainExactly todos
        }
    }

    test("sin conexión: no muestra documentos y avisa el error") {
        runTest {
            val repo = mockk<DocumentRepository>()
            coEvery { repo.getDocuments() } throws IOException("Sin conexión")

            val viewModel = DocumentListViewModel(repo)
            advanceUntilIdle()

            viewModel.documents.value.shouldBeEmpty()
            viewModel.error.value shouldBe
                "No se pudo conectar con el servidor. Revisa tu conexión a internet."
        }
    }

    test("error 500 del servidor se muestra con su código") {
        runTest {
            val repo = mockk<DocumentRepository>()
            coEvery { repo.getDocuments() } throws errorHttp(500)

            val viewModel = DocumentListViewModel(repo)
            advanceUntilIdle()

            viewModel.error.value!! shouldContain "500"
        }
    }

    test("Reintentar vuelve a consultar y limpia el error cuando el servidor responde") {
        runTest {
            val repo = mockk<DocumentRepository>()
            var intentos = 0
            coEvery { repo.getDocuments() } coAnswers {
                intentos++
                if (intentos == 1) throw IOException("Sin conexión") else todos
            }

            val viewModel = DocumentListViewModel(repo)
            advanceUntilIdle()
            viewModel.documents.value.shouldBeEmpty()

            viewModel.cargar()
            advanceUntilIdle()

            viewModel.error.value.shouldBeNull()
            viewModel.documents.value shouldContainExactly todos
            coVerify(exactly = 2) { repo.getDocuments() }
        }
    }

    test("mientras el servidor responde se muestra 'cargando' (servidor lento simulado)") {
        runTest {
            val repo = mockk<DocumentRepository>()
            coEvery { repo.getDocuments() } coAnswers {
                delay(3_000) // el servidor tarda 3 segundos (tiempo virtual)
                todos
            }

            val viewModel = DocumentListViewModel(repo)
            runCurrent()
            viewModel.cargando.value.shouldBeTrue()
            viewModel.documents.value.shouldBeEmpty()

            advanceTimeBy(3_001)
            runCurrent()

            viewModel.cargando.value.shouldBeFalse()
            viewModel.documents.value shouldContainExactly todos
            currentTime shouldBe 3_001L
        }
    }
})
