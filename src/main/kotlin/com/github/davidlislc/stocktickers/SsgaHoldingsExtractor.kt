package com.github.davidlislc.stocktickers

import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.logging.log4j.LogManager
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Locale

class SsgaHoldingsExtractor(
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build(),
    private val requestTimeout: Duration = Duration.ofSeconds(30),
    private val sheetName: String = "holdings",
    private val onlyLettersRegex: Regex = Regex("^[A-Za-z]+$")
) {
    private val formatter = DataFormatter(Locale.ROOT)
    private val logger = LogManager.getLogger(SsgaHoldingsExtractor::class.java)

    fun downloadBytes(url: String): ByteArray {
        logger.debug("Sending holdings download request to {}", url)
        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(requestTimeout)
            .header("User-Agent", "Mozilla/5.0 (compatible; KFinance/0.1)")
            .header("Accept", "*/*")
            .GET()
            .build()

        val response = try {
            httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
        } catch (ex: InterruptedException) {
            Thread.currentThread().interrupt()
            logger.error("Download interrupted for {}", url, ex)
            throw IOException("Interrupted while downloading $url", ex)
        }

        if (response.statusCode() !in 200..299) {
            logger.error("Download from {} returned HTTP {}", url, response.statusCode())
            throw IOException("Failed to download $url: HTTP ${response.statusCode()}")
        }

        val bytes = response.body()
        logger.debug("Received {} bytes from {}", bytes.size, url)
        return bytes
    }

    fun extractLetterOnlyTickers(xlsxBytes: ByteArray): List<String> {
        WorkbookFactory.create(ByteArrayInputStream(xlsxBytes)).use { workbook ->
            val sheet = workbook.getSheet(sheetName)
                ?: throw IllegalArgumentException("Sheet '$sheetName' not found in workbook")

            var nameColIdx = -1
            var tickerColIdx = -1
            var headerRowIdx = -1

            for (row in sheet) {
                val cells = readRowCells(row)
                val nIdx = cells.indexOfFirst { it.equals("Name", ignoreCase = true) }
                val tIdx = cells.indexOfFirst { it.equals("Ticker", ignoreCase = true) }
                if (nIdx >= 0 && tIdx >= 0) {
                    nameColIdx = nIdx
                    tickerColIdx = tIdx
                    headerRowIdx = row.rowNum
                    break
                }
            }

            require(headerRowIdx >= 0) { "Could not locate 'Name' and 'Ticker' header columns" }

            val tickers = mutableListOf<String>()

            for (row in sheet) {
                if (row.rowNum <= headerRowIdx) continue

                val name = cellText(row, nameColIdx).trim()
                val ticker = cellText(row, tickerColIdx).trim()

                if (isFooterRow(name)) {
                    break
                }

                if (ticker.isNotEmpty() && onlyLettersRegex.matches(ticker)) {
                    tickers.add(ticker.uppercase(Locale.ROOT))
                }
            }

            return tickers.distinct()
        }
    }

    fun fetchLetterOnlyTickers(url: String): List<String> {
        val bytes = downloadBytes(url)
        return extractLetterOnlyTickers(bytes)
    }

    private fun isFooterRow(name: String): Boolean =
        name.startsWith("Distributor:", ignoreCase = true) ||
            name.startsWith("Before investing", ignoreCase = true) ||
            name.startsWith("Not FDIC Insured", ignoreCase = true) ||
            name.startsWith("©", ignoreCase = true) ||
            name.length > 100

    private fun readRowCells(row: Row): List<String> {
        val lastCell = row.lastCellNum.toInt()
        if (lastCell <= 0) return emptyList()
        return (0 until lastCell).map { idx ->
            formatter.formatCellValue(row.getCell(idx)).trim()
        }
    }

    private fun cellText(row: Row, colIdx: Int): String {
        if (colIdx < 0 || colIdx >= row.lastCellNum) return ""
        return formatter.formatCellValue(row.getCell(colIdx))
    }
}
