package com.github.davidlislc.stocktickers

import java.nio.file.Path
import java.util.Locale

object SpdrSectorHoldingsDownloader {
    
    fun downloadFundHoldings(fund: String): List<String> =
        downloadHoldings(fund, Path.of("."))

    private fun downloadHoldings(
        fund: String,
        outputDirectory: Path?
    ): List<String> {
        val filename = "holdings-daily-us-en-${fund.lowercase(Locale.ROOT)}.xlsx"
        return HoldingsDownloader(
            url = "${DEFAULT_HOLDINGS_BASE_URL.trimEnd('/')}/$filename",
            outputPath = outputDirectory?.resolve(filename)
        ).ingest()
    }

    val SPDR_SECTORS: ArrayList<String>
        get() = ArrayList(
            mutableListOf(
                "XLC", "XLY", "XLP", "XLE", "XLF", "XLV", "XLI", "XLB", "XLRE", "XLK", "XLU"
            )
        )

    fun downloadSpdrSector(
    ): Map<String, List<String>> =
        SPDR_SECTORS.associateWith { fund ->
            downloadFundHoldings(fund)
        }
}

fun main() {
    val runSpdrHoldings = SpdrSectorHoldingsDownloader.downloadSpdrSector()
    println(runSpdrHoldings)

    for ((fund, tickers) in runSpdrHoldings) {
        println("$fund Count: ${tickers.size}")
        println("$fund Tickers: $tickers")
    }

    val singleFundTickers = SpdrSectorHoldingsDownloader.downloadFundHoldings("XOP")
    println("Fund XOP Count: ${singleFundTickers.size}")
    println("Fund XOP Tickers: $singleFundTickers")
}