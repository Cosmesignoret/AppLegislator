package com.duoc.app.viewmodel

import com.duoc.app.data.model.LegalDocument
import com.duoc.app.data.repository.DocumentRepository
import com.duoc.app.data.repository.UserPreferences
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelSpec : DescribeSpec({

    beforeEach { Dispatchers.setMain(StandardTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    /** UserPreferences usa SharedPreferences (Context); aquí es un mock de MockK. */
    fun preferenciasCon(zoomInicial: Float): UserPreferences =
        mockk<UserPreferences>().also {
            every { it.getZoom() } returns zoomInicial
            every { it.saveZoom(any()) } just Runs
            every { it.saveLastDocument(any()) } just Runs
        }

    describe("zoom del lector") {

        it("parte con el zoom guardado en preferencias") {
            val viewModel = ReaderViewModel(mockk(relaxed = true), preferenciasCon(2f))
            viewModel.zoom.value shouldBe (2f plusOrMinus 0.001f)
        }

        it("aumenta un 15% y lo persiste") {
            val prefs = preferenciasCon(1f)
            val viewModel = ReaderViewModel(mockk(relaxed = true), prefs)

            viewModel.increaseZoom()

            viewModel.zoom.value shouldBe (1.15f plusOrMinus 0.001f)
            verify(exactly = 1) { prefs.saveZoom(match { abs(it - 1.15f) < 0.001f }) }
        }

        it("nunca supera el máximo de 3.5x") {
            val viewModel = ReaderViewModel(mockk(relaxed = true), preferenciasCon(3f))
            repeat(10) { viewModel.increaseZoom() }
            viewModel.zoom.value shouldBe (3.5f plusOrMinus 0.001f)
        }

        it("nunca baja del mínimo de 0.75x") {
            val viewModel = ReaderViewModel(mockk(relaxed = true), preferenciasCon(1f))
            repeat(10) { viewModel.decreaseZoom() }
            viewModel.zoom.value shouldBe (0.75f plusOrMinus 0.001f)
        }

        it("aplica el factor del gesto de pellizco") {
            val viewModel = ReaderViewModel(mockk(relaxed = true), preferenciasCon(1f))
            viewModel.zoomByGesture(2f)
            viewModel.zoom.value shouldBe (2f plusOrMinus 0.001f)
        }
    }

    describe("documentos") {

        it("registra el último documento abierto") {
            val prefs = preferenciasCon(1f)
            ReaderViewModel(mockk(relaxed = true), prefs).registerOpenedDocument("doc-7")
            verify(exactly = 1) { prefs.saveLastDocument("doc-7") }
        }

        it("expone el documento que entrega el repositorio") {
            runTest {
                val documento = LegalDocument("7", "Código del Trabajo", "Laboral", "Del contrato individual")
                val repo = mockk<DocumentRepository>()
                every { repo.getDocument("7") } returns flowOf(documento)
                val viewModel = ReaderViewModel(repo, preferenciasCon(1f))

                val estado = viewModel.getDocument("7")
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { estado.collect {} }
                advanceUntilIdle()

                estado.value shouldBe documento
            }
        }
    }
})
