package com.duoc.app.data.repository

import com.duoc.app.data.model.LegalDocument
import com.duoc.app.data.model.SegmentType
import com.duoc.app.data.model.TextSegment
import com.duoc.app.data.remote.api.DocumentApi
import com.duoc.app.data.remote.api.LegislativeChangeApi
import com.duoc.app.data.remote.dto.DiffSegmentDto
import com.duoc.app.data.remote.dto.DocumentDto
import com.duoc.app.data.remote.dto.LegislativeChangeDto
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException

class NetworkRepositoriesSpec : FunSpec({

    context("NetworkDocumentRepository") {

        test("GET /documents se convierte a la lista de documentos") {
            val api = mockk<DocumentApi>()
            coEvery { api.getDocuments() } returns listOf(
                DocumentDto("1", "Constitución Política", "Constitucional", "Bases de la institucionalidad")
            )

            NetworkDocumentRepository(api).getDocuments() shouldContainExactly listOf(
                LegalDocument("1", "Constitución Política", "Constitucional", "Bases de la institucionalidad")
            )
        }

        test("GET /documents/{id} pide el documento con ese id") {
            val api = mockk<DocumentApi>()
            coEvery { api.getDocument("7") } returns
                DocumentDto("7", "Código del Trabajo", "Laboral", "Del contrato individual")

            NetworkDocumentRepository(api).getDocument("7").title shouldBe "Código del Trabajo"
            coVerify(exactly = 1) { api.getDocument("7") }
        }

        test("sin conexión lanza el error") {
            val api = mockk<DocumentApi>()
            coEvery { api.getDocuments() } throws IOException("Sin conexión")

            shouldThrow<IOException> { NetworkDocumentRepository(api).getDocuments() }
        }
    }

    context("NetworkLegislativeChangeRepository") {

        test("convierte los segmentos del servidor (highlight = agregado/eliminado)") {
            val api = mockk<LegislativeChangeApi>()
            coEvery { api.getChanges() } returns listOf(
                LegislativeChangeDto(
                    id = "1",
                    title = "Ley 21.000",
                    date = "12/03/2026",
                    description = "Modifica artículo 5",
                    currentSegments = listOf(
                        DiffSegmentDto("highlight", "nuevo"),
                        DiffSegmentDto("unchanged", " texto")
                    ),
                    previousSegments = listOf(
                        DiffSegmentDto("HIGHLIGHT", "viejo"),
                        DiffSegmentDto("otro", " texto")
                    )
                )
            )

            val cambio = NetworkLegislativeChangeRepository(api).getChanges().single()

            cambio.title shouldBe "Ley 21.000"
            cambio.description shouldBe "Modifica artículo 5"
            cambio.currentSegments shouldContainExactly listOf(
                TextSegment(SegmentType.ADDED, "nuevo"),
                TextSegment(SegmentType.UNCHANGED, " texto")
            )
            cambio.previousSegments shouldContainExactly listOf(
                TextSegment(SegmentType.REMOVED, "viejo"),
                TextSegment(SegmentType.UNCHANGED, " texto")
            )
        }

        test("sin conexión lanza el error (no hay caché)") {
            val api = mockk<LegislativeChangeApi>()
            coEvery { api.getChanges() } throws IOException("Sin conexión")

            shouldThrow<IOException> { NetworkLegislativeChangeRepository(api).getChanges() }
        }
    }
})
