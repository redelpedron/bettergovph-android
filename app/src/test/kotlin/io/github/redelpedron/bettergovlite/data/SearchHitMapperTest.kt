package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchHitMapperTest {

    private fun hit(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    @Test
    fun `site-relative url opens on bettergov`() {
        val r = SearchHitMapper.map(hit("""{"objectID":"1","name":"Passport","url":"/services/passport","type":"page"}"""))!!
        assertEquals("https://bettergov.ph/services/passport", r.url)
        assertEquals("Page", r.typeLabel)
    }

    @Test
    fun `service title wins and absolute url is kept`() {
        val r = SearchHitMapper.map(
            hit("""{"service":"Apply for passport","name":"x","url":"https://passport.gov.ph","type":"service"}"""),
        )!!
        assertEquals("Apply for passport", r.title)
        assertEquals("https://passport.gov.ph", r.url)
    }

    @Test
    fun `website without scheme gets https`() {
        val r = SearchHitMapper.map(hit("""{"name":"DOH","type":"website","website":"doh.gov.ph"}"""))!!
        assertEquals("https://doh.gov.ph", r.url)
    }

    @Test
    fun `house member links to filtered members list`() {
        val r = SearchHitMapper.map(
            hit("""{"name":"ABANTE, BIENVENIDO M., JR.","type":"directory_item","district":"6th"}"""),
        )!!
        assertEquals("https://bettergov.ph/government/legislative/house-members?q=Abante", r.url)
    }

    @Test
    fun `object category uses its name and unknown type is humanized`() {
        val r = SearchHitMapper.map(hit("""{"name":"X","category":{"name":"Health"},"type":"some_new-type"}"""))!!
        assertEquals("Health", r.category)
        assertEquals("Some new type", r.typeLabel)
        assertEquals("https://bettergov.ph/government", r.url)
    }

    @Test
    fun `hit without any title is dropped`() {
        assertNull(SearchHitMapper.map(hit("""{"description":"orphan"}""")))
    }

    @Test
    fun `surname keeps hyphenated capitals`() {
        assertEquals("Dela Cruz-Santos", SearchHitMapper.surname("DELA CRUZ-SANTOS, JUAN"))
    }
}
