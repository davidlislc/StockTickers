package com.github.davidlislc.stocktickers

import java.net.URL
import java.util.Locale
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory

object ExcelReader {
    fun downloadRows(url: URL): ArrayList<ArrayList<String>> {
        val connection = url.openConnection().apply {
            connectTimeout = 30_000
            readTimeout = 30_000
        }
        return connection.getInputStream().use { input ->
            WorkbookFactory.create(input).use { workbook ->
                val rows = ArrayList<ArrayList<String>>()
                if (workbook.numberOfSheets == 0) return rows

                val formatter = DataFormatter(Locale.ROOT)
                for (row in workbook.getSheetAt(0)) {
                    val cells = ArrayList<String>()
                    for (column in 0 until row.lastCellNum.toInt()) {
                        val cell = row.getCell(column)
                        cells.add(if (cell == null) "" else formatter.formatCellValue(cell))
                    }
                    rows.add(cells)
                }
                rows
            }
        }
    }
}
