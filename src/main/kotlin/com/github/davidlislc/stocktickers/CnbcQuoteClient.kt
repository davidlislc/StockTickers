package com.github.davidlislc.stocktickers

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

data class CnbcQuote(
    val symbol: String,
    val symbolType: String? = null,
    val code: Int? = null,
    val name: String? = null,
    val shortName: String? = null,
    val onAirName: String? = null,
    val altName: String? = null,
    val last: String? = null,
    val lastTimedate: String? = null,
    val lastTime: String? = null,
    val changeType: String? = null,
    val type: String? = null,
    val subType: String? = null,
    val exchange: String? = null,
    val source: String? = null,
    val open: String? = null,
    val high: String? = null,
    val low: String? = null,
    val change: String? = null,
    val changePct: String? = null,
    val currencyCode: String? = null,
    val volume: String? = null,
    val volumeAlt: String? = null,
    val provider: String? = null,
    val previousDayClosing: String? = null,
    val altSymbol: String? = null,
    val realTime: String? = null,
    val currentMarketStatus: String? = null,
    val marketCapView: String? = null,
    val dividend: String? = null,
    val dividendYield: String? = null,
    val beta: String? = null,
    val tenDayAvgVolume: String? = null,
    val pctTenDayVolume: String? = null,
    val yearHighPrice: String? = null,
    val yearHighDate: String? = null,
    val yearLowPrice: String? = null,
    val yearLowDate: String? = null,
    val sharesOutstanding: String? = null,
    val enterpriseValue: String? = null,
    val streamable: String? = null,
    val issueId: String? = null,
    val issuerId: String? = null,
    val countryCode: String? = null,
    val timeZone: String? = null,
    val feedSymbol: String? = null,
    val portfolioIndicator: String? = null
)

class CnbcQuoteClient(
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build(),
    private val requestTimeout: Duration = Duration.ofSeconds(30),
    private val endpoint: URI = URI.create(
        "https://quote.cnbc.com/quote-html-webservice/restQuote/symbolType/symbol"
    )
) {
    private val mapper = ObjectMapper()

    fun fetchQuotes(symbol: String): CnbcQuote {
        require(symbol.isNotBlank() && ',' !in symbol) {
            "Exactly one nonblank symbol is required"
        }
        require(endpoint.rawQuery == null && endpoint.rawFragment == null) {
            "The quote endpoint must not contain a query or fragment"
        }
        val encodedSymbol = URLEncoder.encode(symbol.trim(), StandardCharsets.UTF_8)
        val request = HttpRequest.newBuilder()
            .uri(URI.create("$endpoint?symbols=$encodedSymbol"))
            .timeout(requestTimeout)
            .header("User-Agent", "Mozilla/5.0")
            .GET()
            .build()

        val response = try {
            httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        } catch (ex: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("CNBC quote request interrupted", ex)
        }
        if (response.statusCode() !in 200..299) {
            throw IOException("CNBC quote request failed: HTTP ${response.statusCode()}")
        }
        return parseQuotes(response.body())
    }

    fun parseQuotes(json: String): CnbcQuote {
        val root = mapper.readTree(json) ?: throw IOException("Empty CNBC quote response")
        val quotes = root.path("FormattedQuoteResult").path("FormattedQuote")
        if (!quotes.isArray) {
            throw IOException("CNBC response is missing the FormattedQuote array")
        }
        if (quotes.size() != 1) throw IOException("CNBC response must contain exactly one quote")
        return quotes[0].let { quote ->
            if (!quote.isObject) throw IOException("CNBC quote must be an object")
            val symbol = quote.text("symbol")?.takeIf { it.isNotBlank() }
                ?: throw IOException("CNBC quote is missing a symbol")
            val codeNode = quote.get("code")
            val code = if (codeNode == null || codeNode.isNull) null else {
                if (!codeNode.isIntegralNumber || !codeNode.canConvertToInt()) {
                    throw IOException("Invalid CNBC quote code for $symbol")
                }
                codeNode.intValue()
            }
            if (code != null && code != 0) throw IOException("CNBC returned code $code for $symbol")
            CnbcQuote(
                symbol = symbol,
                symbolType = quote.text("symbolType"),
                code = code,
                name = quote.text("name"),
                shortName = quote.text("shortName"),
                onAirName = quote.text("onAirName"),
                altName = quote.text("altName"),
                last = quote.text("last"),
                lastTimedate = quote.text("last_timedate"),
                lastTime = quote.text("last_time"),
                changeType = quote.text("changetype"),
                type = quote.text("type"),
                subType = quote.text("subType"),
                exchange = quote.text("exchange"),
                source = quote.text("source"),
                open = quote.text("open"),
                high = quote.text("high"),
                low = quote.text("low"),
                change = quote.text("change"),
                changePct = quote.text("change_pct"),
                currencyCode = quote.text("currencyCode"),
                volume = quote.text("volume"),
                volumeAlt = quote.text("volume_alt"),
                provider = quote.text("provider"),
                previousDayClosing = quote.text("previous_day_closing"),
                altSymbol = quote.text("altSymbol"),
                realTime = quote.text("realTime"),
                currentMarketStatus = quote.text("curmktstatus"),
                marketCapView = quote.text("mktcapView"),
                dividend = quote.text("dividend"),
                dividendYield = quote.text("dividendyield"),
                beta = quote.text("beta"),
                tenDayAvgVolume = quote.text("tendayavgvol"),
                pctTenDayVolume = quote.text("pcttendayvol"),
                yearHighPrice = quote.text("yrhiprice"),
                yearHighDate = quote.text("yrhidate"),
                yearLowPrice = quote.text("yrloprice"),
                yearLowDate = quote.text("yrlodate"),
                sharesOutstanding = quote.text("sharesout"),
                enterpriseValue = quote.text("enterpriseValue"),
                streamable = quote.text("streamable"),
                issueId = quote.text("issue_id"),
                issuerId = quote.text("issuer_id"),
                countryCode = quote.text("countryCode"),
                timeZone = quote.text("timeZone"),
                feedSymbol = quote.text("feedSymbol"),
                portfolioIndicator = quote.text("portfolioindicator")
            )
        }
    }



    private fun JsonNode.text(field: String): String? {
        val value = get(field) ?: return null
        if (value.isNull) return null
        if (!value.isTextual) throw IOException("Invalid CNBC quote field '$field': expected a string")
        return value.textValue()
    }
}
    fun main(args: Array<String>) {
        val symbols = args.toList().ifEmpty { SpdrSectorHoldingsDownloader.SPDR_SECTORS }
        val client = CnbcQuoteClient()
        symbols.forEach { symbol -> println(client.fetchQuotes(symbol)) }
    }