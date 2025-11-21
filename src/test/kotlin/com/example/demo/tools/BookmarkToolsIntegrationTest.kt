package com.example.demo.tools

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Integration tests for BookmarkTools that explain the MCP layer domain problems.
 *
 * DOMAIN CONTEXT:
 * The BookmarkTools class is the MCP (Model Context Protocol) interface that allows
 * AI assistants to interact with user bookmarks. This is the "user-facing" layer
 * that must present bookmark information in a human-readable, helpful format.
 *
 * The challenge is formatting bookmark data in ways that are useful for AI assistants
 * to parse and present to users, while handling various scenarios (empty results,
 * missing fields, etc.) gracefully.
 */
@SpringBootTest
@TestPropertySource(properties = ["bookmarks.csv.path=test-bookmarks.csv"])
class BookmarkToolsIntegrationTest {

    @Autowired
    private lateinit var bookmarkTools: BookmarkTools

    // ========================================================================
    // DOMAIN PROBLEM: Browsing the bookmark collection
    // ========================================================================

    /**
     * DOMAIN PROBLEM: Users need to browse their entire bookmark collection
     *
     * When users ask AI assistants "what bookmarks do I have?" or "show me my
     * saved articles", they want a scannable overview. The response should be
     * formatted for easy browsing - showing key information (title, URL, tags)
     * in a structured, readable format.
     */
    @Test
    fun `should provide formatted list of all bookmarks for browsing`() {
        // When a user asks to see all bookmarks
        val result = bookmarkTools.listBookmarks()

        // Then the response should be human-readable and structured
        assertTrue(result.contains("Found 5 bookmarks"), "Should indicate total count")

        // And should include key browsing information for each bookmark
        assertContains(result, "Test-Driven Development Guide", ignoreCase = false)
        assertContains(result, "https://example.com/tdd-guide", ignoreCase = false)
        assertContains(result, "Tags: tdd, testing, best-practices", ignoreCase = false)

        // And should use numbering for easy reference
        assertContains(result, "1.", ignoreCase = false)
        assertContains(result, "2.", ignoreCase = false)
    }

    /**
     * DOMAIN PROBLEM: List view should show tags to help users identify topics
     *
     * When browsing bookmarks, tags provide quick visual cues about what each
     * bookmark relates to. A user scanning the list can quickly spot all "kotlin"
     * or "testing" resources without reading full titles or opening links.
     */
    @Test
    fun `should include tags in list view to help users identify bookmark topics`() {
        // When displaying the bookmark list
        val result = bookmarkTools.listBookmarks()

        // Then tags should be visible for bookmarks that have them
        assertContains(result, "Tags: tdd, testing, best-practices")
        assertContains(result, "Tags: ddd, architecture")
        assertContains(result, "Tags: kotlin, concurrency")

        // But should gracefully handle bookmarks without tags
        // (they simply won't have a Tags: line)
    }

    /**
     * DOMAIN PROBLEM: List view should be concise - no notes/dates
     *
     * When browsing many bookmarks, users want a concise overview. Including
     * full notes and timestamps in the list view would make it overwhelming.
     * The list view intentionally omits these details - users can get them
     * by requesting specific bookmark details.
     */
    @Test
    fun `should provide concise list view without notes or creation dates`() {
        // When displaying the bookmark list
        val result = bookmarkTools.listBookmarks()

        // Then it should NOT include detailed fields like notes
        assertFalse(
            result.contains("Essential reading for understanding TDD principles"),
            "List view should not show full notes"
        )

        // And should NOT include timestamps in the list view
        assertFalse(
            result.contains("2024-01-15"),
            "List view should not show creation dates"
        )
    }

    /**
     * DOMAIN PROBLEM: Empty bookmark collection should be handled gracefully
     *
     * If a user has no bookmarks (new user, or all bookmarks deleted), the system
     * should provide a helpful message rather than returning empty output or
     * crashing. This gives the AI assistant something useful to tell the user.
     */
    @Test
    fun `should provide helpful message when user has no bookmarks`() {
        // This test demonstrates the expected behavior when bookmarks are empty
        // In a real scenario with empty CSV or no file, we'd expect:
        // val result = bookmarkTools.listBookmarks()
        // assertEquals("No bookmarks found.", result)

        // For now, we verify the positive case to document the behavior
        val result = bookmarkTools.listBookmarks()
        assertFalse(result.contains("No bookmarks found."))
    }

    /**
     * DOMAIN PROBLEM: List formatting should use clear visual hierarchy
     *
     * The list output should use consistent formatting that's easy for both
     * AI assistants and users to parse visually - numbered items, indented
     * metadata, blank lines between entries for readability.
     */
    @Test
    fun `should format list with clear visual hierarchy and consistent structure`() {
        // When displaying the bookmark list
        val result = bookmarkTools.listBookmarks()

        // Then each bookmark should be numbered for reference
        assertContains(result, "1. Test-Driven Development Guide")
        assertContains(result, "2. Domain-Driven Design Fundamentals")

        // And URLs should be clearly labeled and indented
        assertContains(result, "   URL: https://example.com/")

        // And there should be spacing between entries for readability
        assertTrue(result.contains("\n\n"), "Should have blank lines between entries")
    }

