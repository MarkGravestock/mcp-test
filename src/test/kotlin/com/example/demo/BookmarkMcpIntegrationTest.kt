package com.example.demo

import com.fasterxml.jackson.databind.ObjectMapper
import io.modelcontextprotocol.client.McpClient
import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport
import io.modelcontextprotocol.spec.McpSchema
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.context.ActiveProfiles
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Integration tests for the MCP server using actual MCP client protocol communication.
 *
 * These tests start the Spring Boot server and communicate with it via HTTP/SSE
 * using the MCP JSON-RPC protocol.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BookmarkMcpIntegrationTest {

    @LocalServerPort
    private var serverPort: Int = 0

    private lateinit var mcpClient: McpSyncClient
    private val objectMapper = ObjectMapper()
    private val ssePath = "/sse"

    @BeforeEach
    fun setUp() {
        System.err.println("=== MCP Integration Test Setup ===")

        val serverBaseUrl = "http://localhost:$serverPort"
        System.err.println("Server running on port $serverPort")

        // Create HTTP SSE client transport
        System.err.println("Creating HttpClientSseClientTransport for $serverBaseUrl$ssePath...")
        val transport = HttpClientSseClientTransport.builder(serverBaseUrl)
            .sseEndpoint(ssePath)
            .build()

        System.err.println("Creating MCP client...")
        mcpClient = McpClient.sync(transport)
            .requestTimeout(Duration.ofSeconds(10))
            .build()

        System.err.println("Initializing MCP client...")
        val initResult = mcpClient.initialize()
        System.err.println("MCP client initialized successfully!")
        System.err.println("Server info: ${initResult.serverInfo}")
        System.err.println("Protocol version: ${initResult.protocolVersion}")
    }

    @AfterEach
    fun tearDown() {
        System.err.println("Closing MCP client...")
        mcpClient.closeGracefully()
        System.err.println("MCP client closed!")
    }

    @Test
    fun `should list available tools via MCP protocol`() {
        System.err.println("=== Starting listTools test ===")

        System.err.println("Calling listTools()...")
        val tools = mcpClient.listTools()
        System.err.println("listTools() returned: ${tools.tools.size} tools")

        assertEquals(2, tools.tools.size)

        val toolNames = tools.tools.map { it.name }
        assertTrue(toolNames.contains("listBookmarks"))
        assertTrue(toolNames.contains("getBookmarkDetails"))

        System.err.println("=== Test completed successfully ===")
    }

    @Test
    fun `should call listBookmarks tool and return structured data`() {
        val request = McpSchema.CallToolRequest.builder()
            .name("listBookmarks")
            .arguments(emptyMap<String, Any>())
            .build()

        val result = mcpClient.callTool(request)

        assertNotNull(result)
        assertTrue(result.content.isNotEmpty())

        // Get the first content item which should be TextContent
        val content = result.content[0] as McpSchema.TextContent
        val jsonResponse = objectMapper.readTree(content.text)

        assertTrue(jsonResponse.has("count"))
        assertTrue(jsonResponse.has("bookmarks"))

        val count = jsonResponse.get("count").asInt()
        assertEquals(5, count)

        val bookmarks = jsonResponse.get("bookmarks")
        assertTrue(bookmarks.isArray)
        assertEquals(5, bookmarks.size())
    }

    @Test
    fun `should call getBookmarkDetails with URL and return bookmark data`() {
        val params = mapOf<String, Any>("identifier" to "https://example.com/tdd-guide")
        val request = McpSchema.CallToolRequest.builder()
            .name("getBookmarkDetails")
            .arguments(params)
            .build()

        val result = mcpClient.callTool(request)

        assertNotNull(result)
        assertTrue(result.content.isNotEmpty())

        val content = result.content[0] as McpSchema.TextContent
        val jsonResponse = objectMapper.readTree(content.text)

        assertEquals("Test-Driven Development Guide", jsonResponse.get("title").asText())
        assertEquals("https://example.com/tdd-guide", jsonResponse.get("url").asText())
        assertEquals("Essential reading for understanding TDD principles", jsonResponse.get("note").asText())

        val tags = jsonResponse.get("tags")
        assertTrue(tags.isArray)
        assertEquals(3, tags.size())
    }
}
