package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommonsPhotosTest {
    @Test
    fun searchNamesDropTitlesInitialsAndSuffixes() {
        assertEquals("Bienvenido Abante", CommonsPhotos.searchName("ABANTE, BIENVENIDO M., JR."))
        assertEquals("Ferdinand Marcos", CommonsPhotos.searchName("H.E. FERDINAND R. MARCOS JR."))
        assertEquals("Maria Leonor Robredo", CommonsPhotos.searchName("ATTY. MARIA LEONOR G. ROBREDO"))
        assertNull(CommonsPhotos.searchName("VACANT"))
    }

    private fun entity(id: String, label: String, image: String?, filipino: Boolean = true, human: Boolean = true) = """
        "$id": {"labels": {"en": {"value": "$label"}}, "aliases": {},
          "claims": {
            "P31": [{"mainsnak": {"datavalue": {"value": {"id": "${if (human) "Q5" else "Q4167410"}"}}}}],
            "P27": [{"mainsnak": {"datavalue": {"value": {"id": "${if (filipino) "Q928" else "Q30"}"}}}}]
            ${if (image != null) ""","P18": [{"mainsnak": {"datavalue": {"value": "$image"}}}]""" else ""}
          }}
    """

    @Test
    fun picksOnlyOneSureFilipinoMatch() {
        val one = """{"entities": {${entity("Q1", "Bienvenido Abante", "Abante.jpg")}, ${entity("Q2", "Bienvenido Abante", "X.jpg", filipino = false)}}}"""
        assertEquals("Abante.jpg", CommonsPhotos.pickImage(one, "Bienvenido Abante"))

        val two = """{"entities": {${entity("Q1", "Bienvenido Abante", "A.jpg")}, ${entity("Q3", "Bienvenido Abante Jr.", "B.jpg")}}}"""
        assertNull("two people: no guess", CommonsPhotos.pickImage(two, "Bienvenido Abante"))

        val other = """{"entities": {${entity("Q4", "Bienvenido Lumbera", "L.jpg")}}}"""
        assertNull(CommonsPhotos.pickImage(other, "Bienvenido Abante"))

        val accents = """{"entities": {${entity("Q5", "José Peñaflor", "P.jpg")}}}"""
        assertEquals("P.jpg", CommonsPhotos.pickImage(accents, "Jose Penaflor"))
    }

    @Test
    fun imageInfoKeepsCredit() {
        val text = """{"query": {"pages": {"1": {"imageinfo": [{"url": "https://u/full.jpg", "thumburl": "https://u/480.jpg",
            "descriptionurl": "https://commons.wikimedia.org/wiki/File:A.jpg",
            "extmetadata": {"Artist": {"value": "<a href=\"x\">Jane Doe</a>"}, "LicenseShortName": {"value": "CC BY-SA 4.0"}}}]}}}}"""
        val p = CommonsPhotos.parseImageInfo(text)!!
        assertEquals("https://u/480.jpg", p.thumbUrl)
        assertEquals("Jane Doe", p.artist)
        assertEquals("CC BY-SA 4.0", p.license)
    }
}
