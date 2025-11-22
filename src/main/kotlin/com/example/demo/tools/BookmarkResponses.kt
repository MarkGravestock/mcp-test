package com.example.demo.tools

import java.time.Instant

data class BookmarkSummary(
    val title: String,
    val url: String,
    val tags: List<String>
)

data class BookmarksListResult(
    val count: Int,
    val bookmarks: List<BookmarkSummary>
)

data class BookmarkDetailResult(
    val title: String,
    val url: String,
    val tags: List<String>,
    val note: String,
    val created: Instant
)
