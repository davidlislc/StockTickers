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

`SpdrSectorHoldingsDownloader.downloadSpdrSector()` downloads each configured SPDR
sector fund workbook to the current directory and returns its extracted
letter-only tickers keyed by fund symbol. Pass an output directory to save the
workbooks elsewhere:

```kotlin
import com.github.davidlislc.stocktickers.SpdrSectorHoldingsDownloader
import java.nio.file.Path

val tickersByFund = SpdrSectorHoldingsDownloader.runSpdrHoldings(
    outputDirectory = Path.of("holdings")
)
```

Workbooks are named `holdings-daily-us-en-<fund>.xlsx`; existing files with
those names are overwritten. Download, write, and parsing errors are propagated,
and stop processing subsequent funds.

To download a single fund, use `SpdrSectorHoldingsDownloader.downloadHoldings("XLC")`.
This downloads and saves that fund's workbook in the current directory.

To download the tickers without saving workbooks, use
`SpdrSectorHoldingsDownloader.downloadAllTickers()`:

```kotlin
import com.github.davidlislc.stocktickers.SpdrSectorHoldingsDownloader

val tickerLists: Map<String, ArrayList<String>> =
    SpdrSectorHoldingsDownloader.downloadAllTickers()
val xlcTickers = tickerLists["XLC"]
```

The result maps each of the 11 fund symbols to its list of letter-only tickers.
Download and parsing errors are propagated rather than returning partial results.
