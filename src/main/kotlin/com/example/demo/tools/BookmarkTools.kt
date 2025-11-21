package com.example.demo.tools

import com.example.demo.service.BookmarkService
import org.springaicommunity.mcp.annotation.McpTool
import org.springframework.stereotype.Component

@Component
class BookmarkTools(
    private val bookmarkService: BookmarkService
) {

    @McpTool(
        description = "Lists all bookmarks with their title, URL, and tags. " +
                "Returns a formatted list of all available bookmarks."
    )
    fun listBookmarks(): String {
        val bookmarks = bookmarkService.getAllBookmarks()

        if (bookmarks.isEmpty()) {
            return "No bookmarks found."
        }

        val result = StringBuilder()
        result.append("Found ${bookmarks.size} bookmarks:\n\n")

        bookmarks.forEachIndexed { index, bookmark ->
            result.append("${index + 1}. ${bookmark.title}\n")
            result.append("   URL: ${bookmark.url}\n")
            if (bookmark.tags.isNotBlank()) {
                result.append("   Tags: ${bookmark.tags}\n")
            }
            result.append("\n")
        }

        return result.toString()
    }

    @McpTool(
        description = "Gets detailed information for a specific bookmark. " +
                "Provide either the full URL or a part of the title to find the bookmark. " +
                "Returns the title, URL, tags, note/description, and creation date."
    )
    fun getBookmarkDetails(
        identifier: String
    ): String {
        val bookmark = bookmarkService.findBookmark(identifier)

        if (bookmark == null) {
            return "No bookmark found matching: $identifier"
        }

        val result = StringBuilder()
        result.append("Bookmark Details:\n\n")
        result.append("Title: ${bookmark.title}\n")
        result.append("URL: ${bookmark.url}\n")

        if (bookmark.tags.isNotBlank()) {
            result.append("Tags: ${bookmark.tags}\n")
        }

        if (bookmark.note.isNotBlank()) {
            result.append("Note: ${bookmark.note}\n")
        }

        result.append("Created: ${bookmark.created}\n")

        return result.toString()
    }
}
