package com.jdsdhp.curio.core.data.mapper

import com.jdsdhp.curio.core.data.remote.dto.DimensionDto
import com.jdsdhp.curio.core.data.remote.dto.MakerDto
import com.jdsdhp.curio.core.data.remote.dto.ObjectImagesDto
import com.jdsdhp.curio.core.data.remote.dto.ObjectMetaDto
import com.jdsdhp.curio.core.data.remote.dto.ObjectRecordDto
import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.PrimaryMakerDto
import com.jdsdhp.curio.core.data.remote.dto.SearchInfoDto
import com.jdsdhp.curio.core.data.remote.dto.SearchRecordDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto
import com.jdsdhp.curio.core.data.remote.dto.TextDto
import com.jdsdhp.curio.core.data.remote.dto.TitleDto
import com.jdsdhp.curio.core.data.testing.Fixtures
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker
import com.jdsdhp.curio.core.domain.model.SearchPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogMappersTest {
    @Test
    fun `real search response maps to summaries in api order`() {
        val summaries = Fixtures.search(Fixtures.SEARCH_DRAGON).toSummaries()

        assertEquals(listOf("O895659", "O14542", "O16236", "O92595"), summaries.map { it.id })
        assertEquals(
            ArtObjectSummary(
                id = "O16236",
                title = "St. George and the Dragon",
                objectType = "Relief",
                maker = Maker(name = "Donatello", role = "after"),
                date = "ca. 1550 - 1600",
                place = "Florence",
                thumbnailUrl = "https://framemark.vam.ac.uk/collections/2006BB2675/full/!400,400/0/default.jpg",
            ),
            summaries[2],
        )
    }

    @Test
    fun `empty strings and the Unknown maker become null in summaries`() {
        val robe = Fixtures.search(Fixtures.SEARCH_DRAGON).toSummaries().single { it.id == "O14542" }
        val statuette = Fixtures.search(Fixtures.SEARCH_DRAGON).toSummaries().single { it.id == "O92595" }

        assertNull(robe.title)
        assertNull(robe.maker)
        assertEquals("Dragon robe", robe.objectType)
        assertEquals("Winged dragon", statuette.title)
        assertNull(statuette.place)
    }

    @Test
    fun `search with no match maps to an empty list`() {
        assertEquals(emptyList(), Fixtures.search(Fixtures.SEARCH_NO_RESULTS).toSummaries())
    }

    @Test
    fun `a page before the last reported page links to the next one`() {
        val page = Fixtures.search(Fixtures.SEARCH_DRAGON).toSearchPage(page = 1)

        assertEquals(listOf("O895659", "O14542", "O16236", "O92595"), page.items.map { it.id })
        assertEquals(3418, page.totalCount, "the API's total, not the number of items on the page")
        assertEquals(2, page.nextPage)
    }

    @Test
    fun `the last reported page has no next page`() {
        val page = Fixtures.search(Fixtures.SEARCH_DRAGON_LAST_PAGE).toSearchPage(page = 171)

        assertEquals(listOf("O55930", "O87285"), page.items.map { it.id })
        assertEquals(3418, page.totalCount)
        assertNull(page.nextPage)
    }

    @Test
    fun `a page past the last one is empty and has no next page`() {
        val page = Fixtures.search(Fixtures.SEARCH_DRAGON_PAST_LAST_PAGE).toSearchPage(page = 172)

        assertEquals(SearchPage(items = emptyList(), totalCount = 3418, nextPage = null), page)
    }

    @Test
    fun `the next page is the requested page plus one, not the page the API echoes`() {
        val response = SearchResponseDto(info = SearchInfoDto(recordCount = 100, pages = 5), records = emptyList())

        assertEquals(listOf(2, 3, 5, null, null), listOf(1, 2, 4, 5, 6).map { response.toSearchPage(it).nextPage })
    }

    @Test
    fun `search with no match maps to the empty page`() {
        assertEquals(SearchPage.EMPTY, Fixtures.search(Fixtures.SEARCH_NO_RESULTS).toSearchPage(page = 1))
    }

    @Test
    fun `a negative total from the API becomes zero`() {
        val response = SearchResponseDto(info = SearchInfoDto(recordCount = -1, pages = 0), records = emptyList())

        assertEquals(0, response.toSearchPage(page = 1).totalCount)
    }

    @Test
    fun `records without an id or with a repeated id are dropped`() {
        val response = SearchResponseDto(
            info = SearchInfoDto(recordCount = 4, pages = 1),
            records = listOf(
                SearchRecordDto(systemNumber = "O1", primaryTitle = "first"),
                SearchRecordDto(systemNumber = " "),
                SearchRecordDto(systemNumber = "O1", primaryTitle = "again"),
                SearchRecordDto(systemNumber = "O2"),
            ),
        )

        assertEquals(listOf("O1" to "first", "O2" to null), response.toSummaries().map { it.id to it.title })
    }

    @Test
    fun `summary without an image has no thumbnail and maker role may be absent`() {
        val summary = SearchResponseDto(
            info = SearchInfoDto(recordCount = 1, pages = 1),
            records = listOf(
                SearchRecordDto(systemNumber = "O1", primaryMaker = PrimaryMakerDto(name = "Morris, William")),
            ),
        ).toSummaries().single()

        assertNull(summary.thumbnailUrl)
        assertEquals(Maker(name = "Morris, William", role = null), summary.maker)
    }

    @Test
    fun `real object response maps to a detail`() {
        val detail = Fixtures.objectResponse(Fixtures.OBJECT_O16236).toDetail("O16236")

        assertEquals("O16236", detail.id)
        assertEquals("St. George and the Dragon", detail.title)
        assertEquals("Relief", detail.objectType)
        assertEquals(listOf(Maker(name = "Donatello", role = "after")), detail.makers)
        assertEquals("ca. 1550 - 1600", detail.productionDate)
        assertEquals("Florence", detail.placeOfOrigin)
        assertEquals("Stucco, painted and gilded in low relief", detail.materialsAndTechniques)
        assertEquals(
            listOf(Dimension("Height", "36.8", "cm"), Dimension("Width", "81.3", "cm")),
            detail.dimensions.take(2),
        )
        assertEquals(listOf("Sculpture", "Religion", "Christianity"), detail.categories)
        assertNull(detail.creditLine)
        assertEquals(
            "https://framemark.vam.ac.uk/collections/2006BB2675/full/!1600,1600/0/default.jpg",
            detail.imageUrl,
        )
        assertEquals("https://collections.vam.ac.uk/item/O16236/", detail.collectionPageUrl)
    }

    @Test
    fun `detail description comes from the summary description without markup`() {
        val description = Fixtures.objectResponse(Fixtures.OBJECT_O16236).toDetail("O16236").description.orEmpty()

        assertTrue(
            description.startsWith(
                "This relief is a cast from the marble relief of Donatello’s St George and the Dragon, which",
            ),
        )
        assertFalse(description.contains('<'))
    }

    @Test
    fun `detail without title and with an Unknown maker keeps those fields empty`() {
        val detail = Fixtures.objectResponse(Fixtures.OBJECT_O14542).toDetail("O14542")

        assertNull(detail.title)
        assertEquals(emptyList(), detail.makers)
        assertEquals("Purchased with Art Fund support", detail.creditLine)
        assertFalse(detail.description.orEmpty().contains('\r'))
        assertTrue(detail.description.orEmpty().contains("\n\n"))
    }

    @Test
    fun `description falls back to brief then physical description`() {
        fun describe(summary: String, brief: String, physical: String) = detailOf(
            ObjectRecordDto(summaryDescription = summary, briefDescription = brief, physicalDescription = physical),
        ).description

        assertEquals("brief", describe(summary = " ", brief = "brief", physical = "physical"))
        assertEquals("physical", describe(summary = "", brief = "", physical = "physical"))
        assertNull(describe(summary = "", brief = "", physical = ""))
    }

    @Test
    fun `title is the first non-blank title`() {
        val detail = detailOf(ObjectRecordDto(titles = listOf(TitleDto(" "), TitleDto("Teapot"), TitleDto("Other"))))

        assertEquals("Teapot", detail.title)
    }

    @Test
    fun `makers are merged in order without placeholders or repeats`() {
        val detail = detailOf(
            ObjectRecordDto(
                artistMakerPerson = listOf(
                    maker("Johnson, Robert", "designer"),
                    maker("unknown", ""),
                    maker("", "maker"),
                ),
                artistMakerOrganisations = listOf(
                    maker("Napper and Davenport", "maker"),
                    maker("Johnson, Robert", "designer"),
                ),
                artistMakerPeople = listOf(maker("Bauhaus", "")),
            ),
        )

        assertEquals(
            listOf(
                Maker("Johnson, Robert", "designer"),
                Maker("Napper and Davenport", "maker"),
                Maker("Bauhaus", null),
            ),
            detail.makers,
        )
    }

    @Test
    fun `incomplete dimensions are dropped and a blank unit becomes null`() {
        val detail = detailOf(
            ObjectRecordDto(
                dimensions = listOf(
                    DimensionDto(dimension = "Height", value = "13.2", unit = "cm"),
                    DimensionDto(dimension = "Height", value = "13.2", unit = "cm"),
                    DimensionDto(dimension = "Weight", value = "", unit = "kg"),
                    DimensionDto(dimension = "", value = "3", unit = "cm"),
                    DimensionDto(dimension = "Diameter", value = "4", unit = ""),
                ),
            ),
        )

        assertEquals(listOf(Dimension("Height", "13.2", "cm"), Dimension("Diameter", "4", null)), detail.dimensions)
    }

    @Test
    fun `empty record maps to a detail with only id and collection page`() {
        assertEquals(
            ArtObjectDetail(
                id = "O1",
                title = null,
                objectType = null,
                makers = emptyList(),
                productionDate = null,
                placeOfOrigin = null,
                materialsAndTechniques = null,
                dimensions = emptyList(),
                description = null,
                categories = emptyList(),
                creditLine = null,
                imageUrl = null,
                collectionPageUrl = "https://collections.vam.ac.uk/item/O1/",
            ),
            detailOf(ObjectRecordDto(categories = listOf(TextDto(" ")))),
        )
    }

    @Test
    fun `detail image needs an https iiif base`() {
        val response = ObjectResponseDto(
            record = ObjectRecordDto(),
            meta = ObjectMetaDto(images = ObjectImagesDto(iiifImage = "http://framemark.vam.ac.uk/collections/X/")),
        )

        assertNull(response.toDetail("O1").imageUrl)
    }

    private fun detailOf(record: ObjectRecordDto) = ObjectResponseDto(record = record).toDetail("O1")

    private fun maker(name: String, role: String) = MakerDto(name = TextDto(name), association = TextDto(role))
}
