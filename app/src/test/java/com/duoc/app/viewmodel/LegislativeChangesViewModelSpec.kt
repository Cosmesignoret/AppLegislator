package com.duoc.app.viewmodel

import com.duoc.app.data.model.LegislativeChange
import com.duoc.app.data.repository.LegislativeChangeRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LegislativeChangesViewModelSpec : FunSpec({

    val cambio = LegislativeChange("1", "Ley 21.000", "12/03/2026", "Modifica artículo 5", emptyList(), emptyList())

    beforeEach { Dispatchers.setMain(StandardTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("al abrir consulta GET /changes y muestra los cambios") {
        runTest {
            val repo = mockk<LegislativeChangeRepository>()
            coEvery { repo.getChanges() } returns listOf(cambio)

            val viewModel = LegislativeChangesViewModel(repo)
            advanceUntilIdle()

            viewModel.changes.value shouldContainExactly listOf(cambio)
            viewModel.error.value.shouldBeNull()
        }
    }

    test("sin conexión muestra el error y ningún cambio") {
        runTest {
            val repo = mockk<LegislativeChangeRepository>()
            coEvery { repo.getChanges() } throws IOException("Sin conexión")

            val viewModel = LegislativeChangesViewModel(repo)
            advanceUntilIdle()

            viewModel.changes.value.shouldBeEmpty()
            viewModel.error.value.shouldNotBeNull()
        }
    }
})
