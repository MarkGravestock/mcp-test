package com.example.demo.service

import com.example.demo.model.Bookmark
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ResourceLoader
import org.springframework.stereotype.Service
import java.io.InputStreamReader
import java.time.Instant
import jakarta.annotation.PostConstruct

@Service
class BookmarkService(
    @Value("\${bookmarks.csv.path:export.csv}")
    private val csvPath: String,
    private val resourceLoader: ResourceLoader
) {
    private val bookmarks = mutableListOf<Bookmark>()

    @PostConstruct
    fun loadBookmarks() {
        try {
            val resource = resourceLoader.getResource("classpath:$csvPath")
            val reader = InputStreamReader(resource.inputStream)
            val csvParser = CSVParser(reader, CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build())

            csvParser.use { parser ->
                parser.forEach { record ->
                    val title = record.get("title") ?: ""
                    val note = record.get("note") ?: ""
                    val url = record.get("url") ?: ""
                    val tags = record.get("tags") ?: ""
                    val createdStr = record.get("created") ?: ""

                    val created = if (createdStr.isNotBlank()) {
                        try {
                            Instant.parse(createdStr)
                        } catch (e: Exception) {
                            Instant.now()
                        }
                    } else {
                        Instant.now()
                    }

                    if (url.isNotBlank()) {
                        bookmarks.add(Bookmark(title, note, url, tags, created))
                    }
                }
            }
            println("Loaded ${bookmarks.size} bookmarks from classpath:$csvPath")
        } catch (e: Exception) {
            println("Error loading bookmarks: ${e.message}")
            e.printStackTrace()
        }
    }

    fun getAllBookmarks(): List<Bookmark> {
        return bookmarks.toList()
    }

    fun findBookmark(identifier: String): Bookmark? {
        return bookmarks.find {
            it.url.equals(identifier, ignoreCase = true) ||
            it.title.equals(identifier, ignoreCase = true) ||
            it.title.contains(identifier, ignoreCase = true)
        }
    }
}
