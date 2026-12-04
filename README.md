# StockTickers
A kotlin library to download common tickers for common SPDR sector ETFs

## Build

Requires JDK 21 and Maven. Run `mvn test` to test or `mvn package` to build the library.
Log4j 2 is included for application and Apache POI logging. The default
console configuration is in `src/main/resources/log4j2.xml`; set the
`-Dlog4j.configurationFile=...` JVM option to use a custom configuration.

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

`SsgaHoldingsExtractor` can download an SSGA holdings workbook and extract its
letter-only tickers directly:

```kotlin
import com.github.davidlislc.stocktickers.SsgaHoldingsExtractor

val extractor = SsgaHoldingsExtractor()
val tickers = extractor.fetchLetterOnlyTickers(
    "https://example.com/holdings.xlsx"
)
```

The extractor reads the configured `holdings` sheet, locates the `Name` and
`Ticker` columns regardless of their order or header capitalization, and
returns unique tickers containing only ASCII letters in uppercase. It stops
when it reaches a recognized footer row. Non-success HTTP responses and
workbook parsing errors are propagated to the caller. Use
`extractLetterOnlyTickers(bytes)` to parse workbook bytes you already have.

`SpdrSectorHoldingsDownloader.downloadSpdrSector()` downloads each configured SPDR
sector fund workbook to the current directory and returns its extracted
letter-only tickers keyed by fund symbol:

```kotlin
import com.github.davidlislc.stocktickers.SpdrSectorHoldingsDownloader

val tickersByFund: Map<String, List<String>> =
    SpdrSectorHoldingsDownloader.downloadSpdrSector()
val xlcTickers = tickersByFund["XLC"]
```

Workbooks are named `holdings-daily-us-en-<fund>.xlsx`; existing files with
those names are overwritten. Download, write, and parsing errors are propagated,
and stop processing subsequent funds. The result maps each of the 11 fund
symbols in `SpdrSectorHoldingsDownloader.SPDR_SECTORS` to its ticker list.

To download a single fund and save its workbook in the current directory:

```kotlin
import com.github.davidlislc.stocktickers.SpdrSectorHoldingsDownloader

val tickers: List<String> = SpdrSectorHoldingsDownloader.downloadFundHoldings("XLC")
```

For a custom workbook URL or output path, use `HoldingsDownloader` directly.
Set `outputPath` to `null` to extract tickers without saving the workbook:

```kotlin
import com.github.davidlislc.stocktickers.HoldingsDownloader

val tickers: List<String> = HoldingsDownloader(
    url = HoldingsDownloader.DEFAULT_XLC_URL,
    outputPath = null
).ingest()
```

`CnbcQuoteClient` fetches a quote for one symbol per request:

```kotlin
import com.github.davidlislc.stocktickers.CnbcQuoteClient

val quote = CnbcQuoteClient().fetchQuotes("XLK")
println("${quote.symbol}: ${quote.marketCapView}")
```

`CnbcQuote` includes the fields in CNBC's formatted quote response. Values other
than the numeric response code are kept as strings, including formatted prices,
percentages, dates, and market capitalizations. Missing optional fields are
`null`. `parseQuotes(json)` can parse a response already obtained elsewhere.
HTTP errors, invalid responses, nonzero quote codes, and responses without
exactly one quote are reported as exceptions. This client does not persist quotes.

The `CnbcQuoteClient.main` helper requests each supplied symbol individually,
or all 11 SPDR sectors when given no arguments. Each returned quote is printed,
and request or parsing failures are propagated.
