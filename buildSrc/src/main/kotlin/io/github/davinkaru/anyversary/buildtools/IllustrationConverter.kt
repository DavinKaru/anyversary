/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.build

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Turns the SVGs in `art/motifs` and `art/motifs.json` into:
 *
 * - **the drawing data** (`illustrations.txt`): one compact text file the app's renderer reads.
 *   Every shape becomes absolute path data (moves, lines, cubics); colours become palette slots or
 *   fixed hex; moving parts carry their primitive, phase delay, duration override, direction and
 *   pivot (resolved from `transform-origin` on the element's own bounding box, as CSS does with
 *   `transform-box: fill-box`).
 * - **the catalogue** (Kotlin source for `core`): names, categories, use, tags, phrases,
 *   exclusions and leanings, for the matcher.
 *
 * It refuses anything it can't carry over faithfully, so the renderer never has to guess: unknown
 * colours (`#fff`/`#000` only inside `<mask>`/`<clipPath>`), unknown elements, attributes or motion,
 * missing or duplicate ids, metadata that disagrees with the drawings, and motion on a quiet
 * illustration. Problems are collected and reported together.
 *
 * Format of `illustrations.txt` (whitespace-separated, one record per line):
 * ```
 * b <width> <height> <corner>                  the moment card's art box, in dp (once, first)
 * i <id> <width> <height>                       an illustration starts
 * q <keep> <matrix>                             its placement on the card: the must-show area
 *                                               (left,top,right,bottom in drawing units) and the
 *                                               matrix from drawing units to art-box dp
 * k <clip> <i|x> <path>                         a clip region: include or exclude this outline
 * g <matrix> <motion> <clip>                    a group starts …
 * e                                             … and ends
 * p <fill> <fillAlpha> <stroke> <strokeAlpha> <strokeWidth> <cap> <join> <dash> <matrix> <motion> <clip> <path>
 * ```
 * `-` means none. Paint: a slot letter (C key, S deeper, L lighter, K cream, D dark) or `RRGGBB`.
 * Matrix: `a,b,c,d,e,f`. Motion: `primitive,delay,duration,reverse,pivotX,pivotY` (duration 0 means
 * the primitive's own). Cap: b/r/s. Join: m/r/b. Path: `M`, `L`, `C` and `Z` in absolute numbers.
 */
class IllustrationConverter(private val metadataFile: File, private val svgDir: File) {

    class Output(val data: String, val catalogSource: String)

    private val problems = mutableListOf<String>()

    fun convert(): Output {
        val metadata = readMetadata()
        cardBox = metadata.cardBox
        val data = StringBuilder()
        data.append("# Anyversary illustrations, generated from art/motifs by the convertIllustrations task. Do not edit.\n")
        data.append("v 2\n")
        metadata.cardBox?.let { data.append("b ${n(it.width)} ${n(it.height)} ${n(it.corner)}\n") }
        for (motif in metadata.motifs) {
            val file = File(svgDir, "${motif.id}.svg")
            if (!file.exists()) {
                problems += "${motif.id}: art/motifs/${motif.id}.svg is missing"
                continue
            }
            if (motif.file != "art/motifs/${motif.id}.svg") problems += "${motif.id}: \"file\" should be art/motifs/${motif.id}.svg, was ${motif.file}"
            data.append(convertSvg(motif, file))
        }
        val known = metadata.motifs.map { it.id }.toSet()
        svgDir.listFiles { f -> f.extension == "svg" }.orEmpty().map { it.nameWithoutExtension }.sorted().forEach { id ->
            if (id !in known) problems += "art/motifs/$id.svg has no entry in art/motifs.json"
        }
        if (problems.isNotEmpty()) {
            throw IllegalStateException("The illustrations can't be converted:\n" + problems.joinToString("\n") { "  - $it" })
        }
        return Output(data.toString(), catalogSource(metadata))
    }

    // ---- Metadata --------------------------------------------------------------------------

    private class Motif(
        val id: String, val name: String, val category: String, val use: String, val animated: Boolean,
        val tags: List<String>, val phrases: List<String>, val exclusions: List<String>, val leans: List<String>, val file: String,
        val card: CardPlacement?,
    )

    private class Category(val id: String, val name: String, val description: String, val order: Int)

    private class Metadata(val motifs: List<Motif>, val categories: List<Category>, val kindDefaults: Map<String, String>, val cardBox: CardBox?)

    @Suppress("UNCHECKED_CAST")
    private fun readMetadata(): Metadata {
        val root = MiniJson.parse(metadataFile.readText()) as Map<String, Any?>
        val categories = (root["categories"] as List<Map<String, Any?>>).map {
            Category(it["id"] as String, it["name"] as String, it["description"] as String, (it["order"] as Double).toInt())
        }
        val categoryIds = categories.map { it.id }
        categoryIds.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach { problems += "Category \"$it\" is listed twice" }
        val motifs = (root["motifs"] as List<Map<String, Any?>>).mapIndexed { index, m ->
            fun strings(key: String) = (m[key] as? List<*>)?.map { it as String } ?: emptyList<String>().also { problems += "Motif #$index has no \"$key\" list" }
            val id = m["id"] as? String
            if (id.isNullOrBlank()) problems += "Motif #$index has no id"
            Motif(
                id = id.orEmpty(), name = m["name"] as? String ?: "", category = m["category"] as? String ?: "",
                use = m["use"] as? String ?: "", animated = m["animated"] as? Boolean ?: false,
                tags = strings("tags"), phrases = strings("phrases"), exclusions = strings("exclusions"),
                leans = strings("leans"), file = m["file"] as? String ?: "",
                card = cardPlacement(id.orEmpty(), m["card"]),
            )
        }
        motifs.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys.forEach { problems += "Illustration id \"$it\" is used twice in art/motifs.json" }
        for (m in motifs) {
            if (!ID.matches(m.id)) problems += "\"${m.id}\": ids are lower-case letters and digits only"
            if (m.name.isBlank()) problems += "${m.id}: no name"
            if (m.category !in categoryIds) problems += "${m.id}: unknown category \"${m.category}\""
            if (m.use !in USES) problems += "${m.id}: unknown use \"${m.use}\" (expected one of $USES)"
            m.leans.filter { it !in KINDS }.forEach { problems += "${m.id}: unknown kind \"$it\" in leans (expected one of $KINDS)" }
            if (m.use == "quiet" && m.animated) problems += "${m.id}: quiet illustrations never move, but \"animated\" is true"
        }
        val kindDefaults = (root["kindDefaults"] as Map<String, Any?>).mapValues { it.value as String }
        KINDS.filter { it !in kindDefaults }.forEach { problems += "kindDefaults has no illustration for \"$it\"" }
        kindDefaults.forEach { (kind, id) ->
            if (kind !in KINDS) problems += "kindDefaults: unknown kind \"$kind\""
            val motif = motifs.firstOrNull { it.id == id }
            if (motif == null) problems += "kindDefaults: \"$kind\" names \"$id\", which doesn't exist"
            if (kind == "remembrance" && motif != null && motif.use != "quiet") problems += "kindDefaults: remembrance must default to a quiet illustration, not \"$id\""
        }
        return Metadata(motifs, categories, kindDefaults, cardBox(root["cardArt"]))
    }

    /** `cardArt`: the moment card's art box, `{"width", "height", "corner"}` in dp. */
    @Suppress("UNCHECKED_CAST")
    private fun cardBox(value: Any?): CardBox? {
        val box = value as? Map<String, Any?>
        val width = box?.get("width") as? Double
        val height = box?.get("height") as? Double
        val corner = box?.get("corner") as? Double
        if (width == null || height == null || corner == null || width <= 0 || height <= 0 || corner < 0) {
            problems += "art/motifs.json needs \"cardArt\": {\"width\", \"height\", \"corner\"} in dp, each a number above 0, for the moment card's art box"
            return null
        }
        return CardBox(width, height, corner)
    }

    /**
     * A motif's `card` placement: `{"keep": [left, top, right, bottom], "size", "x", "y", "rotate",
     * "mirror"}` (see [CardPlacement]). Every illustration needs one.
     */
    @Suppress("UNCHECKED_CAST")
    private fun cardPlacement(id: String, value: Any?): CardPlacement? {
        val card = value as? Map<String, Any?>
        if (card == null) {
            problems += "$id: no \"card\" placement for the moment card (keep, size, x, y, rotate, mirror)"
            return null
        }
        val keep = (card["keep"] as? List<*>)?.map { it as? Double }
        val size = card["size"] as? Double
        val x = card["x"] as? Double
        val y = card["y"] as? Double
        val rotate = card["rotate"] as? Double
        val mirror = card["mirror"] as? Boolean
        val unknown = card.keys - setOf("keep", "size", "x", "y", "rotate", "mirror", "note")
        if (unknown.isNotEmpty()) problems += "$id: unknown fields in \"card\": $unknown"
        if (keep == null || keep.size != 4 || keep.any { it == null } || size == null || x == null || y == null || rotate == null || mirror == null) {
            problems += "$id: \"card\" needs keep [left, top, right, bottom], size, x, y and rotate as numbers, and mirror as true or false"
            return null
        }
        return CardPlacement(Box(keep[0]!!, keep[1]!!, keep[2]!!, keep[3]!!), size, x, y, rotate, mirror)
    }

    // ---- Drawings --------------------------------------------------------------------------

    /** Clip regions of the current drawing: id → (index, include/exclude outlines). */
    private class Clip(val index: Int, val parts: List<Pair<Boolean, List<Segment>>>)

    private lateinit var where: String
    private var clips = mapOf<String, Clip>()
    private var hasMotion = false

    /** Points on every outline of the current drawing, through all its motion, for the card check. */
    private val drawn = ArrayList<DrawnPoint>()

    private fun convertSvg(motif: Motif, file: File): String {
        where = "${motif.id}.svg"
        hasMotion = false
        drawn.clear()
        val root = parseXml(file) ?: return ""
        if (root.localName != "svg") problems += "$where: the root element must be <svg>"
        checkAttributes(root, setOf("viewBox", "data-motif", "data-use"))
        if (root.getAttribute("data-motif") != motif.id) problems += "$where: data-motif is \"${root.getAttribute("data-motif")}\", expected \"${motif.id}\""
        if (root.getAttribute("data-use") != motif.use) problems += "$where: data-use is \"${root.getAttribute("data-use")}\", but art/motifs.json says \"${motif.use}\""
        val viewBox = numbers(root.getAttribute("viewBox"))
        if (viewBox.size != 4 || viewBox[0] != 0.0 || viewBox[1] != 0.0) problems += "$where: viewBox must be \"0 0 <width> <height>\""
        val width = viewBox.getOrElse(2) { 160.0 }
        val height = viewBox.getOrElse(3) { 160.0 }

        // Definitions first, so references resolve.
        clips = elements(root).filter { it.localName == "defs" }.flatMap { defs ->
            checkAttributes(defs, emptySet())
            elements(defs)
        }.mapIndexedNotNull { index, def -> readClip(def, index) }.toMap()

        val body = StringBuilder()
        clips.values.sortedBy { it.index }.forEach { clip ->
            clip.parts.forEach { (include, outline) -> body.append("k ${clip.index} ${if (include) "i" else "x"} ${outline.toPathData()}\n") }
        }
        val start = Frames(listOf(Affine.IDENTITY), listOf(Affine.IDENTITY), moving = false)
        elements(root).filter { it.localName != "defs" }.forEach { body.append(node(it, quiet = motif.use == "quiet", start)) }

        if (motif.use == "quiet" && hasMotion) problems += "$where: quiet illustrations never move, but this one has moving parts (class=\"mo …\")"
        if (motif.animated != hasMotion) problems += "$where: art/motifs.json says animated=${motif.animated}, but the drawing ${if (hasMotion) "has" else "has no"} moving parts"
        val placement = StringBuilder()
        val box = cardBox
        if (motif.card != null && box != null) {
            problems += CardCheck.problems(motif.id, drawn, motif.card, width, height, box)
            val k = motif.card.keep
            val m = motif.card.matrix(width, height, box)
            placement.append("q ${listOf(k.minX, k.minY, k.maxX, k.maxY).joinToString(",") { n(it) }} ${listOf(m.a, m.b, m.c, m.d, m.e, m.f).joinToString(",") { fine(it) }}\n")
        }
        return "i ${motif.id} ${n(width)} ${n(height)}\n$placement$body"
    }

    private var cardBox: CardBox? = null

    /** Four decimals: a card matrix scales drawing units up to dp, so two would shift edges visibly. */
    private fun fine(value: Double): String {
        val text = "%.4f".format(java.util.Locale.ROOT, value).trimEnd('0').trimEnd('.')
        return if (text == "-0") "0" else text
    }

    private fun readClip(def: Element, index: Int): Pair<String, Clip>? {
        val id = def.getAttribute("id")
        if (id.isBlank()) problems += "$where: <${def.localName}> needs an id"
        val parts = when (def.localName) {
            "clipPath" -> {
                checkAttributes(def, setOf("id"))
                elements(def).map { shape ->
                    checkAttributes(shape, geometryAttributes(shape) + setOf("transform", "fill"))
                    if (shape.hasAttribute("fill")) maskColour(shape.getAttribute("fill"))
                    true to geometry(shape).transformed(transformOf(shape))
                }
            }
            "mask" -> {
                checkAttributes(def, setOf("id"))
                elements(def).map { shape ->
                    checkAttributes(shape, geometryAttributes(shape) + setOf("transform", "fill"))
                    val include = maskColour(shape.getAttribute("fill")) ?: true
                    include to geometry(shape).transformed(transformOf(shape))
                }
            }
            else -> {
                problems += "$where: <defs> may only hold <clipPath> and <mask>, found <${def.localName}>"
                return null
            }
        }
        return id to Clip(index, parts)
    }

    /** Inside a mask or clip path: white keeps, black cuts out. Returns true for white. */
    private fun maskColour(value: String): Boolean? = when (value.uppercase()) {
        "#FFF", "#FFFFFF" -> true
        "#000", "#000000" -> false
        else -> null.also { problems += "$where: masks and clip paths may only use #fff and #000, found \"$value\"" }
    }

    /**
     * The transforms from an element's coordinates to the drawing's, one per pose of any moving
     * ancestor: through each motion's [full] cycle, and while it [showing]. [moving] is true inside a
     * moving part.
     */
    private class Frames(val full: List<Affine>, val showing: List<Affine>, val moving: Boolean)

    /** One element as drawing data. [frames] take its parent's coordinates to the drawing's. */
    private fun node(el: Element, quiet: Boolean, frames: Frames): String {
        val name = el.localName ?: ""
        val motion = motionOf(el)
        val clip = clipOf(el)
        val matrix = transformOf(el)
        // This element's own transforms: its matrix, then each pose of its motion about its pivot.
        fun own(full: Boolean) = motionPivot?.let { (primitive, px, py) ->
            CardMotion.poses(primitive, full).map { pose -> matrix * Affine.translate(px, py) * pose * Affine.translate(-px, -py) }
        } ?: listOf(matrix)
        val ownFull = own(full = true)
        val ownShowing = own(full = false)
        val inner = Frames(
            full = frames.full.flatMap { frame -> ownFull.map { frame * it } }.distinct(),
            showing = frames.showing.flatMap { frame -> ownShowing.map { frame * it } }.distinct(),
            moving = frames.moving || motion != "-",
        )
        return when (name) {
            "g" -> {
                checkAttributes(el, setOf("transform", "class", "style", "clip-path", "mask"))
                val children = elements(el).joinToString("") { node(it, quiet, inner) }
                "g ${matrixToken(matrix)} $motion $clip\n${children}e\n"
            }
            in GEOMETRY.keys -> {
                checkAttributes(el, GEOMETRY.getValue(name) + SHAPE_ATTRIBUTES)
                if (geometry(el).none { it is Segment.Line || it is Segment.Cubic }) problems += "$where: a <$name> draws nothing; remove it"
                // Strict SVG: a missing fill is black, which no illustration may use, so every
                // shape says its fill (fill="none" for lines).
                val fill = paint(el.getAttribute("fill").ifEmpty { null }, "fill")
                val stroke = paint(el.getAttribute("stroke").ifEmpty { null }, "stroke")
                val fillAlpha = opacity(el, "fill-opacity")
                val strokeAlpha = opacity(el, "stroke-opacity")
                val strokeWidth = if (el.hasAttribute("stroke-width")) el.getAttribute("stroke-width").toDouble() else 1.0
                val cap = when (el.getAttribute("stroke-linecap")) { "", "butt" -> "b"; "round" -> "r"; "square" -> "s"; else -> "b".also { problems += "$where: unknown stroke-linecap" } }
                val join = when (el.getAttribute("stroke-linejoin")) { "", "miter" -> "m"; "round" -> "r"; "bevel" -> "b"; else -> "m".also { problems += "$where: unknown stroke-linejoin" } }
                val dash = el.getAttribute("stroke-dasharray").let { if (it.isEmpty() || it == "none") "-" else numbers(it).joinToString(",") { v -> n(v) } }
                val radius = if (stroke == "-") 0.0 else strokeWidth / 2
                val outline = outlinePoints(geometry(el))
                for (frame in inner.full) for ((x, y) in outline) drawn += DrawnPoint(frame.x(x, y), frame.y(x, y), radius * frame.scaleFactor(), mustShow = false)
                if (inner.moving) {
                    for (frame in inner.showing) for ((x, y) in outline) drawn += DrawnPoint(frame.x(x, y), frame.y(x, y), radius * frame.scaleFactor(), mustShow = true)
                }
                "p $fill ${n(fillAlpha)} $stroke ${n(strokeAlpha)} ${n(strokeWidth)} $cap $join $dash ${matrixToken(matrix)} $motion $clip ${geometry(el).toPathData()}\n"
            }
            else -> "".also { problems += "$where: unsupported element <$name>" }
        }
    }

    private fun geometryAttributes(el: Element): Set<String> =
        GEOMETRY[el.localName] ?: emptySet<String>().also { problems += "$where: unsupported element <${el.localName}> in a mask or clip path" }

    private fun geometry(el: Element): List<Segment> {
        fun num(attr: String): Double = el.getAttribute(attr).ifEmpty { "0" }.toDouble()
        fun optional(attr: String): Double? = el.getAttribute(attr).ifEmpty { null }?.toDouble()
        return when (el.localName) {
            "path" -> parsePath(el.getAttribute("d"))
            "rect" -> rect(num("x"), num("y"), num("width"), num("height"), optional("rx"), optional("ry"))
            "circle" -> ellipse(num("cx"), num("cy"), num("r"), num("r"))
            "ellipse" -> ellipse(num("cx"), num("cy"), num("rx"), num("ry"))
            "polygon", "polyline" -> {
                val p = numbers(el.getAttribute("points"))
                buildList {
                    add(Segment.Move(p[0], p[1]))
                    for (i in 2 until p.size step 2) add(Segment.Line(p[i], p[i + 1]))
                    if (el.localName == "polygon") add(Segment.Close)
                }
            }
            else -> emptyList()
        }
    }

    /** The element's own bounding box, in its own coordinates (CSS `transform-box: fill-box`). */
    private fun ownBounds(el: Element): Box? = when (el.localName) {
        "g" -> elements(el).fold(null as Box?) { box, child -> childBounds(child)?.union(box) ?: box }
        else -> geometry(el).bounds()
    }

    private fun childBounds(el: Element): Box? {
        val own = transformOf(el)
        return when (el.localName) {
            "g" -> elements(el).fold(null as Box?) { box, child -> childBounds(child)?.let { inner -> transformBox(inner, own).union(box) } ?: box }
            else -> geometry(el).bounds(own)
        }
    }

    private fun transformBox(box: Box, m: Affine): Box {
        val xs = listOf(m.x(box.minX, box.minY), m.x(box.maxX, box.minY), m.x(box.minX, box.maxY), m.x(box.maxX, box.maxY))
        val ys = listOf(m.y(box.minX, box.minY), m.y(box.maxX, box.minY), m.y(box.minX, box.maxY), m.y(box.maxX, box.maxY))
        return Box(xs.min(), ys.min(), xs.max(), ys.max())
    }

    /** The primitive and pivot of the element [motionOf] last read, or null if it doesn't move. */
    private var motionPivot: Triple<String, Double, Double>? = null

    private fun motionOf(el: Element): String {
        motionPivot = null
        val classes = el.getAttribute("class").split(' ').filter { it.isNotBlank() }
        val style = el.getAttribute("style").split(';').map { it.trim() }.filter { it.isNotEmpty() }.associate {
            val (key, value) = it.split(':', limit = 2).map(String::trim)
            key to value
        }
        if (classes.isEmpty()) {
            if (style.isNotEmpty()) problems += "$where: style is only allowed on moving parts (class=\"mo …\")"
            return "-"
        }
        val primitives = classes.filter { it.startsWith("mo-") }.map { it.removePrefix("mo-") }
        if ("mo" !in classes || primitives.size != 1 || classes.size != 2) {
            problems += "$where: moving parts use class=\"mo mo-<primitive>\", found \"${el.getAttribute("class")}\""
            return "-"
        }
        val primitive = primitives.single()
        val defaults = PRIMITIVES[primitive] ?: run {
            problems += "$where: unknown motion primitive \"$primitive\" (known: ${PRIMITIVES.keys.sorted()})"
            return "-"
        }
        hasMotion = true
        if (!CardMotion.knows(primitive)) problems += "$where: the card check doesn't know how far \"$primitive\" moves; add it to CardMotion"
        style.keys.filter { it !in STYLE_KEYS }.forEach { problems += "$where: unsupported style \"$it\" (allowed: $STYLE_KEYS)" }
        if (defaults.movesShape && el.hasAttribute("transform")) {
            problems += "$where: a \"$primitive\" part can't also have a transform attribute (the motion replaces it); wrap it in a <g>"
        }
        val delay = style["animation-delay"]?.let { seconds(it) } ?: 0.0
        val duration = style["animation-duration"]?.let { seconds(it) } ?: 0.0
        val reverse = when (style["animation-direction"]) {
            null, "normal" -> 0
            "reverse" -> 1
            else -> 0.also { problems += "$where: unsupported animation-direction \"${style["animation-direction"]}\"" }
        }
        val (fx, fy) = style["transform-origin"]?.let { origin(it) } ?: defaults.origin
        val box = ownBounds(el) ?: Box(0.0, 0.0, 0.0, 0.0)
        val px = box.minX + fx * box.width
        val py = box.minY + fy * box.height
        motionPivot = Triple(primitive, px, py)
        return "$primitive,${n(delay)},${n(duration)},$reverse,${n(px)},${n(py)}"
    }

    private fun seconds(value: String): Double = when {
        value.endsWith("ms") -> value.removeSuffix("ms").toDouble() / 1000
        value.endsWith("s") -> value.removeSuffix("s").toDouble()
        else -> 0.0.also { problems += "$where: times need a unit (s or ms), found \"$value\"" }
    }

    private fun origin(value: String): Pair<Double, Double> {
        fun part(p: String, horizontal: Boolean): Double = when (p) {
            "center" -> 0.5
            "left" -> 0.0.also { if (!horizontal) problems += "$where: bad transform-origin \"$value\"" }
            "right" -> 1.0.also { if (!horizontal) problems += "$where: bad transform-origin \"$value\"" }
            "top" -> 0.0.also { if (horizontal) problems += "$where: bad transform-origin \"$value\"" }
            "bottom" -> 1.0.also { if (horizontal) problems += "$where: bad transform-origin \"$value\"" }
            else -> if (p.endsWith("%")) p.removeSuffix("%").toDouble() / 100 else 0.5.also { problems += "$where: transform-origin must use percentages or keywords, found \"$value\"" }
        }
        val parts = value.split(' ').filter { it.isNotBlank() }
        return part(parts[0], true) to part(parts.getOrElse(1) { "center" }, false)
    }

    private fun clipOf(el: Element): String {
        val ref = el.getAttribute("clip-path").ifEmpty { el.getAttribute("mask") }
        if (el.hasAttribute("clip-path") && el.hasAttribute("mask")) problems += "$where: an element can't have both clip-path and mask"
        if (ref.isEmpty()) return "-"
        val id = Regex("""url\(#([^)]+)\)""").matchEntire(ref)?.groupValues?.get(1)
        val clip = id?.let { clips[it] }
        if (clip == null) {
            problems += "$where: \"$ref\" doesn't name a <clipPath> or <mask> in <defs>"
            return "-"
        }
        return "c${clip.index}"
    }

    private fun transformOf(el: Element): Affine =
        el.getAttribute("transform").ifEmpty { null }?.let {
            try {
                Affine.parse(it)
            } catch (e: Exception) {
                problems += "$where: ${e.message}"
                Affine.IDENTITY
            }
        } ?: Affine.IDENTITY

    private fun matrixToken(m: Affine) = if (m.isIdentity) "-" else listOf(m.a, m.b, m.c, m.d, m.e, m.f).joinToString(",") { n(it) }

    private fun paint(value: String?, what: String): String {
        if (value == null) {
            // SVG's default fill is black, which no illustration may use; strokes default to none.
            if (what == "fill") problems += "$where: a shape has no fill, so SVG would paint it black; set fill=\"none\" or a palette colour"
            return "-"
        }
        if (value == "none") return "-"
        val hex = value.uppercase()
        SLOTS[hex]?.let { return it }
        if (hex in FIXED) return hex.removePrefix("#")
        if (hex in setOf("#FFF", "#FFFFFF", "#000", "#000000")) {
            problems += "$where: $value is only allowed inside <mask> and <clipPath>"
        } else {
            problems += "$where: unknown colour $value in $what (use a palette slot #FF00C0–#FF00C4 or a fixed colour: $FIXED)"
        }
        return "-"
    }

    private fun opacity(el: Element, attr: String): Double {
        val value = el.getAttribute(attr).ifEmpty { return 1.0 }.toDouble()
        if (value < 0 || value > 1) problems += "$where: $attr must be between 0 and 1"
        return value
    }

    private fun checkAttributes(el: Element, allowed: Set<String>) {
        val attrs = el.attributes
        for (i in 0 until attrs.length) {
            val attr = attrs.item(i)
            val name = attr.nodeName
            if (name == "xmlns" || name.startsWith("xmlns:")) continue
            if (name !in allowed) problems += "$where: <${el.localName}> has an unsupported attribute \"$name\""
        }
    }

    private fun parseXml(file: File): Element? = try {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        factory.newDocumentBuilder().parse(file).documentElement
    } catch (e: Exception) {
        problems += "$where: not valid XML (${e.message})"
        null
    }

    private fun elements(parent: Element): List<Element> {
        val out = ArrayList<Element>()
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            when (child.nodeType) {
                Node.ELEMENT_NODE -> out += child as Element
                Node.TEXT_NODE -> if (child.textContent.isNotBlank()) problems += "$where: unexpected text \"${child.textContent.trim()}\""
                else -> Unit
            }
        }
        return out
    }

    // ---- Catalogue ------------------------------------------------------------------------

    private fun catalogSource(metadata: Metadata): String = buildString {
        appendLine("/*")
        appendLine(" * This Source Code Form is subject to the terms of the Mozilla Public")
        appendLine(" * License, v. 2.0. If a copy of the MPL was not distributed with this")
        appendLine(" * file, You can obtain one at https://mozilla.org/MPL/2.0/.")
        appendLine(" */")
        appendLine()
        appendLine("// Generated from art/motifs.json by the generateIllustrationCatalog task. Do not edit.")
        appendLine()
        appendLine("package io.github.davinkaru.anyversary.core.illustration")
        appendLine()
        appendLine("import io.github.davinkaru.anyversary.core.moment.MomentKind")
        appendLine()
        appendLine("internal object GeneratedIllustrationCatalog {")
        appendLine("    val categories: List<IllustrationCategory> = listOf(")
        metadata.categories.sortedBy { it.order }.forEach {
            appendLine("        IllustrationCategory(${q(it.id)}, ${q(it.name)}, ${q(it.description)}),")
        }
        appendLine("    )")
        appendLine()
        appendLine("    val illustrations: List<Illustration> = listOf(")
        metadata.motifs.forEach { m ->
            appendLine("        Illustration(")
            appendLine("            id = ${q(m.id)},")
            appendLine("            name = ${q(m.name)},")
            appendLine("            category = ${q(m.category)},")
            appendLine("            use = IllustrationUse.${m.use.uppercase()},")
            appendLine("            animated = ${m.animated},")
            appendLine("            tags = ${list(m.tags)},")
            appendLine("            phrases = ${list(m.phrases)},")
            appendLine("            exclusions = ${list(m.exclusions)},")
            appendLine("            leans = listOf(${m.leans.joinToString { "MomentKind.${it.uppercase()}" }}),")
            appendLine("        ),")
        }
        appendLine("    )")
        appendLine()
        appendLine("    val kindDefaults: Map<MomentKind, String> = mapOf(")
        metadata.kindDefaults.forEach { (kind, id) -> appendLine("        MomentKind.${kind.uppercase()} to ${q(id)},") }
        appendLine("    )")
        appendLine("}")
    }

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
    private fun list(items: List<String>) = "listOf(${items.joinToString { q(it) }})"

    private class PrimitiveDefaults(val origin: Pair<Double, Double>, val movesShape: Boolean)

    private companion object {
        val ID = Regex("[a-z0-9]+")
        val USES = listOf("celebratory", "everyday", "quiet")
        val KINDS = listOf("birthday", "anniversary", "started", "achieved", "remembrance", "other")

        val SLOTS = mapOf("#FF00C0" to "C", "#FF00C1" to "S", "#FF00C2" to "L", "#FF00C3" to "K", "#FF00C4" to "D")

        /** Never recoloured (art/README.md): warm light, plus confetti and sprinkle accents. */
        val FIXED = setOf("#FFC46B", "#FF9A4D", "#FFF1D6", "#E98A9A", "#8DB8E8", "#9CC5A1")

        val STYLE_KEYS = setOf("animation-delay", "animation-duration", "animation-direction", "transform-origin")

        val SHAPE_ATTRIBUTES = setOf(
            "fill", "fill-opacity", "stroke", "stroke-width", "stroke-opacity", "stroke-linecap", "stroke-linejoin",
            "stroke-dasharray", "transform", "class", "style", "clip-path", "mask",
        )

        val GEOMETRY = mapOf(
            "path" to setOf("d"),
            "rect" to setOf("x", "y", "width", "height", "rx", "ry"),
            "circle" to setOf("cx", "cy", "r"),
            "ellipse" to setOf("cx", "cy", "rx", "ry"),
            "polygon" to setOf("points"),
            "polyline" to setOf("points"),
        )

        private val CENTRE = 0.5 to 0.5
        private val BASE = 0.5 to 1.0
        private val TOP = 0.5 to 0.0

        /** The primitives in art/motion.css: their default pivot, and whether they move the shape. */
        val PRIMITIVES = mapOf(
            "flick" to PrimitiveDefaults(BASE, true),
            "glow" to PrimitiveDefaults(CENTRE, false),
            "bob" to PrimitiveDefaults(CENTRE, true),
            "run" to PrimitiveDefaults(CENTRE, true),
            "dash" to PrimitiveDefaults(CENTRE, true),
            "sway" to PrimitiveDefaults(BASE, true),
            "rise" to PrimitiveDefaults(CENTRE, true),
            "float" to PrimitiveDefaults(CENTRE, true),
            "twinkle" to PrimitiveDefaults(CENTRE, true),
            "swing" to PrimitiveDefaults(TOP, true),
            "press" to PrimitiveDefaults(CENTRE, true),
            "lift" to PrimitiveDefaults(CENTRE, true),
            "clinkl" to PrimitiveDefaults(BASE, true),
            "clinkr" to PrimitiveDefaults(BASE, true),
            "glide" to PrimitiveDefaults(CENTRE, true),
            "step" to PrimitiveDefaults(CENTRE, false),
            "pop" to PrimitiveDefaults(CENTRE, true),
            "wiggle" to PrimitiveDefaults(CENTRE, true),
            "lightpulse" to PrimitiveDefaults(CENTRE, false),
            "streak" to PrimitiveDefaults(CENTRE, true),
            "spin" to PrimitiveDefaults(CENTRE, true),
            "beat" to PrimitiveDefaults(CENTRE, true),
            "wag" to PrimitiveDefaults(CENTRE, true),
        )
    }
}
