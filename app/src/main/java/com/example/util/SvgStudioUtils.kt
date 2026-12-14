package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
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
import org.w3c.dom.Element
import org.xml.sax.InputSource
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

    fun defaultTemplateSvg(
        title: String,
        subtitle: String,
        priceLabel: String,
        locationLabel: String
    ): String {
        val safeTitle = escapeXml(title.ifBlank { "LocalTrust Listing" }.take(38))
        val safeSub = escapeXml(subtitle.ifBlank { "Verified Safe Meetup · Buyer Protection" }.take(54))
        val safePrice = escapeXml(priceLabel.ifBlank { "€180" }.take(18))
        val safeLoc = escapeXml(locationLabel.ifBlank { "Mitte, Berlin" }.take(34))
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
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(svgText)))
            val root = doc.documentElement
            val viewBoxParts = root.getAttribute("viewBox")
                .trim()
                .split(Regex("\\s+"))
                .mapNotNull { it.toFloatOrNull() }
            val vbWidth = viewBoxParts.getOrNull(2)?.takeIf { it > 10f } ?: 800f
            val vbHeight = viewBoxParts.getOrNull(3)?.takeIf { it > 10f } ?: 450f

            val layers = mutableListOf<EditableSvgLayer>()
            var autoIdx = 1

            fun walk(el: Element, currentGroup: String) {
                val tag = el.tagName.lowercase()
                val group = if (tag == "g") el.getAttribute("id").ifBlank { currentGroup } else currentGroup
                if (tag in listOf("rect", "circle", "text")) {
                    val id = el.getAttribute("id").ifBlank { "${tag}_${autoIdx++}" }
                    val fill = el.getAttribute("fill").ifBlank {
                        if (tag == "text") "#FFFFFF" else "#0F766E"
                    }
                    val x = (el.getAttribute("x").toFloatOrNull()
                        ?: el.getAttribute("cx").toFloatOrNull() ?: 40f)
                    val y = (el.getAttribute("y").toFloatOrNull()
                        ?: el.getAttribute("cy").toFloatOrNull() ?: 40f)
                    val w = el.getAttribute("width").toFloatOrNull() ?: 200f
                    val h = el.getAttribute("height").toFloatOrNull() ?: 80f
                    val r = el.getAttribute("r").toFloatOrNull()
                        ?: el.getAttribute("rx").toFloatOrNull() ?: 16f
                    val fs = el.getAttribute("font-size").toFloatOrNull() ?: 28f
                    val txt = if (tag == "text") el.textContent.trim() else ""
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
                    val node = children.item(i)
                    if (node is Element) walk(node, group)
                }
            }

            walk(root, "root")
            if (layers.isEmpty()) {
                parseSvg(defaultTemplateSvg("LocalTrust", "Local Deals", "€99", "Berlin"))
            } else {
                ParsedSvgDocument(vbWidth, vbHeight, layers)
            }
        }.getOrElse {
            ParsedSvgDocument(800f, 450f, emptyList())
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

    private fun normalizeHex(raw: String): String {
        val cleaned = raw.trim()
        return if (Regex("^#[0-9a-fA-F]{6}$").matches(cleaned)) cleaned else "#0F766E"
    }

    private fun escapeXml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}

private fun parseColorSafe(hex: String, fallback: Color = Color(0xFF0F766E)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun SvgPreviewCanvas(
    parsedSvg: ParsedSvgDocument,
    modifier: Modifier = Modifier
) {
    val layers = remember(parsedSvg) { parsedSvg.layers }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E293B))
    ) {
        val scaleX = size.width / parsedSvg.viewBoxWidth.coerceAtLeast(1f)
        val scaleY = size.height / parsedSvg.viewBoxHeight.coerceAtLeast(1f)
        val scale = minOf(scaleX, scaleY)
        val dx = (size.width - parsedSvg.viewBoxWidth * scale) / 2f
        val dy = (size.height - parsedSvg.viewBoxHeight * scale) / 2f

        for (layer in layers) {
            val fill = parseColorSafe(layer.fillHex)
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
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor(
                            runCatching {
                                android.graphics.Color.parseColor(layer.fillHex)
                                layer.fillHex
                            }.getOrDefault("#FFFFFF")
                        )
                        textSize = (layer.fontSize * scale).coerceAtLeast(11f)
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        layer.textContent,
                        dx + layer.x * scale,
                        dy + layer.y * scale,
                        paint
                    )
                }
            }
        }
    }
}
