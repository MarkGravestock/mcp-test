package com.example.demo.tools

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest
@TestPropertySource(properties = ["bookmarks.csv.path=test-bookmarks.csv"])
class BookmarkToolsStructuredTest {

    @Autowired
    private lateinit var bookmarkTools: BookmarkTools

    @Test
    fun `listBookmarks should return structured result with correct count`() {
        val result = bookmarkTools.listBookmarks()

        assertEquals(5, result.count)
        assertEquals(5, result.bookmarks.size)
    }

    @Test
    fun `listBookmarks should include all bookmark summaries with title, url, and tags`() {
        val result = bookmarkTools.listBookmarks()

        val tddBookmark = result.bookmarks.find { it.title == "Test-Driven Development Guide" }
        assertNotNull(tddBookmark)
        assertEquals("https://example.com/tdd-guide", tddBookmark.url)
        assertEquals(listOf("tdd", "testing", "best-practices"), tddBookmark.tags)
    }

    @Test
    fun `listBookmarks should convert comma-separated tags to list`() {
        val result = bookmarkTools.listBookmarks()

        val dddBookmark = result.bookmarks.find { it.title == "Domain-Driven Design Fundamentals" }
        assertNotNull(dddBookmark)
        assertEquals(listOf("ddd", "architecture"), dddBookmark.tags)
    }

    @Test
    fun `listBookmarks should handle bookmarks without tags`() {
        val result = bookmarkTools.listBookmarks()

        val microservicesBookmark = result.bookmarks.find { it.title == "Microservices Architecture" }
        assertNotNull(microservicesBookmark)
        assertTrue(microservicesBookmark.tags.isEmpty())
    }

    @Test
    fun `getBookmarkDetails should return complete bookmark information`() {
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        assertNotNull(result)
        assertEquals("Test-Driven Development Guide", result.title)
        assertEquals("https://example.com/tdd-guide", result.url)
        assertEquals(listOf("tdd", "testing", "best-practices"), result.tags)
        assertEquals("Essential reading for understanding TDD principles", result.note)
        assertEquals(Instant.parse("2024-01-15T10:00:00Z"), result.created)
    }

    @Test
    fun `getBookmarkDetails should find bookmark by exact URL`() {
        val result = bookmarkTools.getBookmarkDetails("https://example.com/spring-boot-tips")

        assertNotNull(result)
        assertEquals("Spring Boot Best Practices", result.title)
        assertEquals("Tips for building production-ready Spring applications", result.note)
    }

    @Test
    fun `getBookmarkDetails should find bookmark by exact title`() {
        val result = bookmarkTools.getBookmarkDetails("Domain-Driven Design Fundamentals")

        assertNotNull(result)
        assertEquals("https://example.com/ddd-fundamentals", result.url)
        assertEquals(listOf("ddd", "architecture"), result.tags)
    }

    @Test
    fun `getBookmarkDetails should find bookmark by partial title match`() {
        val result = bookmarkTools.getBookmarkDetails("Kotlin Coroutines")

        assertNotNull(result)
        assertEquals("Kotlin Coroutines Deep Dive", result.title)
        assertEquals("https://example.com/kotlin-coroutines", result.url)
    }

    @Test
    fun `getBookmarkDetails should be case-insensitive`() {
        val result = bookmarkTools.getBookmarkDetails("spring boot")

        assertNotNull(result)
        assertEquals("Spring Boot Best Practices", result.title)
    }

    @Test
    fun `getBookmarkDetails should return null when bookmark not found`() {
        val result = bookmarkTools.getBookmarkDetails("ReactJS Patterns")

        assertNull(result)
    }

    @Test
    fun `getBookmarkDetails should handle bookmarks without notes`() {
        val result = bookmarkTools.getBookmarkDetails("https://example.com/kotlin-coroutines")

        assertNotNull(result)
        assertEquals("", result.note)
    }

    @Test
    fun `getBookmarkDetails should handle bookmarks without tags`() {
        val result = bookmarkTools.getBookmarkDetails("https://example.com/microservices")

        assertNotNull(result)
        assertTrue(result.tags.isEmpty())
    }

    @Test
    fun `getBookmarkDetails should include creation timestamp`() {
        val result = bookmarkTools.getBookmarkDetails("https://example.com/ddd-fundamentals")

        assertNotNull(result)
        assertEquals(Instant.parse("2024-02-20T14:30:00Z"), result.created)
    }
}
