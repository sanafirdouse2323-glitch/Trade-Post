package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.theme.SvgCanvasSlate
import com.example.ui.theme.SvgFallbackTeal
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

data class EditableSvgLayer(
    val id: String,
    val tag: String,
    val groupName: String,
    val textContent: String,
    val fillHex: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
    val fontSize: Float
)

data class ParsedSvgDocument(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val layers: List<EditableSvgLayer>
)

object SvgStudioUtils {
    private const val MAX_SVG_DEPTH = 16
    private const val MAX_SVG_LAYERS = 64
    private val SUPPORTED_TAGS = setOf("rect", "circle", "text")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}$")

    private fun finiteOr(value: Float?, fallback: Float): Float =
        if (value != null && value.isFinite()) value else fallback

    private fun defaultParsedSvg(): ParsedSvgDocument = ParsedSvgDocument(
        viewBoxWidth = 800f,
        viewBoxHeight = 450f,
        layers = listOf(
            EditableSvgLayer("bg_canvas", "rect", "background", "", "#1E293B", 0f, 0f, 800f, 450f, 28f, 28f),
            EditableSvgLayer("headline_text", "text", "typography", "LocalTrust", "#FAF7F2", 52f, 170f, 200f, 80f, 16f, 48f)
        )
    )

    fun defaultTemplateSvg(
        title: String,
        subtitle: String,
        priceLabel: String,
        locationLabel: String
    ): String {
        val safeTitle = escapeXml(title.ifBlank { "LocalTrust Listing" }.take(38))
        val safeSub = escapeXml(subtitle.ifBlank { "Verified Safe Meetup · Buyer Protection" }.take(54))
        val safePrice = escapeXml(priceLabel.ifBlank { "$120" }.take(18))
        val safeLoc = escapeXml(locationLabel.ifBlank { "Local Area" }.take(34))
        return """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 450">
              <g id="background">
                <rect id="bg_canvas" x="0" y="0" width="800" height="450" rx="28" fill="#1E293B" />
                <circle id="accent_orb" cx="690" cy="80" r="140" fill="#B45309" />
                <rect id="accent_strip" x="48" y="340" width="704" height="68" rx="18" fill="#0F766E" />
              </g>
              <g id="typography">
                <text id="brand_badge" x="52" y="76" font-size="24" fill="#FDE68A">LOCALTRUST MARKETPLACE</text>
                <text id="headline_text" x="52" y="170" font-size="48" fill="#FAF7F2">$safeTitle</text>
                <text id="subtitle_text" x="52" y="226" font-size="26" fill="#CBD5E1">$safeSub</text>
                <text id="price_pill" x="52" y="302" font-size="42" fill="#F59E0B">$safePrice</text>
                <text id="location_footer" x="76" y="384" font-size="24" fill="#FFFFFF">$safeLoc · Safe Meetup Zone</text>
              </g>
            </svg>
        """.trimIndent()
    }

    fun sanitizeSvgFragment(raw: String): String {
        val start = raw.indexOf("<svg", ignoreCase = true)
        val end = raw.lastIndexOf("</svg>", ignoreCase = true)
        return if (start >= 0 && end > start) {
            raw.substring(start, end + "</svg>".length)
        } else {
            defaultTemplateSvg("LocalTrust Flyer", "Neighborhood Marketplace", "Featured", "Local Pickup")
        }
    }

    fun parseSvg(rawSvg: String): ParsedSvgDocument {
        val svgText = sanitizeSvgFragment(rawSvg)
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isExpandEntityReferences = false
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(svgText)))
            val root = doc.documentElement
            val viewBoxParts = root.getAttribute("viewBox")
                .trim()
                .split(WHITESPACE_REGEX)
                .mapNotNull { it.toFloatOrNull() }
                .filter { it.isFinite() }
            val vbWidth = viewBoxParts.getOrNull(2)?.takeIf { it > 10f }?.coerceAtMost(4096f) ?: 800f
            val vbHeight = viewBoxParts.getOrNull(3)?.takeIf { it > 10f }?.coerceAtMost(4096f) ?: 450f

            val layers = mutableListOf<EditableSvgLayer>()
            var autoIdx = 1

            fun walk(el: Element, currentGroup: String, depth: Int) {
                if (depth > MAX_SVG_DEPTH || layers.size >= MAX_SVG_LAYERS) return
                val tag = el.tagName.lowercase()
                val group = if (tag == "g") el.getAttribute("id").ifBlank { currentGroup } else currentGroup
                if (tag in SUPPORTED_TAGS) {
                    val id = el.getAttribute("id").ifBlank { "${tag}_${autoIdx++}" }
                    val fill = el.getAttribute("fill").ifBlank {
                        if (tag == "text") "#FFFFFF" else "#0F766E"
                    }
                    val x = finiteOr(
                        el.getAttribute("x").toFloatOrNull() ?: el.getAttribute("cx").toFloatOrNull(),
                        40f
                    ).coerceIn(-10_000f, 10_000f)
                    val y = finiteOr(
                        el.getAttribute("y").toFloatOrNull() ?: el.getAttribute("cy").toFloatOrNull(),
                        40f
                    ).coerceIn(-10_000f, 10_000f)
                    val w = finiteOr(el.getAttribute("width").toFloatOrNull(), 200f).coerceIn(0f, 10_000f)
                    val h = finiteOr(el.getAttribute("height").toFloatOrNull(), 80f).coerceIn(0f, 10_000f)
                    val r = finiteOr(
                        el.getAttribute("r").toFloatOrNull() ?: el.getAttribute("rx").toFloatOrNull(),
                        16f
                    ).coerceIn(0f, 5_000f)
                    val fs = finiteOr(el.getAttribute("font-size").toFloatOrNull(), 28f).coerceIn(1f, 240f)
                    val txt = if (tag == "text") el.textContent.orEmpty().trim().take(240) else ""
                    layers += EditableSvgLayer(
                        id = id,
                        tag = tag,
                        groupName = group,
                        textContent = txt,
                        fillHex = normalizeHex(fill),
                        x = x,
                        y = y,
                        width = w,
                        height = h,
                        radius = r,
                        fontSize = fs
                    )
                }
                val children = el.childNodes
                for (i in 0 until children.length) {
                    if (layers.size >= MAX_SVG_LAYERS) break
                    val node = children.item(i)
                    if (node is Element) walk(node, group, depth + 1)
                }
            }

            walk(root, "root", 0)
            if (layers.isEmpty()) {
                defaultParsedSvg()
            } else {
                ParsedSvgDocument(vbWidth, vbHeight, layers)
            }
        }.getOrElse {
            defaultParsedSvg()
        }
    }

    fun buildSvgFromLayers(doc: ParsedSvgDocument): String {
        val grouped = doc.layers.groupBy { it.groupName.ifBlank { "layer_group" } }
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ${doc.viewBoxWidth.toInt()} ${doc.viewBoxHeight.toInt()}\">\n")
        for ((groupId, items) in grouped) {
            sb.append("  <g id=\"${escapeXml(groupId)}\">\n")
            for (layer in items) {
                when (layer.tag) {
                    "rect" -> sb.append(
                        "    <rect id=\"${escapeXml(layer.id)}\" x=\"${layer.x.toInt()}\" y=\"${layer.y.toInt()}\" width=\"${layer.width.toInt()}\" height=\"${layer.height.toInt()}\" rx=\"${layer.radius.toInt()}\" fill=\"${escapeXml(layer.fillHex)}\" />\n"
                    )
                    "circle" -> sb.append(
                        "    <circle id=\"${escapeXml(layer.id)}\" cx=\"${layer.x.toInt()}\" cy=\"${layer.y.toInt()}\" r=\"${layer.radius.toInt()}\" fill=\"${escapeXml(layer.fillHex)}\" />\n"
                    )
                    "text" -> sb.append(
                        "    <text id=\"${escapeXml(layer.id)}\" x=\"${layer.x.toInt()}\" y=\"${layer.y.toInt()}\" font-size=\"${layer.fontSize.toInt()}\" fill=\"${escapeXml(layer.fillHex)}\">${escapeXml(layer.textContent)}</text>\n"
                    )
                }
            }
            sb.append("  </g>\n")
        }
        sb.append("</svg>")
        return sb.toString()
    }

    fun shareSvgSource(context: Context, svgXml: String, title: String, onError: (String) -> Unit = {}) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "LocalTrust Editable SVG: $title")
                putExtra(Intent.EXTRA_TEXT, svgXml)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Export Layered SVG").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            onError(it.localizedMessage ?: "No share target available for SVG export.")
        }
    }

    fun renderFlyerWithQrToPngUri(
        context: Context,
        parsedSvg: ParsedSvgDocument,
        qrUrl: String,
        fileNamePrefix: String = "localtrust_flyer"
    ): Result<Uri> = runCatching {
        val outWidth = 800
        val outHeight = 450
        val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val outFile = try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.parseColor("#1E293B"))

            val scaleX = outWidth / parsedSvg.viewBoxWidth.coerceAtLeast(1f)
            val scaleY = outHeight / parsedSvg.viewBoxHeight.coerceAtLeast(1f)
            val scale = minOf(scaleX, scaleY)
            val dx = (outWidth - parsedSvg.viewBoxWidth * scale) / 2f
            val dy = (outHeight - parsedSvg.viewBoxHeight * scale) / 2f

            val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            for (layer in parsedSvg.layers) {
                val colorInt = runCatching { android.graphics.Color.parseColor(layer.fillHex) }
                    .getOrDefault(android.graphics.Color.parseColor("#0F766E"))
                when (layer.tag) {
                    "rect" -> {
                        shapePaint.color = colorInt
                        val safeW = finiteOr(layer.width, 0f).coerceAtLeast(0f)
                        val safeH = finiteOr(layer.height, 0f).coerceAtLeast(0f)
                        val rect = RectF(
                            dx + finiteOr(layer.x, 0f) * scale,
                            dy + finiteOr(layer.y, 0f) * scale,
                            dx + (finiteOr(layer.x, 0f) + safeW) * scale,
                            dy + (finiteOr(layer.y, 0f) + safeH) * scale
                        )
                        val radius = finiteOr(layer.radius, 0f).coerceAtLeast(0f) * scale
                        canvas.drawRoundRect(rect, radius, radius, shapePaint)
                    }
                    "circle" -> {
                        shapePaint.color = colorInt
                        val radius = finiteOr(layer.radius, 0f).coerceAtLeast(0f) * scale
                        if (radius > 0f) {
                            canvas.drawCircle(
                                dx + finiteOr(layer.x, 0f) * scale,
                                dy + finiteOr(layer.y, 0f) * scale,
                                radius,
                                shapePaint
                            )
                        }
                    }
                    "text" -> {
                        textPaint.color = colorInt
                        textPaint.textSize = (finiteOr(layer.fontSize, 24f) * scale).coerceIn(14f, 180f)
                        canvas.drawText(
                            layer.textContent,
                            dx + finiteOr(layer.x, 0f) * scale,
                            dy + finiteOr(layer.y, 0f) * scale,
                            textPaint
                        )
                    }
                }
            }

            val matrix = QrCodeEncoder.encode(qrUrl)
            val qrBoxSize = 112f
            val qrLeft = outWidth - qrBoxSize - 24f
            val qrTop = outHeight - qrBoxSize - 24f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            canvas.drawRoundRect(
                RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrBoxSize + 8f, qrTop + qrBoxSize + 8f),
                12f,
                12f,
                bgPaint
            )
            val modules = matrix.size.coerceAtLeast(1)
            val moduleSize = qrBoxSize / modules.toFloat()
            val modulePaint = Paint().apply { color = android.graphics.Color.parseColor("#111827") }
            for (r in 0 until modules) {
                for (c in 0 until modules) {
                    if (matrix[r][c]) {
                        val left = qrLeft + c * moduleSize
                        val top = qrTop + r * moduleSize
                        canvas.drawRect(left, top, left + moduleSize + 0.3f, top + moduleSize + 0.3f, modulePaint)
                    }
                }
            }

            val dir = File(context.cacheDir, "shared_flyers").apply { mkdirs() }
            pruneStaleFlyers(dir)
            val safeName = fileNamePrefix.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "flyer" }
            val target = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(target).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            target
        } finally {
            bitmap.recycle()
        }

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    private fun pruneStaleFlyers(dir: File, maxAgeMs: Long = 24L * 60L * 60L * 1000L, maxFiles: Int = 12) {
        val now = System.currentTimeMillis()
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.forEachIndexed { index, file ->
            if (index >= maxFiles || (now - file.lastModified()) > maxAgeMs) {
                runCatching { file.delete() }
            }
        }
    }

    fun shareFlyerPng(context: Context, uri: Uri, title: String, onError: (String) -> Unit = {}) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_SUBJECT, "LocalTrust Flyer: $title")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share Flyer + QR PNG").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            onError(it.localizedMessage ?: "No share target available for PNG flyer.")
        }
    }

    private fun normalizeHex(raw: String): String {
        val cleaned = raw.trim()
        return if (HEX_COLOR_REGEX.matches(cleaned)) cleaned else "#0F766E"
    }

    private fun escapeXml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}

