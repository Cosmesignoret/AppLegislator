package com.duoc.app.data.repository

import com.duoc.app.data.model.LegislativeChangeDao
import com.duoc.app.data.model.LegislativeChangeEntity
import com.duoc.app.data.model.SegmentType
import com.duoc.app.data.model.TextSegment
import com.duoc.app.data.remote.api.LegislativeChangeApi
import com.duoc.app.data.remote.dto.DiffSegmentDto
import com.duoc.app.data.remote.dto.LegislativeChangeDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import java.io.IOException

class NetworkLegislativeChangeRepositorySpec : FunSpec({

    test("descarga los cambios, los guarda en Room y mapea los tipos de segmento") {
        val api = mockk<LegislativeChangeApi>()
        val dao = mockk<LegislativeChangeDao>()
        val guardados = slot<List<LegislativeChangeEntity>>()

        coEvery { api.getChanges() } returns listOf(
            LegislativeChangeDto(
                id = "1",
                title = "Ley 21.000",
                date = "12/03/2026",
                description = "Modifica artículo 5",
                currentSegments = listOf(
                    DiffSegmentDto(type = "highlight", text = "nuevo"),
                    DiffSegmentDto(type = "unchanged", text = " texto")
                ),
                previousSegments = listOf(
                    DiffSegmentDto(type = "HIGHLIGHT", text = "viejo"),
                    DiffSegmentDto(type = "otro", text = " texto")
                )
            )
        )
        coEvery { dao.clearAll() } just Runs
        coEvery { dao.insertAll(capture(guardados)) } just Runs
        // Room emite lo que se insertó (se evalúa después de onStart)
        every { dao.getAllChanges() } returns flow { emit(guardados.captured) }

        val cambios = NetworkLegislativeChangeRepository(api, dao).getChanges().first()

        cambios shouldHaveSize 1
        with(cambios.first()) {
            title shouldBe "Ley 21.000"
            description shouldBe "Modifica artículo 5"
            currentSegments shouldContainExactly listOf(
                TextSegment(SegmentType.ADDED, "nuevo"),
                TextSegment(SegmentType.UNCHANGED, " texto")
            )
            previousSegments shouldContainExactly listOf(
                TextSegment(SegmentType.REMOVED, "viejo"),
                TextSegment(SegmentType.UNCHANGED, " texto")
            )
        }
        coVerify(exactly = 1) { dao.clearAll() }
    }

    test("sin conexión no borra Room y sigue mostrando la caché") {
        val api = mockk<LegislativeChangeApi>()
        val dao = mockk<LegislativeChangeDao>()
        coEvery { api.getChanges() } throws IOException("Sin conexión")
        every { dao.getAllChanges() } returns flowOf(
            listOf(
                LegislativeChangeEntity(
                    id = "9",
                    title = "Cambio en caché",
                    date = "01/01/2026",
                    summary = "Guardado offline",
                    currentSegmentsJson = """[{"type":"ADDED","text":"hola"}]""",
                    previousSegmentsJson = """[{"type":"REMOVED","text":"chao"}]"""
                )
            )
        )

        val cambios = NetworkLegislativeChangeRepository(api, dao).getChanges().first()

        cambios.single().title shouldBe "Cambio en caché"
        cambios.single().currentSegments shouldContainExactly
            listOf(TextSegment(SegmentType.ADDED, "hola"))
        coVerify(exactly = 0) { dao.clearAll() }
    }
})
