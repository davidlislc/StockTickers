package com.github.davidlislc.stocktickers

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.URL
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ExcelReaderTest {
    @Test
    fun `downloads and parses xlsx and xls rows`() {
        for (workbook in listOf(XSSFWorkbook(), HSSFWorkbook())) {
            val bytes = workbook.use {
                val sheet = it.createSheet("holdings")
                val header = sheet.createRow(0)
                header.createCell(0).setCellValue("Ticker")
                header.createCell(2).setCellValue("Weight")
                val row = sheet.createRow(1)
                row.createCell(0).setCellValue("ABC")
                row.createCell(2).setCellValue(12.5)
                row.createCell(3).cellFormula = "1+1"
                it.createSheet("ignored").createRow(0).createCell(0).setCellValue("ignored")
                ByteArrayOutputStream().use { output ->
                    it.write(output)
                    output.toByteArray()
                }
            }
            withServer(bytes) { url ->
                assertEquals(
                    arrayListOf(
                        arrayListOf("Ticker", "", "Weight"),
                        arrayListOf("ABC", "", "12.5", "1+1")
                    ),
                    ExcelReader.downloadRows(url)
                )
            }
        }
    }

    @Test
    fun `empty sheet returns no rows`() {
        val bytes = XSSFWorkbook().use { workbook: Workbook ->
            workbook.createSheet()
            ByteArrayOutputStream().use { output ->
                workbook.write(output)
                output.toByteArray()
            }
        }
        withServer(bytes) { url -> assertEquals(emptyList<List<String>>(), ExcelReader.downloadRows(url)) }
    }

    @Test
    fun `invalid workbook errors are propagated`() {
        withServer("not an Excel file".toByteArray()) { url ->
            assertThrows(Exception::class.java) { ExcelReader.downloadRows(url) }
        }
    }

    private fun withServer(bytes: ByteArray, block: (URL) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/workbook") { exchange ->
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            block(URL("http://127.0.0.1:${server.address.port}/workbook"))
        } finally {
            server.stop(0)
        }
    }
}
