package com.cadview.app

import android.graphics.Color as AColor
import java.io.InputStream
import kotlin.math.*

const val INK = 0       // "white on dark / black on light"
const val BYBLOCK = 1

class Layer(val name: String, val color: Int, val off: Boolean)
sealed class Ent { var layer = "0"; var color: Int? = null }
class Poly(val p: DoubleArray, val closed: Boolean) : Ent()
class Circ(val x: Double, val y: Double, val r: Double) : Ent()
class Arc(val x: Double, val y: Double, val r: Double, val a0: Double, val a1: Double) : Ent()
class Txt(val x: Double, val y: Double, val h: Double, val s: String, val rot: Double, val ha: Int, val va: Int) : Ent()
class Ins(val n: String, val x: Double, val y: Double, val sx: Double, val sy: Double, val rot: Double) : Ent()
/** Coordinates are absolute; (ox, oy) is the centre used to keep float precision when rendering. */
class Drawing(val layers: Map<String, Layer>, val ents: List<Ent>, val ox: Double, val oy: Double, val w: Double, val h: Double)

private typealias G = List<Pair<Int, String>>
private fun G.d(c: Int, def: Double = 0.0) = firstOrNull { it.first == c }?.second?.toDoubleOrNull() ?: def
private fun G.s(c: Int) = firstOrNull { it.first == c }?.second
private fun G.i(c: Int, def: Int = 0) = firstOrNull { it.first == c }?.second?.toIntOrNull() ?: def
private fun G.col(): Int? {
    s(420)?.toIntOrNull()?.let { return 0xFF000000.toInt() or it }
    val v = s(62)?.toIntOrNull() ?: return null
    return when (v) { 256 -> null; 0 -> BYBLOCK; else -> aci(abs(v)) }
}

fun aci(i: Int): Int = when (i) {
    7 -> INK
    1 -> 0xFFFF0000.toInt(); 2 -> 0xFFFFFF00.toInt(); 3 -> 0xFF00FF00.toInt()
    4 -> 0xFF00FFFF.toInt(); 5 -> 0xFF0000FF.toInt(); 6 -> 0xFFFF00FF.toInt()
    8 -> 0xFF808080.toInt(); 9 -> 0xFFC0C0C0.toInt()
    in 10..249 -> {
        val k = (i - 10) % 10
        val v = floatArrayOf(1f, 1f, .65f, .65f, .5f, .5f, .3f, .3f, .15f, .15f)[k]
        AColor.HSVToColor(floatArrayOf(((i - 10) / 10) * 15f, if (k % 2 == 0) 1f else .5f, v))
    }
    in 250..255 -> { val g = 51 + (i - 250) * 40; 0xFF000000.toInt() or (g shl 16) or (g shl 8) or g }
    else -> INK
}

fun Drawing.colorOf(e: Ent, ink: Int): Int {
    var c = e.color
    if (c == null || c == BYBLOCK) c = layers[e.layer]?.color ?: INK
    return if (c == INK) ink else c
}

private fun addSeg(o: ArrayList<Double>, x1: Double, y1: Double, x2: Double, y2: Double, b: Double) {
    if (abs(b) > 1e-9) {
        val k = (1 - b * b) / (4 * b)
        val cx = (x1 + x2) / 2 - (y2 - y1) * k; val cy = (y1 + y2) / 2 + (x2 - x1) * k
        val a = atan2(y1 - cy, x1 - cx); val sw = 4 * atan(b); val r = hypot(x1 - cx, y1 - cy)
        val n = max(2, ceil(abs(sw) / (PI / 24)).toInt())
        for (i in 1 until n) { val t = a + sw * i / n; o.add(cx + r * cos(t)); o.add(cy + r * sin(t)) }
    }
    o.add(x2); o.add(y2)
}

private fun polyFrom(xs: List<Double>, ys: List<Double>, bs: List<Double>, closed: Boolean): Poly? {
    if (xs.size < 2) return null
    val o = ArrayList<Double>(); o.add(xs[0]); o.add(ys[0])
    for (i in 1 until xs.size) addSeg(o, xs[i - 1], ys[i - 1], xs[i], ys[i], bs[i - 1])
    if (closed) addSeg(o, xs.last(), ys.last(), xs[0], ys[0], bs.last())
    return Poly(o.toDoubleArray(), closed)
}

private fun clean(s: String, mt: Boolean): String {
    var r = s.replace(Regex("\\\\U\\+([0-9A-Fa-f]{4})")) { it.groupValues[1].toInt(16).toChar().toString() }
        .replace("%%c", "Ø", true).replace("%%d", "°", true).replace("%%p", "±", true)
    if (mt) r = r.replace("\\P", "\n").replace(Regex("\\\\[A-Za-z][^;\\\\]*;"), "")
        .replace(Regex("\\\\[LlOoKk]"), "").replace("{", "").replace("}", "")
    return r
}

private class PB(val g: G, val closed: Boolean) {
    val xs = ArrayList<Double>(); val ys = ArrayList<Double>(); val bs = ArrayList<Double>()
}

