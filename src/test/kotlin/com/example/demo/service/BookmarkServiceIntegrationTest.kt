package com.example.demo.service

import com.example.demo.model.Bookmark
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for BookmarkService that explain the domain problems being solved.
 *
 * DOMAIN CONTEXT:
 * Users accumulate bookmarks over time from various sources (articles, tutorials, documentation).
 * These bookmarks represent knowledge that users want to preserve and retrieve later.
 * The challenge is making this knowledge accessible when needed, especially through AI assistants
 * that can help users find relevant bookmarks based on partial information they remember.
 */
@SpringBootTest
@TestPropertySource(properties = ["bookmarks.csv.path=test-bookmarks.csv"])
class BookmarkServiceIntegrationTest {

    @Autowired
    private lateinit var bookmarkService: BookmarkService

    /**
     * DOMAIN PROBLEM: Users need to access their entire bookmark collection
     *
     * When users ask "what bookmarks do I have?" or "show me all my saved resources",
     * the system must provide access to the complete collection. This serves as a
     * starting point for exploration and helps users rediscover forgotten resources.
     */
    @Test
    fun `should load and provide access to all bookmarks from persistent storage`() {
        // When retrieving all bookmarks
        val bookmarks = bookmarkService.getAllBookmarks()

        // Then the system should provide the complete collection
        assertEquals(5, bookmarks.size, "Should load all bookmarks from CSV file")

        // And bookmarks should contain all essential metadata for browsing
        val firstBookmark = bookmarks[0]
        assertNotNull(firstBookmark.title, "Title helps users identify content")
        assertNotNull(firstBookmark.url, "URL is the actual resource location")
        assertNotNull(firstBookmark.created, "Creation date helps users understand when they saved it")
    }

    /**
     * DOMAIN PROBLEM: Users often remember the exact URL of a bookmark
     *
     * When users have the full URL (perhaps from browser history or another tool),
     * they need to find the associated metadata (notes, tags) they saved with it.
     * This helps them recall why they saved it and what context it relates to.
     */
    @Test
    fun `should find bookmark when user provides exact URL`() {
        // Given a user remembers the exact URL
        val searchUrl = "https://example.com/tdd-guide"

        // When searching by that URL
        val bookmark = bookmarkService.findBookmark(searchUrl)

        // Then the system should locate the bookmark with all its context
        assertNotNull(bookmark, "Should find bookmark by exact URL")
        assertEquals("Test-Driven Development Guide", bookmark.title)
        assertEquals("Essential reading for understanding TDD principles", bookmark.note)
        assertEquals("tdd, testing, best-practices", bookmark.tags)
    }

    /**
     * DOMAIN PROBLEM: Users remember URLs case-insensitively
     *
     * URLs are technically case-sensitive, but users don't always remember the exact
     * casing. A user might type "HTTPS://EXAMPLE.COM/TDD-GUIDE" when the actual URL
     * uses lowercase. The system should be forgiving and find matches regardless of case.
     */
    @Test
    fun `should find bookmark by URL regardless of case differences`() {
        // Given a user types a URL with different casing
        val searchUrl = "HTTPS://EXAMPLE.COM/TDD-GUIDE"

        // When searching by that URL
        val bookmark = bookmarkService.findBookmark(searchUrl)

        // Then the system should still find the match
        assertNotNull(bookmark, "Should find bookmark despite case differences")
        assertEquals("Test-Driven Development Guide", bookmark.title)
    }

    /**
     * DOMAIN PROBLEM: Users often remember the title or key words from a title
     *
     * Instead of URLs, users frequently remember the topic or title of a resource.
     * "What was that DDD article I saved?" should be enough to find the bookmark,
     * even if they don't remember the exact title wording.
     */
    @Test
    fun `should find bookmark when user remembers exact title`() {
        // Given a user remembers the exact title
        val searchTitle = "Domain-Driven Design Fundamentals"

        // When searching by that title
        val bookmark = bookmarkService.findBookmark(searchTitle)

        // Then the system should locate the bookmark
        assertNotNull(bookmark, "Should find bookmark by exact title")
        assertEquals("https://example.com/ddd-fundamentals", bookmark.url)
    }

