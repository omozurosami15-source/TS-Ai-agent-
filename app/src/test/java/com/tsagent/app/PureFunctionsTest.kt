package com.tsagent.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for pure helpers (no phone or server needed). Not run by the current build; run with ./gradlew test. */
class PureFunctionsTest {
    @Test fun citationKeepsTitle() {
        val c = ResearchBizContent.citation("Ali", "Title", "Site", "2026", "https://x.y", "21 Dec 2026")
        assertTrue(c.contains("\"Title\""))
        assertTrue(c.endsWith("https://x.y"))
    }

    @Test fun cssGradientFormat() {
        assertEquals("background: linear-gradient(to right, #000000, #ffffff);", DevTools2.cssGradient("#000000", "#ffffff", "to right"))
    }

    @Test fun markdownHeading() {
        assertTrue(DevTools2.markdownToHtml("# Hi").contains("<h1>Hi</h1>"))
    }

    @Test fun sourceKindForGovernment() {
        assertEquals("সরকারি", SourceCheck.kindOf("www.example.gov.bd"))
    }
}
