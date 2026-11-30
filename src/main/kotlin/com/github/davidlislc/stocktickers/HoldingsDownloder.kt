package com.github.davidlislc.stocktickers

import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

private const val DEFAULT_HOLDINGS_BASE_URL =
    "https://www.ssga.com/us/en/intermediary/library-content/products/fund-data/etfs/us"

class HoldingsDownloader(
    private val extractor: SsgaHoldingsExtractor = SsgaHoldingsExtractor(),
    private val url: String = DEFAULT_XLC_URL,
    private val outputPath: Path? = Path.of("holdings-daily-us-en-xlc.xlsx")
) {
    fun run(): List<String> {
        val bytes = extractor.downloadBytes(url)
        outputPath?.let { path ->
            path.parent?.let { Files.createDirectories(it) }
            Files.write(path, bytes)
        }
        return extractor.extractLetterOnlyTickers(bytes)
    }

    companion object {
        const val DEFAULT_XLC_URL: String =
            "$DEFAULT_HOLDINGS_BASE_URL/holdings-daily-us-en-xlc.xlsx"
    }
}

val sPDRHoldingsFiles: ArrayList<String>
    get() = ArrayList(
        mutableListOf(
            "XLC", "XLY", "XLP", "XLE", "XLF", "XLV", "XLI", "XLB", "XLRE", "XLK", "XLU"
        )
    )

fun runSpdrHoldings(
    baseUrl: String = DEFAULT_HOLDINGS_BASE_URL,
    outputDirectory: Path = Path.of(".")
): Map<String, List<String>> = runSpdrHoldingsInternal(baseUrl, outputDirectory)

private fun runSpdrHoldingsInternal(baseUrl: String, outputDirectory: Path?): Map<String, List<String>> =
    sPDRHoldingsFiles.associateWith { fund ->
        val filename = "holdings-daily-us-en-${fund.lowercase(Locale.ROOT)}.xlsx"
        HoldingsDownloader(
            url = "${baseUrl.trimEnd('/')}/$filename",
            outputPath = outputDirectory?.resolve(filename)
        ).run()
    }

fun downloadAllTickers(
    baseUrl: String = DEFAULT_HOLDINGS_BASE_URL
): Map<String, ArrayList<String>> =
    runSpdrHoldingsInternal(baseUrl, outputDirectory = null).mapValues { ArrayList(it.value) }

fun main() {
    for ((fund, tickers) in runSpdrHoldings()) {
        println("$fund Count: ${tickers.size}")
        println("$fund Tickers: $tickers")
    }
    val allTickers = downloadAllTickers()
    allTickers.forEach { (fund, tickers) ->
        println("Fund $fund Count: ${tickers.size}")
        println("Fund $fund Tickers: $tickers")
    }
}
