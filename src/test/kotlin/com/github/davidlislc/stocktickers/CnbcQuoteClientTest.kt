package com.github.davidlislc.stocktickers

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.URI

class CnbcQuoteClientTest {
    private val client = CnbcQuoteClient()

    @Test
    fun `parses the complete formatted quote without losing formatting`() {
        val json = """
            {"FormattedQuoteResult":{"FormattedQuote":[{
              "symbol":"XLK","symbolType":"symbol","code":0,"name":"Technology",
              "shortName":"XLK","onAirName":"Tech","altName":"Technology Fund",
              "last":"167.09","last_timedate":"4:10 PM EST","last_time":"2026-12-03T16:10:00.000-0500",
              "changetype":"UP","type":"STOCK","subType":"ETF","exchange":"NYSE Arca","source":"CTA",
              "open":"164.22","high":"168.36","low":"163.75","change":"+3.02","change_pct":"+1.84%",
              "currencyCode":"USD","volume":"12,505,266","volume_alt":"12.5M","provider":"CNBC",
              "previous_day_closing":"164.07","altSymbol":"XLK","realTime":"true","curmktstatus":"POST_MKT",
              "mktcapView":"50.629B","dividend":"0.83","dividendyield":"0.50%","beta":"1.06",
              "tendayavgvol":"17.90M","pcttendayvol":"0.7177","yrhiprice":"203.25","yrhidate":"10/06/26",
              "yrloprice":"126.68","yrlodate":"03/30/26","sharesout":"303.01M","enterpriseValue":"37,318.21",
              "streamable":"1","issue_id":"289783","issuer_id":"37114","countryCode":"US","timeZone":"EST",
              "feedSymbol":"XLK","portfolioindicator":"N","futureField":"ignored"
            }]}}
        """.trimIndent()

        assertEquals(
            CnbcQuote(
                symbol = "XLK", symbolType = "symbol", code = 0, name = "Technology",
                shortName = "XLK", onAirName = "Tech", altName = "Technology Fund",
                last = "167.09", lastTimedate = "4:10 PM EST", lastTime = "2026-12-03T16:10:00.000-0500",
                changeType = "UP", type = "STOCK", subType = "ETF", exchange = "NYSE Arca", source = "CTA",
                open = "164.22", high = "168.36", low = "163.75", change = "+3.02", changePct = "+1.84%",
                currencyCode = "USD", volume = "12,505,266", volumeAlt = "12.5M", provider = "CNBC",
                previousDayClosing = "164.07", altSymbol = "XLK", realTime = "true",
                currentMarketStatus = "POST_MKT", marketCapView = "50.629B", dividend = "0.83",
                dividendYield = "0.50%", beta = "1.06", tenDayAvgVolume = "17.90M", pctTenDayVolume = "0.7177",
                yearHighPrice = "203.25", yearHighDate = "10/06/26", yearLowPrice = "126.68",
                yearLowDate = "03/30/26", sharesOutstanding = "303.01M", enterpriseValue = "37,318.21",
                streamable = "1", issueId = "289783", issuerId = "37114", countryCode = "US",
                timeZone = "EST", feedSymbol = "XLK", portfolioIndicator = "N"
            ),
            client.parseQuotes(json)
        )
    }

    @Test
    fun `parses a quote with missing optional fields`() {
        val json = """{"FormattedQuoteResult":{"FormattedQuote":[{"symbol":"A","name":null}]}}"""
        assertEquals(CnbcQuote("A"), client.parseQuotes(json))
    }

    @Test
    fun `rejects invalid responses and per-symbol errors`() {
        val invalidResponses = listOf(
            "not json",
            "{}",
            """{"FormattedQuoteResult":{"FormattedQuote":[]}}""",
            """{"FormattedQuoteResult":{"FormattedQuote":[{"symbol":"A"},{"symbol":"B"}]}}""",
            """{"FormattedQuoteResult":{"FormattedQuote":[{}]}}""",
            """{"FormattedQuoteResult":{"FormattedQuote":[{"symbol":"BAD","code":1}]}}""",
            """{"FormattedQuoteResult":{"FormattedQuote":[{"symbol":"XLK","name":42}]}}"""
        )
        invalidResponses.forEach { json ->
            assertThrows(IOException::class.java) { client.parseQuotes(json) }
        }
    }

    @Test
    fun `requests one encoded symbol and reports http failures`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var query: String? = null
        var userAgent: String? = null
        server.createContext("/quote") { exchange ->
            query = exchange.requestURI.rawQuery
            userAgent = exchange.requestHeaders.getFirst("User-Agent")
            val status = if (query == "symbols=FAIL") 503 else 200
            val body = """{"FormattedQuoteResult":{"FormattedQuote":[{"symbol":"XLK"}]}}""".toByteArray()
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val localClient = CnbcQuoteClient(endpoint = URI.create("http://127.0.0.1:${server.address.port}/quote"))
            assertEquals(CnbcQuote("XLK"), localClient.fetchQuotes(" A&B "))
            assertEquals("symbols=A%26B", query)
            assertEquals("Mozilla/5.0", userAgent)
            assertThrows(IOException::class.java) { localClient.fetchQuotes("FAIL") }
            assertThrows(IllegalArgumentException::class.java) { localClient.fetchQuotes(" ") }
            assertThrows(IllegalArgumentException::class.java) { localClient.fetchQuotes("XLK,XLF") }
        } finally {
            server.stop(0)
        }
    }
}
