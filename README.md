# StockTickers
A kotlin library to download common tickers for common SPDR sector ETFs

## Build

Requires JDK 17 and Maven. Run `mvn test` to test or `mvn package` to build the library.

## Usage

```kotlin
import com.github.davidlislc.stocktickers.ExcelReader
import java.net.URL

val rows: ArrayList<ArrayList<String>> = ExcelReader.downloadRows(URL("https://example.com/holdings.xlsx"))
```

The reader downloads an `.xls` or `.xlsx` workbook and returns the defined rows
of its first sheet in order, including headers. Each inner list contains the
formatted cell values in column order; missing cells within a row become empty
strings. Formula cells contain the formula text rather than a calculated value.
An empty workbook returns an empty list. Download and workbook parsing errors
are propagated to the caller.