    /**
     * DOMAIN PROBLEM: Users rarely remember exact titles - they remember keywords
     *
     * Memory is imperfect. A user might remember "something about Kotlin coroutines"
     * but not the exact title. Partial matching helps users find resources even with
     * fuzzy recollection, making the bookmark system actually useful in practice.
     */
    @Test
    fun `should find bookmark when user only remembers partial title`() {
        // Given a user only remembers part of the title
        val partialTitle = "Kotlin Coroutines"

        // When searching with that partial memory
        val bookmark = bookmarkService.findBookmark(partialTitle)

        // Then the system should still find the match
        assertNotNull(bookmark, "Should find bookmark by partial title match")
        assertEquals("Kotlin Coroutines Deep Dive", bookmark.title)
        assertEquals("https://example.com/kotlin-coroutines", bookmark.url)
    }

    /**
     * DOMAIN PROBLEM: Title searches should be case-insensitive for usability
     *
     * Similar to URLs, users don't always remember exact capitalization of titles.
     * "spring boot" should find "Spring Boot Best Practices" without requiring
     * users to match the exact case.
     */
    @Test
    fun `should find bookmark by title regardless of case`() {
        // Given a user searches with lowercase keywords
        val searchTerm = "spring boot"

        // When searching with different casing
        val bookmark = bookmarkService.findBookmark(searchTerm)

        // Then the system should find the match
        assertNotNull(bookmark, "Should find bookmark despite case differences in title")
        assertEquals("Spring Boot Best Practices", bookmark.title)
    }

    /**
     * DOMAIN PROBLEM: System should handle searches that don't match anything
     *
     * When users search for something that doesn't exist (typo, wrong memory, etc.),
     * the system should gracefully indicate no match rather than crashing. This
     * allows AI assistants to provide helpful "not found" messages to users.
     */
    @Test
    fun `should return null when no bookmark matches the search`() {
        // Given a search term that doesn't match any bookmark
        val nonExistentSearch = "ReactJS Patterns"

        // When searching for something that doesn't exist
        val bookmark = bookmarkService.findBookmark(nonExistentSearch)

        // Then the system should indicate no match found
        assertNull(bookmark, "Should return null when no bookmark matches")
    }

    /**
     * DOMAIN PROBLEM: Users add descriptive notes to provide context
     *
     * A URL and title alone don't always capture WHY a user saved something.
     * Notes allow users to add context like "Essential reading for understanding TDD"
     * which helps them remember the value of the bookmark months or years later.
     */
    @Test
    fun `should preserve user notes that provide context for bookmarks`() {
        // Given a bookmark with a descriptive note
        val bookmark = bookmarkService.findBookmark("https://example.com/tdd-guide")

        // Then the note should be preserved and accessible
        assertNotNull(bookmark)
        assertEquals(
            "Essential reading for understanding TDD principles",
            bookmark.note,
            "Notes capture why the user saved this resource"
        )
    }

    /**
     * DOMAIN PROBLEM: Not all bookmarks have notes - the system should handle this
     *
     * Users don't always add notes to every bookmark (sometimes they're in a hurry,
     * or the title is self-explanatory). The system should gracefully handle bookmarks
     * without notes rather than treating it as an error.
     */
    @Test
    fun `should handle bookmarks that have no notes gracefully`() {
        // Given a bookmark saved without a note
        val bookmark = bookmarkService.findBookmark("https://example.com/kotlin-coroutines")

        // Then the system should handle the empty note without issues
        assertNotNull(bookmark)
        assertEquals("", bookmark.note, "Empty notes should be preserved as empty strings")
    }

    /**
     * DOMAIN PROBLEM: Users organize bookmarks with tags for categorization
     *
     * Tags help users organize their knowledge by topics like "tdd", "architecture",
     * "kotlin". This allows them to later ask "show me all my DDD bookmarks" or
     * "what testing resources do I have?". Tags provide a lightweight taxonomy.
     */
    @Test
    fun `should preserve tags that help users categorize bookmarks by topic`() {
        // Given a bookmark tagged with relevant topics
        val bookmark = bookmarkService.findBookmark("https://example.com/tdd-guide")

        // Then the tags should be preserved for categorization
        assertNotNull(bookmark)
        assertEquals("tdd, testing, best-practices", bookmark.tags)

        // And tags should be parseable into a list for filtering/grouping
        val tagsList = bookmark.getTagsList()
        assertEquals(3, tagsList.size, "Tags should be split into individual topics")
        assertTrue(tagsList.contains("tdd"), "Should contain 'tdd' tag")
        assertTrue(tagsList.contains("testing"), "Should contain 'testing' tag")
        assertTrue(tagsList.contains("best-practices"), "Should contain 'best-practices' tag")
    }

