package com.github.davidlislc.stocktickers

import java.nio.file.Files
import java.nio.file.Path

internal const val DEFAULT_HOLDINGS_BASE_URL =
    "https://www.ssga.com/us/en/intermediary/library-content/products/fund-data/etfs/us"

class HoldingsDownloader(
    private val extractor: SsgaHoldingsExtractor = SsgaHoldingsExtractor(),
    private val url: String = DEFAULT_XLC_URL,
    private val outputPath: Path? = Path.of("holdings-daily-us-en-xlc.xlsx")
) {
    fun ingest(): List<String> {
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
