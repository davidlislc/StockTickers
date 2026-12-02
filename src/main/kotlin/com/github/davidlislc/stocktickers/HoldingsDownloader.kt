package com.github.davidlislc.stocktickers

import java.nio.file.Files
import java.nio.file.Path
import org.apache.logging.log4j.LogManager

internal const val DEFAULT_HOLDINGS_BASE_URL =
    "https://www.ssga.com/us/en/intermediary/library-content/products/fund-data/etfs/us"

class HoldingsDownloader(
    private val extractor: SsgaHoldingsExtractor = SsgaHoldingsExtractor(),
    private val url: String = DEFAULT_XLC_URL,
    private val outputPath: Path? = Path.of("holdings-daily-us-en-xlc.xlsx")
) {
    private val logger = LogManager.getLogger(HoldingsDownloader::class.java)

    fun ingest(): List<String> {
        logger.info("Downloading holdings workbook from {}", url)
        val bytes = extractor.downloadBytes(url)
        logger.debug("Downloaded {} bytes from {}", bytes.size, url)
        outputPath?.let { path ->
            path.parent?.let { Files.createDirectories(it) }
            Files.write(path, bytes)
            logger.info("Saved holdings workbook to {}", path.toAbsolutePath())
        }
        val tickers = extractor.extractLetterOnlyTickers(bytes)
        logger.info("Extracted {} unique tickers from {}", tickers.size, url)
        return tickers
    }

    companion object {
        const val DEFAULT_XLC_URL: String =
            "$DEFAULT_HOLDINGS_BASE_URL/holdings-daily-us-en-xlc.xlsx"
    }
}
