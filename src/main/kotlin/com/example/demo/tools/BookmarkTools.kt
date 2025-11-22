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
                "Returns a structured list of all available bookmarks."
    )
    fun listBookmarks(): BookmarksListResult {
        val bookmarks = bookmarkService.getAllBookmarks()

        return BookmarksListResult(
            count = bookmarks.size,
            bookmarks = bookmarks.map { bookmark ->
                BookmarkSummary(
                    title = bookmark.title,
                    url = bookmark.url,
                    tags = bookmark.getTagsList()
                )
            }
        )
    }

    @McpTool(
        description = "Gets detailed information for a specific bookmark. " +
                "Provide either the full URL or a part of the title to find the bookmark. " +
                "Returns the title, URL, tags, note/description, and creation date."
    )
    fun getBookmarkDetails(identifier: String): BookmarkDetailResult? {
        val bookmark = bookmarkService.findBookmark(identifier) ?: return null

        return BookmarkDetailResult(
            title = bookmark.title,
            url = bookmark.url,
            tags = bookmark.getTagsList(),
            note = bookmark.note,
            created = bookmark.created
        )
    }
}