private fun parseColorSafe(hex: String, fallback: Color = SvgFallbackTeal): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun SvgPreviewCanvas(
    parsedSvg: ParsedSvgDocument,
    modifier: Modifier = Modifier
) {
    val preparedLayers = remember(parsedSvg) {
        parsedSvg.layers.map { layer ->
            val composeColor = parseColorSafe(layer.fillHex)
            val androidColor = runCatching {
                android.graphics.Color.parseColor(layer.fillHex)
            }.getOrDefault(android.graphics.Color.WHITE)
            Triple(layer, composeColor, androidColor)
        }
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SvgCanvasSlate)
    ) {
        val scaleX = size.width / parsedSvg.viewBoxWidth.coerceAtLeast(1f)
        val scaleY = size.height / parsedSvg.viewBoxHeight.coerceAtLeast(1f)
        val scale = minOf(scaleX, scaleY)
        val dx = (size.width - parsedSvg.viewBoxWidth * scale) / 2f
        val dy = (size.height - parsedSvg.viewBoxHeight * scale) / 2f

        for ((layer, fill, androidColor) in preparedLayers) {
            when (layer.tag) {
                "rect" -> {
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(dx + layer.x * scale, dy + layer.y * scale),
                        size = Size(layer.width * scale, layer.height * scale),
                        cornerRadius = CornerRadius(layer.radius * scale, layer.radius * scale)
                    )
                }
                "circle" -> {
                    drawCircle(
                        color = fill,
                        radius = layer.radius * scale,
                        center = Offset(dx + layer.x * scale, dy + layer.y * scale)
                    )
                }
                "text" -> {
                    textPaint.color = androidColor
                    textPaint.textSize = (layer.fontSize * scale).coerceAtLeast(11f)
                    drawContext.canvas.nativeCanvas.drawText(
                        layer.textContent,
                        dx + layer.x * scale,
                        dy + layer.y * scale,
                        textPaint
                    )
                }
            }
        }
    }
}
