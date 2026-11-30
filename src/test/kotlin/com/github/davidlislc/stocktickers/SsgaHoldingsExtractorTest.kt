package com.github.davidlislc.stocktickers

import java.io.ByteArrayOutputStream
import java.util.Locale
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SsgaHoldingsExtractorTest {
    @Test
    fun `extracts unique letter-only tickers independent of default locale`() {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            val workbookBytes = XSSFWorkbook().use { workbook ->
                val sheet = workbook.createSheet("holdings")
                val header = sheet.createRow(0)
                header.createCell(1).setCellValue("Name")
                header.createCell(3).setCellValue("Ticker")

                sheet.createRow(1).apply {
                    createCell(1).setCellValue("Example company")
                    createCell(3).setCellValue("aapl")
                }
                sheet.createRow(2).apply {
                    createCell(1).setCellValue("Duplicate")
                    createCell(3).setCellValue("AAPL")
                }
                sheet.createRow(3).apply {
                    createCell(1).setCellValue("Punctuation")
                    createCell(3).setCellValue("BRK.B")
                }
                sheet.createRow(4).apply {
                    createCell(1).setCellValue("Another company")
                    createCell(3).setCellValue("i")
                }
                sheet.createRow(5).createCell(1).setCellValue("Before investing, read the prospectus")
                sheet.createRow(6).apply {
                    createCell(1).setCellValue("After footer")
                    createCell(3).setCellValue("SHOULDNOTAPPEAR")
                }

                ByteArrayOutputStream().use { output ->
                    workbook.write(output)
                    output.toByteArray()
                }
            }

            assertEquals(
                listOf("AAPL", "I"),
                SsgaHoldingsExtractor().extractLetterOnlyTickers(workbookBytes)
            )
        } finally {
            Locale.setDefault(originalLocale)
        }
    }
}
