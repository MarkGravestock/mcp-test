package com.example.demo.model

import java.time.Instant

data class Bookmark(
    val title: String,
    val note: String,
    val url: String,
    val tags: String,
    val created: Instant
) {
    fun getTagsList(): List<String> {
        return if (tags.isBlank()) emptyList()
        else tags.split(",").map { it.trim() }
    }
}