object Dxf {
    fun parse(ins: InputStream): Drawing {
        val br = ins.bufferedReader(Charsets.UTF_8)
        val layers = LinkedHashMap<String, Layer>()
        val blocks = HashMap<String, ArrayList<Ent>>(); val bases = HashMap<String, DoubleArray>()
        val top = ArrayList<Ent>()
        var sec = ""; var cur: ArrayList<Ent>? = null; var pb: PB? = null

        fun add(e: Ent, g: G) { e.layer = g.s(8) ?: "0"; e.color = g.col(); (cur ?: top).add(e) }

        fun handle(t: String, g: G) {
            if (t == "SECTION") { sec = g.s(2) ?: ""; return }
            if (t == "ENDSEC") { sec = ""; return }
            if (sec == "TABLES") {
                if (t == "LAYER") {
                    val n = g.s(2) ?: return; val v = g.i(62, 7)
                    val c = g.s(420)?.toIntOrNull()?.let { 0xFF000000.toInt() or it } ?: aci(abs(v))
                    layers[n] = Layer(n, c, v < 0 || (g.i(70) and 1) != 0)
                }
                return
            }
            if (sec == "BLOCKS") {
                if (t == "BLOCK") {
                    val n = g.s(2) ?: ""; val nb = ArrayList<Ent>(); cur = nb; blocks[n] = nb
                    bases[n] = doubleArrayOf(g.d(10), g.d(20)); return
                }
                if (t == "ENDBLK") { cur = null; return }
            } else if (sec != "ENTITIES") return
            if (g.i(67) == 1) return  // paper space

            when (t) {
                "LINE" -> add(Poly(doubleArrayOf(g.d(10), g.d(20), g.d(11), g.d(21)), false), g)
                "LWPOLYLINE" -> {
                    val xs = ArrayList<Double>(); val ys = ArrayList<Double>(); val bs = ArrayList<Double>()
                    for ((c, v) in g) when (c) {
                        10 -> { xs.add(v.toDoubleOrNull() ?: 0.0); ys.add(0.0); bs.add(0.0) }
                        20 -> if (ys.isNotEmpty()) ys[ys.lastIndex] = v.toDoubleOrNull() ?: 0.0
                        42 -> if (bs.isNotEmpty()) bs[bs.lastIndex] = v.toDoubleOrNull() ?: 0.0
                    }
                    polyFrom(xs, ys, bs, (g.i(70) and 1) != 0)?.let { add(it, g) }
                }
                "POLYLINE" -> pb = PB(g, (g.i(70) and 1) != 0)
                "VERTEX" -> pb?.let { it.xs.add(g.d(10)); it.ys.add(g.d(20)); it.bs.add(g.d(42)) }
                "SEQEND" -> { pb?.let { b -> polyFrom(b.xs, b.ys, b.bs, b.closed)?.let { p -> add(p, b.g) } }; pb = null }
                "CIRCLE" -> add(Circ(g.d(10), g.d(20), g.d(40)), g)
                "ARC" -> add(Arc(g.d(10), g.d(20), g.d(40), g.d(50), g.d(51, 360.0)), g)
                "ELLIPSE" -> {
                    val cx = g.d(10); val cy = g.d(20); val mx = g.d(11); val my = g.d(21); val ra = g.d(40, 1.0)
                    val t0 = g.d(41); var sw = g.d(42, 2 * PI) - t0; if (sw <= 0) sw += 2 * PI
                    val o = ArrayList<Double>()
                    for (i in 0..72) { val a = t0 + sw * i / 72; o.add(cx + mx * cos(a) - ra * my * sin(a)); o.add(cy + my * cos(a) + ra * mx * sin(a)) }
                    add(Poly(o.toDoubleArray(), false), g)
                }
                "SPLINE" -> {
                    val fx = ArrayList<Double>(); val fy = ArrayList<Double>(); val cx = ArrayList<Double>(); val cy = ArrayList<Double>()
                    for ((c, v) in g) { val d = v.toDoubleOrNull() ?: 0.0
                        when (c) { 11 -> fx.add(d); 21 -> fy.add(d); 10 -> cx.add(d); 20 -> cy.add(d) } }
                    val (xs, ys) = if (fx.size >= 2) fx to fy else cx to cy
                    val n = min(xs.size, ys.size)
                    if (n >= 2) add(Poly(DoubleArray(n * 2) { if (it % 2 == 0) xs[it / 2] else ys[it / 2] }, false), g)
                }
                "TEXT", "MTEXT" -> {
                    val mt = t == "MTEXT"
                    val raw = (if (mt) g.filter { it.first == 3 }.joinToString("") { it.second } else "") + (g.s(1) ?: "")
                    val s = clean(raw, mt); if (s.isBlank()) return
                    var x = g.d(10); var y = g.d(20); val ha: Int; val va: Int
                    if (mt) { val a = g.i(71, 1); ha = (a - 1) % 3; va = 2 - (a - 1) / 3 }
                    else {
                        val h72 = g.i(72); val v73 = g.i(73)
                        ha = when (h72) { 1, 4 -> 1; 2 -> 2; else -> 0 }; va = when (v73) { 2 -> 1; 3 -> 2; else -> 0 }
                        if ((h72 != 0 || v73 != 0) && g.s(11) != null) { x = g.d(11); y = g.d(21) }
                    }
                    val rot = if (mt && g.s(11) != null) Math.toDegrees(atan2(g.d(21), g.d(11))) else g.d(50)
                    add(Txt(x, y, g.d(40, 1.0), s, rot, ha, va), g)
                }
                "INSERT" -> add(Ins(g.s(2) ?: "", g.d(10), g.d(20), g.d(41, 1.0), g.d(42, 1.0), g.d(50)), g)
            }
        }

        var type = ""; var rec: ArrayList<Pair<Int, String>>? = null
        while (true) {
            val a = br.readLine() ?: break; val v = br.readLine() ?: break
            val c = a.trim().toIntOrNull() ?: continue
            if (c == 0) { rec?.let { handle(type, it) }; type = v.trim(); rec = ArrayList() } else rec?.add(c to v.trim())
        }
        rec?.let { handle(type, it) }

        fun xf(e: Ent, i: Ins, bx: Double, by: Double): Ent {
            val a = Math.toRadians(i.rot); val co = cos(a); val si = sin(a)
            fun mx(x: Double, y: Double) = (x - bx) * i.sx * co - (y - by) * i.sy * si + i.x
            fun my(x: Double, y: Double) = (x - bx) * i.sx * si + (y - by) * i.sy * co + i.y
            val n: Ent = when (e) {
                is Poly -> Poly(DoubleArray(e.p.size) { k -> if (k % 2 == 0) mx(e.p[k], e.p[k + 1]) else my(e.p[k - 1], e.p[k]) }, e.closed)
                is Circ -> Circ(mx(e.x, e.y), my(e.x, e.y), e.r * abs(i.sx))
                is Arc -> Arc(mx(e.x, e.y), my(e.x, e.y), e.r * abs(i.sx), e.a0 + i.rot, e.a1 + i.rot)
                is Txt -> Txt(mx(e.x, e.y), my(e.x, e.y), e.h * abs(i.sy), e.s, e.rot + i.rot, e.ha, e.va)
                is Ins -> e
            }
            n.layer = if (e.layer == "0") i.layer else e.layer
            n.color = if (e.color == BYBLOCK) i.color else e.color
            return n
        }
        fun flat(l: List<Ent>, d: Int, out: MutableList<Ent>) {
            for (e in l) {
                if (e is Ins) {
                    if (d >= 6) continue
                    val b = blocks[e.n] ?: continue; val bs = bases[e.n] ?: doubleArrayOf(0.0, 0.0)
                    val tmp = ArrayList<Ent>(); flat(b, d + 1, tmp)
                    for (s in tmp) out.add(xf(s, e, bs[0], bs[1]))
                } else out.add(e)
            }
        }
        val ents = ArrayList<Ent>(); flat(top, 0, ents)

        var x0 = 1e300; var y0 = 1e300; var x1 = -1e300; var y1 = -1e300
        fun bb(x: Double, y: Double) { x0 = min(x0, x); y0 = min(y0, y); x1 = max(x1, x); y1 = max(y1, y) }
        for (e in ents) {
            if (!layers.containsKey(e.layer)) layers[e.layer] = Layer(e.layer, INK, false)
            when (e) {
                is Poly -> { var k = 0; while (k < e.p.size) { bb(e.p[k], e.p[k + 1]); k += 2 } }
                is Circ -> { bb(e.x - e.r, e.y - e.r); bb(e.x + e.r, e.y + e.r) }
                is Arc -> { bb(e.x - e.r, e.y - e.r); bb(e.x + e.r, e.y + e.r) }
                is Txt -> bb(e.x, e.y)
                is Ins -> {}
            }
        }
        if (x0 > x1) throw IllegalStateException("No drawable 2D entities found in this file.")
        return Drawing(layers, ents, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0, y1 - y0)
    }
}

/** Snap candidates (relative to drawing centre): vertices, arc ends, centres, text anchors. */
fun Drawing.snapPts(): FloatArray {
    val o = ArrayList<Float>()
    fun p(x: Double, y: Double) { o.add((x - ox).toFloat()); o.add((y - oy).toFloat()) }
    for (e in ents) when (e) {
        is Poly -> { var k = 0; while (k < e.p.size) { p(e.p[k], e.p[k + 1]); k += 2 } }
        is Circ -> p(e.x, e.y)
        is Arc -> { p(e.x, e.y); p(e.x + e.r * cos(Math.toRadians(e.a0)), e.y + e.r * sin(Math.toRadians(e.a0)))
            p(e.x + e.r * cos(Math.toRadians(e.a1)), e.y + e.r * sin(Math.toRadians(e.a1))) }
        is Txt -> p(e.x, e.y)
        is Ins -> {}
    }
    return o.toFloatArray()
}
