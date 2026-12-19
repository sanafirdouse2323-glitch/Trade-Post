package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ListingEntity
import com.example.data.local.TradePostDatabase
import com.example.location.MapsLauncher
import com.example.util.SvgStudioUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StressHardeningRobolectricTest {

    @Test
    fun svgParser_boundsDepthLayersAndSanitizesMalformedGeometry() {
        // 1. Deeply nested groups (100 levels) must not stack-overflow
        val nestedOpen = "<g>".repeat(100)
        val nestedClose = "</g>".repeat(100)
        val deepSvg = """<svg viewBox="0 0 800 450">$nestedOpen<rect id="deep" x="0" y="0" width="10" height="10" />$nestedClose</svg>"""
        val deepDoc = SvgStudioUtils.parseSvg(deepSvg)
        assertTrue("Expected fallback layers when nested beyond depth limit", deepDoc.layers.isNotEmpty())

        // 2. Massive layer count (500 rects) must be capped at 64
        val rects = (0 until 500).joinToString("") { """<rect id="r$it" x="1" y="1" width="10" height="10" />""" }
        val manyDoc = SvgStudioUtils.parseSvg("""<svg viewBox="0 0 800 450">$rects</svg>""")
        assertTrue("Layer count should be capped <= 64, was ${manyDoc.layers.size}", manyDoc.layers.size <= 64)

        // 3. NaN / Infinity / negative sizes / invalid colors must sanitize cleanly
        val badSvg = """<svg viewBox="0 0 NaN -50"><circle cx="NaN" cy="Infinity" r="-20" fill="notacolor" /><text x="10" y="10" font-size="9999">Bob's &lt;Bike&gt;</text></svg>"""
        val cleanDoc = SvgStudioUtils.parseSvg(badSvg)
        assertEquals(800f, cleanDoc.viewBoxWidth, 0.01f)
        assertEquals(450f, cleanDoc.viewBoxHeight, 0.01f)
        val circle = cleanDoc.layers.first { it.tag == "circle" }
        assertTrue(circle.x.isFinite() && circle.y.isFinite() && circle.radius >= 0f)
        assertEquals("#0F766E", circle.fillHex)
        val text = cleanDoc.layers.first { it.tag == "text" }
        assertTrue(text.fontSize <= 240f)
        val rebuilt = SvgStudioUtils.buildSvgFromLayers(cleanDoc)
        assertTrue("Single quote must be XML-escaped", rebuilt.contains("&apos;"))

        // 4. DOCTYPE / XXE payload must fail safely to default doc
        val xxe = """<!DOCTYPE svg [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><svg viewBox="0 0 800 450"><text>&xxe;</text></svg>"""
        val xxeDoc = SvgStudioUtils.parseSvg(xxe)
        assertTrue(xxeDoc.layers.isNotEmpty())
        assertTrue(xxeDoc.layers.none { it.textContent.contains("root:") })
    }

    @Test
    fun mapsLauncher_rejectsNonHttpSchemesAndSurvivesInvalidCoords() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val errors = mutableListOf<String>()
        MapsLauncher.openUrl(context, "javascript:alert(1)") { errors += it }
        MapsLauncher.openUrl(context, "file:///etc/passwd") { errors += it }
        MapsLauncher.openUrl(context, "intent://scan/#Intent;end") { errors += it }
        assertEquals(3, errors.size)

        // Should never throw even with NaN/Infinity/out-of-range coordinates
        MapsLauncher.openLocationInGoogleMaps(context, Double.NaN, Double.POSITIVE_INFINITY, "Central Plaza")
        MapsLauncher.openDirectionsInGoogleMaps(context, 999.0, -999.0, "Station Lobby")
    }

    @Test
    fun roomTimestampConversion_handlesPre1970AndExtremeEpochMillis() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val edgeTimestamps = listOf(-1L, -1_500L, Long.MIN_VALUE, Long.MAX_VALUE)
            edgeTimestamps.forEachIndexed { idx, millis ->
                dao.upsertListing(
                    ListingEntity(
                        id = "ts_edge_$idx",
                        sellerId = "seller_1",
                        sellerName = "Tester",
                        sellerAccountType = "PERSONAL",
                        businessId = null,
                        title = "Edge Timestamp $idx",
                        description = "Test",
                        category = "PRODUCTS",
                        price = 10.0,
                        priceType = "FIXED",
                        locationName = "Local",
                        attributes = emptyMap(),
                        tags = emptyList(),
                        seoSlug = "edge-timestamp-$idx",
                        promotionTier = "NONE",
                        promoted = false,
                        status = "ACTIVE",
                        inquiriesCount = 0L,
                        createdAtMillis = millis,
                        updatedAtMillis = millis
                    )
                )
            }
            edgeTimestamps.indices.forEach { idx ->
                val ts = dao.getListingById("ts_edge_$idx")?.toModel()?.createdAt
                assertTrue("Expected valid non-null Timestamp for edge index $idx", ts != null)
                assertTrue(ts!!.nanoseconds in 0..999_999_999)
            }
        } finally {
            db.close()
        }
    }
}