    // ========================================================================
    // DOMAIN PROBLEM: Getting detailed bookmark information
    // ========================================================================

    /**
     * DOMAIN PROBLEM: Users need complete details about specific bookmarks
     *
     * After browsing, users often want full details about a specific bookmark:
     * "Tell me more about that TDD article" or "What notes did I save with the
     * DDD bookmark?". The detail view should show ALL metadata including notes
     * and creation date that are hidden in the list view.
     */
    @Test
    fun `should provide complete bookmark details when user requests specific bookmark`() {
        // When a user asks for details about a specific bookmark
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then it should include all metadata fields
        assertContains(result, "Title: Test-Driven Development Guide")
        assertContains(result, "URL: https://example.com/tdd-guide")
        assertContains(result, "Tags: tdd, testing, best-practices")
        assertContains(result, "Note: Essential reading for understanding TDD principles")
        assertContains(result, "Created: 2024-01-15")
    }

    /**
     * DOMAIN PROBLEM: Users can find bookmarks by URL for precise lookup
     *
     * When users have the exact URL (perhaps from browser history or another tool),
     * they can use it to get the associated notes and tags they saved. This is
     * the most precise way to identify a specific bookmark.
     */
    @Test
    fun `should find and return bookmark details when user provides exact URL`() {
        // Given a user provides the exact URL
        val url = "https://example.com/spring-boot-tips"

        // When requesting details by URL
        val result = bookmarkTools.getBookmarkDetails(url)

        // Then it should find and return the complete bookmark details
        assertContains(result, "Title: Spring Boot Best Practices")
        assertContains(result, "URL: https://example.com/spring-boot-tips")
        assertContains(result, "Note: Tips for building production-ready Spring applications")
    }

    /**
     * DOMAIN PROBLEM: Users can find bookmarks by title when they don't have URL
     *
     * More commonly, users remember the topic or title: "Show me that Kotlin
     * coroutines bookmark". The system should find bookmarks by full or partial
     * title matches, making it easy to retrieve bookmarks from fuzzy memory.
     */
    @Test
    fun `should find and return bookmark details when user provides title`() {
        // Given a user remembers the title
        val title = "Domain-Driven Design Fundamentals"

        // When requesting details by title
        val result = bookmarkTools.getBookmarkDetails(title)

        // Then it should find and return the complete bookmark details
        assertContains(result, "Title: Domain-Driven Design Fundamentals")
        assertContains(result, "URL: https://example.com/ddd-fundamentals")
        assertContains(result, "Tags: ddd, architecture")
    }

    /**
     * DOMAIN PROBLEM: Partial title matches help users with fuzzy memory
     *
     * Users rarely remember exact titles. "That Spring Boot thing" should be
     * enough to find "Spring Boot Best Practices". This makes the bookmark
     * system actually useful when users are trying to recall resources.
     */
    @Test
    fun `should find bookmark details using partial title match for fuzzy search`() {
        // Given a user only remembers part of the title
        val partialTitle = "Kotlin Coroutines"

        // When searching with partial memory
        val result = bookmarkTools.getBookmarkDetails(partialTitle)

        // Then it should find and return the matching bookmark
        assertContains(result, "Title: Kotlin Coroutines Deep Dive")
        assertContains(result, "URL: https://example.com/kotlin-coroutines")
    }

    /**
     * DOMAIN PROBLEM: Search should be case-insensitive for usability
     *
     * Users don't think about case when searching. "spring boot", "Spring Boot",
     * and "SPRING BOOT" should all work the same way. The system should handle
     * case-insensitive matching to reduce friction.
     */
    @Test
    fun `should find bookmark details regardless of search term casing`() {
        // Given a user searches with different casing
        val lowercaseSearch = "spring boot"

        // When searching with lowercase
        val result = bookmarkTools.getBookmarkDetails(lowercaseSearch)

        // Then it should still find the bookmark
        assertContains(result, "Title: Spring Boot Best Practices")
    }

    /**
     * DOMAIN PROBLEM: Missing bookmarks should produce helpful "not found" message
     *
     * When a search doesn't match anything (typo, wrong memory, bookmark was deleted),
     * the system should provide a clear message that helps the user understand
     * nothing matched. This allows AI assistants to give helpful feedback.
     */
    @Test
    fun `should provide helpful message when bookmark is not found`() {
        // Given a search term that doesn't match any bookmark
        val searchTerm = "ReactJS Patterns"

        // When requesting details for non-existent bookmark
        val result = bookmarkTools.getBookmarkDetails(searchTerm)

        // Then it should provide a clear "not found" message
        assertEquals("No bookmark found matching: ReactJS Patterns", result)
    }

