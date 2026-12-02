package com.github.davidlislc.stocktickers

import org.apache.logging.log4j.LogManager
import java.nio.file.Path
import java.util.Locale

object SpdrSectorHoldingsDownloader {
    private val logger = LogManager.getLogger(SpdrSectorHoldingsDownloader::class.java)
    
    fun downloadFundHoldings(fund: String): List<String> =
        downloadHoldings(fund, Path.of("."))

    private fun downloadHoldings(
        fund: String,
        outputDirectory: Path?
    ): List<String> {
        val filename = "holdings-daily-us-en-${fund.lowercase(Locale.ROOT)}.xlsx"
        logger.info("Downloading holdings for fund {}", fund)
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
    val logger = LogManager.getLogger("StockTickers")
    try {
        val runSpdrHoldings = SpdrSectorHoldingsDownloader.downloadSpdrSector()

        for ((fund, tickers) in runSpdrHoldings) {
            logger.info("{} ticker count: {}", fund, tickers.size)
            logger.debug("{} tickers: {}", fund, tickers)
        }

        val singleFundTickers = SpdrSectorHoldingsDownloader.downloadFundHoldings("XOP")
        logger.info("XOP ticker count: {}", singleFundTickers.size)
        logger.debug("XOP tickers: {}", singleFundTickers)
    } catch (ex: Exception) {
        logger.error("Stock ticker processing failed", ex)
        throw ex
    }
}