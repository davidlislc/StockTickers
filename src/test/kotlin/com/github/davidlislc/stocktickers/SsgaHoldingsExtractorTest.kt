package com.github.davidlislc.stocktickers

import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream

class SsgaHoldingsExtractorTest {
    private val extractor = SsgaHoldingsExtractor()

    @Test
    fun `extracts letter-only tickers from reordered case-insensitive headers`() {
        val workbook = workbookWithRows(
            listOf(
                listOf("Other", "tIcKeR", "nAmE"),
                listOf("ignored", "aapl", "Apple Inc."),
                listOf("ignored", "BRK.B", "Berkshire Hathaway"),
                listOf("ignored", "123", "Numeric ticker"),
                listOf("ignored", "aapl", "Duplicate Apple"),
                listOf("ignored", "MSFT1", "Ticker with number")
            )
        )

        assertEquals(listOf("AAPL"), extractor.extractLetterOnlyTickers(workbook))
    }

    @Test
    fun `stops reading at a footer row`() {
        val workbook = workbookWithRows(
            listOf(
                listOf("Name", "Ticker"),
                listOf("Apple Inc.", "AAPL"),
                listOf("Distributor: Example Corp.", ""),
                listOf("Microsoft Corporation", "MSFT")
            )
        )

        assertEquals(listOf("AAPL"), extractor.extractLetterOnlyTickers(workbook))
    }

    @Test
    fun `throws when the configured sheet is missing`() {
        val workbook = workbookWithRows(emptyList(), "other")

        val exception = assertThrows(IllegalArgumentException::class.java) {
            extractor.extractLetterOnlyTickers(workbook)
        }

        assertEquals("Sheet 'holdings' not found in workbook", exception.message)
    }

    @Test
    fun `throws when name and ticker headers cannot be located`() {
        val workbook = workbookWithRows(
            listOf(
                listOf("Company", "Symbol"),
                listOf("Apple Inc.", "AAPL")
            )
        )

        val exception = assertThrows(IllegalArgumentException::class.java) {
            extractor.extractLetterOnlyTickers(workbook)
        }

        assertEquals("Could not locate 'Name' and 'Ticker' header columns", exception.message)
    }

    private fun workbookWithRows(
        rows: List<List<String>>,
        sheetName: String = "holdings"
    ): ByteArray {
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet(sheetName)
            rows.forEachIndexed { rowIndex, values ->
                val row = sheet.createRow(rowIndex)
                values.forEachIndexed { cellIndex, value ->
                    row.createCell(cellIndex).setCellValue(value)
                }
            }

            return ByteArrayOutputStream().use { output ->
                workbook.write(output)
                output.toByteArray()
            }
        }
    }
}
