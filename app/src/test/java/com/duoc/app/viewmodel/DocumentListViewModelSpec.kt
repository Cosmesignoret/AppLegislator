package com.duoc.app.viewmodel

import com.duoc.app.data.model.LegalDocument
import com.duoc.app.data.repository.DocumentRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException
import kotlinx.coroutines.test.currentTime

/**
 * kotlinx-coroutines-test:
 *  - Dispatchers.setMain(...) reemplaza el hilo principal de Android (viewModelScope)
 *  - runTest usa un reloj virtual: delay(5_000) no espera 5 segundos reales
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

    fun repositorioCon(documentos: MutableStateFlow<List<LegalDocument>>): DocumentRepository =
        mockk<DocumentRepository>().also {
            every { it.getDocuments() } returns documentos
            coEvery { it.refresh() } just Runs
        }

    test("al iniciar pide refrescar desde el servidor y expone los documentos") {
        runTest {
            val repo = repositorioCon(MutableStateFlow(todos))
            val viewModel = DocumentListViewModel(repo)
            // stateIn(WhileSubscribed) necesita un suscriptor para empezar a emitir
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.documents.collect {}
            }

            advanceUntilIdle()

            viewModel.documents.value shouldContainExactly todos
            coVerify(exactly = 1) { repo.refresh() }
        }
    }

    test("filtra por título, categoría o contenido sin importar mayúsculas") {
        runTest {
            val viewModel = DocumentListViewModel(repositorioCon(MutableStateFlow(todos)))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.documents.collect {}
            }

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

    test("si el refresh falla (sin internet) no se cae y muestra la caché") {
        runTest {
            val repo = repositorioCon(MutableStateFlow(listOf(constitucion)))
            coEvery { repo.refresh() } throws IOException("Sin conexión")
            val viewModel = DocumentListViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.documents.collect {}
            }

            advanceUntilIdle()

            viewModel.documents.value shouldContainExactly listOf(constitucion)
        }
    }

    test("simula un servidor lento con tiempo virtual") {
        runTest {
            val cache = MutableStateFlow(listOf(constitucion))
            val repo = repositorioCon(cache)
            // El "servidor" tarda 5 segundos en responder y luego actualiza Room
            coEvery { repo.refresh() } coAnswers {
                delay(5_000)
                cache.value = todos
            }
            val viewModel = DocumentListViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.documents.collect {}
            }

            runCurrent()
            viewModel.documents.value shouldContainExactly listOf(constitucion)

            advanceTimeBy(4_999)
            runCurrent()
            viewModel.documents.value shouldContainExactly listOf(constitucion)

            advanceTimeBy(2)
            runCurrent()
            viewModel.documents.value shouldContainExactly todos
            currentTime shouldBe 5_001L
        }
    }
})