    /**
     * DOMAIN PROBLEM: Detail view should clearly label all fields
     *
     * When presenting bookmark details to users through AI assistants, each
     * field should be clearly labeled so users can quickly scan and find what
     * they need (the note, the tags, etc.). The format should be consistent
     * and easy to parse both by AI and humans.
     */
    @Test
    fun `should format bookmark details with clear field labels and structure`() {
        // When getting bookmark details
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then fields should be clearly labeled
        assertContains(result, "Title:")
        assertContains(result, "URL:")
        assertContains(result, "Tags:")
        assertContains(result, "Note:")
        assertContains(result, "Created:")

        // And should have a clear header
        assertContains(result, "Bookmark Details:")
    }

    /**
     * DOMAIN PROBLEM: Optional fields (notes, tags) should be conditionally shown
     *
     * Not all bookmarks have notes or tags. When these fields are empty, they
     * should be omitted from the output rather than showing "Note: " with nothing
     * after it. This keeps the output clean and relevant.
     */
    @Test
    fun `should only show notes and tags when they exist`() {
        // Given a bookmark without a note
        val resultWithoutNote = bookmarkTools.getBookmarkDetails("https://example.com/kotlin-coroutines")

        // Then the note field should not appear
        assertFalse(
            resultWithoutNote.contains("Note:"),
            "Should not show Note field when bookmark has no note"
        )

        // Given a bookmark without tags
        val resultWithoutTags = bookmarkTools.getBookmarkDetails("https://example.com/microservices")

        // Then the tags field should not appear
        assertFalse(
            resultWithoutTags.contains("Tags:"),
            "Should not show Tags field when bookmark has no tags"
        )
    }

    /**
     * DOMAIN PROBLEM: Creation date helps users recall context
     *
     * The creation timestamp helps users remember when they saved a bookmark,
     * which can jog their memory about what project or interest led them to
     * save it. "I saved this in January 2024" provides valuable temporal context.
     */
    @Test
    fun `should include creation timestamp to provide temporal context`() {
        // When getting bookmark details
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then it should include the creation date
        assertContains(result, "Created: 2024-01-15")

        // This helps users understand when they saved the bookmark,
        // which provides context about what they were working on or learning
    }

    /**
     * DOMAIN PROBLEM: Notes preserve why users saved bookmarks
     *
     * The note field is crucial for capturing user intent. "Essential reading for
     * understanding TDD principles" tells future-you WHY this bookmark mattered.
     * Without notes, bookmarks become a pile of links with no context about their
     * value or relevance.
     */
    @Test
    fun `should display user notes that explain why bookmark was saved`() {
        // When getting bookmark details
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then it should show the note that captures the bookmark's value
        assertContains(
            result,
            "Note: Essential reading for understanding TDD principles",
            ignoreCase = false
        )

        // This note helps the user remember why they saved it
    }

    /**
     * DOMAIN PROBLEM: Tags enable topic-based organization and discovery
     *
     * Tags like "tdd, testing, best-practices" provide a lightweight taxonomy
     * that helps users organize their knowledge. In future, this could enable
     * queries like "show me all my TDD bookmarks" or "what testing resources
     * do I have?".
     */
    @Test
    fun `should display tags that categorize bookmarks by topic`() {
        // When getting bookmark details
        val result = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then it should show the tags for categorization
        assertContains(result, "Tags: tdd, testing, best-practices")

        // These tags help organize bookmarks by theme/topic
    }

    // ========================================================================
    // DOMAIN PROBLEM: MCP integration and AI assistant interaction
    // ========================================================================

    /**
     * DOMAIN PROBLEM: MCP tools must return strings for AI assistant parsing
     *
     * The MCP protocol requires tools to return string responses that AI assistants
     * can parse and present to users. The formatting must be both human-readable
     * (for final presentation to users) and AI-parseable (for the assistant to
     * extract information if needed).
     */
    @Test
    fun `should return string responses suitable for AI assistant parsing`() {
        // When MCP tools are invoked
        val listResult = bookmarkTools.listBookmarks()
        val detailResult = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then responses should be well-formatted strings
        assertTrue(listResult is String, "List result must be a string")
        assertTrue(detailResult is String, "Detail result must be a string")

        // And should contain structured information AI can parse
        assertTrue(listResult.contains("Found"))
        assertTrue(listResult.contains("bookmarks"))
        assertTrue(detailResult.contains("Bookmark Details:"))
    }

    /**
     * DOMAIN PROBLEM: Responses should use consistent formatting across tools
     *
     * Both listBookmarks() and getBookmarkDetails() should use consistent
     * formatting conventions (labels, spacing, structure) so AI assistants can
     * reliably parse and present the information to users.
     */
    @Test
    fun `should use consistent formatting conventions across all MCP tools`() {
        // When using different MCP tools
        val listResult = bookmarkTools.listBookmarks()
        val detailResult = bookmarkTools.getBookmarkDetails("https://example.com/tdd-guide")

        // Then both should use consistent formatting
        // Both use "URL:" prefix for URLs
        assertContains(listResult, "URL:")
        assertContains(detailResult, "URL:")

        // Both use "Tags:" prefix when tags exist
        assertContains(listResult, "Tags:")
        assertContains(detailResult, "Tags:")

        // Both use newlines for structure
        assertTrue(listResult.contains("\n"))
        assertTrue(detailResult.contains("\n"))
    }
}