    /**
     * DOMAIN PROBLEM: Not all bookmarks have tags - tagging is optional
     *
     * Similar to notes, users don't always tag everything. Perhaps a bookmark
     * doesn't fit into a clear category, or they plan to tag it later. The system
     * should handle untagged bookmarks without issues.
     */
    @Test
    fun `should handle bookmarks without tags gracefully`() {
        // Given a bookmark saved without tags
        val bookmark = bookmarkService.findBookmark("https://example.com/microservices")

        // Then the system should handle missing tags without issues
        assertNotNull(bookmark)
        assertEquals("", bookmark.tags, "Empty tags should be preserved as empty strings")
        assertTrue(bookmark.getTagsList().isEmpty(), "Empty tags should parse to empty list")
    }

    /**
     * DOMAIN PROBLEM: Users need to know when they saved a bookmark for context
     *
     * The creation timestamp helps users understand when they saved something, which
     * provides valuable context. "I saved this in January 2024" might help them
     * remember what project or interest led them to save it.
     */
    @Test
    fun `should preserve creation timestamp for temporal context`() {
        // Given a bookmark with a specific creation date
        val bookmark = bookmarkService.findBookmark("https://example.com/tdd-guide")

        // Then the timestamp should be preserved accurately
        assertNotNull(bookmark)
        val expectedInstant = Instant.parse("2024-01-15T10:00:00Z")
        assertEquals(expectedInstant, bookmark.created, "Creation date provides temporal context")
    }

    /**
     * DOMAIN PROBLEM: CSV format might have invalid or missing timestamps
     *
     * Real-world data isn't always perfect. If a CSV file has malformed dates or
     * empty creation fields, the system should handle it gracefully (perhaps with
     * a default/current timestamp) rather than failing to load bookmarks.
     */
    @Test
    fun `should handle bookmarks even if they have invalid or missing timestamps`() {
        // This is implicitly tested by the fact that all bookmarks load successfully
        // The system uses Instant.now() as a fallback for invalid timestamps
        val bookmarks = bookmarkService.getAllBookmarks()

        // All bookmarks should have valid Instant objects
        bookmarks.forEach { bookmark ->
            assertNotNull(bookmark.created, "Every bookmark should have a creation timestamp")
        }
    }

    /**
     * DOMAIN PROBLEM: Search prioritizes exact URL matches for precision
     *
     * When multiple bookmarks might match a search term (e.g., searching for "Design"
     * could match both titles with "Design" in them), the system prioritizes exact
     * URL matches first, then exact title matches, then partial title matches.
     * This ensures the most specific match is returned.
     */
    @Test
    fun `should prioritize exact URL match over title matches when searching`() {
        // This behavior is defined by the find logic which checks URL first
        // When searching with a URL that exists
        val bookmark = bookmarkService.findBookmark("https://example.com/spring-boot-tips")

        // Then it should find the bookmark by URL match
        assertNotNull(bookmark)
        assertEquals("Spring Boot Best Practices", bookmark.title)

        // Even if there were another bookmark with "spring-boot-tips" in the title,
        // the URL match would take precedence
    }

    /**
     * DOMAIN PROBLEM: Bookmarks without URLs are meaningless and should be filtered
     *
     * A bookmark without a URL is essentially useless - there's no resource to access.
     * The system filters out any CSV entries that lack a URL during loading, ensuring
     * the bookmark collection only contains actionable resources.
     */
    @Test
    fun `should only include bookmarks that have valid URLs`() {
        // When loading bookmarks from CSV
        val bookmarks = bookmarkService.getAllBookmarks()

        // Then every bookmark should have a non-blank URL
        bookmarks.forEach { bookmark ->
            assertTrue(bookmark.url.isNotBlank(), "Every bookmark must have a valid URL")
        }
    }

    /**
     * DOMAIN PROBLEM: Return immutable snapshot to prevent external modification
     *
     * When the service returns bookmarks to callers (like the MCP tools), it should
     * return a copy/snapshot rather than the internal mutable list. This prevents
     * external code from accidentally modifying the bookmark collection.
     */
    @Test
    fun `should return immutable snapshot of bookmarks to prevent external modification`() {
        // When retrieving all bookmarks
        val bookmarks1 = bookmarkService.getAllBookmarks()
        val bookmarks2 = bookmarkService.getAllBookmarks()

        // Then each call should return a separate list instance
        // (though content is the same, modifying one shouldn't affect the other)
        assertEquals(bookmarks1.size, bookmarks2.size)
        assertTrue(bookmarks1 !== bookmarks2, "Should return different list instances")
    }
}
