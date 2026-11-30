package com.github.davidlislc.stocktickers

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class HoldingsDownloaderTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `downloads every sector workbook to its own file and extracts tickers`() {
        val bytes = XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet("holdings")
            sheet.createRow(0).apply {
                createCell(0).setCellValue("Name")
                createCell(1).setCellValue("Ticker")
            }
            sheet.createRow(1).apply {
                createCell(0).setCellValue("Example")
                createCell(1).setCellValue("ABC")
            }
            ByteArrayOutputStream().use { output ->
                workbook.write(output)
                output.toByteArray()
            }
        }
        val paths = Collections.synchronizedList(mutableListOf<String>())
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/funds/") { exchange ->
            paths.add(exchange.requestURI.path)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val outputDirectory = tempDir.resolve("workbooks")
            val results = runSpdrHoldings("http://127.0.0.1:${server.address.port}/funds/", outputDirectory)
            val funds = listOf("XLC", "XLY", "XLP", "XLE", "XLF", "XLV", "XLI", "XLB", "XLRE", "XLK", "XLU")
            val filenames = funds.map { "holdings-daily-us-en-${it.lowercase()}.xlsx" }

            assertEquals(funds, results.keys.toList())
            assertEquals(funds.map { listOf("ABC") }, results.values.toList())
            assertEquals(filenames.map { "/funds/$it" }, paths)
            filenames.forEach { assertArrayEquals(bytes, Files.readAllBytes(outputDirectory.resolve(it))) }
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `stops and propagates download errors`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val requests = AtomicInteger()
        server.createContext("/") { exchange ->
            requests.incrementAndGet()
            exchange.sendResponseHeaders(503, -1)
            exchange.close()
        }
        server.start()
        try {
            assertThrows(IOException::class.java) {
                runSpdrHoldings("http://127.0.0.1:${server.address.port}", tempDir)
            }
            assertThrows(IOException::class.java) {
                downloadAllTickers("http://127.0.0.1:${server.address.port}")
            }
            assertEquals(2, requests.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `downloads ticker lists keyed by all eleven funds`() {
        val requests = Collections.synchronizedList(mutableListOf<String>())
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/funds/") { exchange ->
            val path = exchange.requestURI.path
            requests.add(path)
            val ticker = path.substringAfterLast('-').removeSuffix(".xlsx").uppercase()
            val bytes = XSSFWorkbook().use { workbook ->
                val sheet = workbook.createSheet("holdings")
                sheet.createRow(0).apply {
                    createCell(0).setCellValue("Name")
                    createCell(1).setCellValue("Ticker")
                }
                sheet.createRow(1).apply {
                    createCell(0).setCellValue("Example")
                    createCell(1).setCellValue(ticker)
                }
                ByteArrayOutputStream().use { output ->
                    workbook.write(output)
                    output.toByteArray()
                }
            }
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val results: Map<String, ArrayList<String>> =
                downloadAllTickers("http://127.0.0.1:${server.address.port}/funds")
            val funds = listOf("XLC", "XLY", "XLP", "XLE", "XLF", "XLV", "XLI", "XLB", "XLRE", "XLK", "XLU")
            assertEquals(funds, results.keys.toList())
            assertEquals(funds.associateWith { arrayListOf(it) }, results)
            assertEquals(funds.map { "/funds/holdings-daily-us-en-${it.lowercase()}.xlsx" }, requests)
        } finally {
            server.stop(0)
        }
    }
}
