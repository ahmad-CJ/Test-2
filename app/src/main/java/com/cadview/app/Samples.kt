package com.cadview.app

import kotlin.math.*

class Sample(val title: String, val desc: String, val build: () -> Drawing)

private class B {
    val e = ArrayList<Ent>(); val layers = LinkedHashMap<String, Layer>()
    fun layer(n: String, c: Int) { layers[n] = Layer(n, c, false) }
    private fun <T : Ent> add(l: String, x: T): T { x.layer = l; e.add(x); return x }
    fun line(l: String, x1: Double, y1: Double, x2: Double, y2: Double) = add(l, Poly(doubleArrayOf(x1, y1, x2, y2), false))
    fun poly(l: String, vararg p: Double, closed: Boolean = false) = add(l, Poly(p, closed))
    fun rect(l: String, x: Double, y: Double, w: Double, h: Double) = poly(l, x, y, x + w, y, x + w, y + h, x, y + h, closed = true)
    fun circ(l: String, x: Double, y: Double, r: Double) = add(l, Circ(x, y, r))
    fun arc(l: String, x: Double, y: Double, r: Double, a0: Double, a1: Double) = add(l, Arc(x, y, r, a0, a1))
    fun text(l: String, x: Double, y: Double, h: Double, s: String, ha: Int = 0) = add(l, Txt(x, y, h, s, 0.0, ha, 0))
    fun build(): Drawing {
        var x0 = 1e300; var y0 = 1e300; var x1 = -1e300; var y1 = -1e300
        fun bb(x: Double, y: Double) { x0 = min(x0, x); y0 = min(y0, y); x1 = max(x1, x); y1 = max(y1, y) }
        for (n in e) when (n) {
            is Poly -> { var k = 0; while (k < n.p.size) { bb(n.p[k], n.p[k + 1]); k += 2 } }
            is Circ -> { bb(n.x - n.r, n.y - n.r); bb(n.x + n.r, n.y + n.r) }
            is Arc -> { bb(n.x - n.r, n.y - n.r); bb(n.x + n.r, n.y + n.r) }
            is Txt -> bb(n.x, n.y)
            is Ins -> {}
        }
        return Drawing(layers, e, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0, y1 - y0)
    }
}

object Samples {
    fun all() = listOf(
        Sample("Apartment plan", "Walls, doors, dimensions and room labels", ::apartment),
        Sample("Mechanical plate", "Bolt holes, slot, centre lines", ::plate),
        Sample("Site plan", "Plot boundary, buildings, roads and trees", ::site)
    )

    private fun apartment(): Drawing = B().apply {
        layer("WALLS", INK); layer("DOORS", aci(3)); layer("DIM", aci(4)); layer("TEXT", aci(2)); layer("COLUMNS", aci(1))
        rect("WALLS", 0.0, 0.0, 12.0, 9.0); rect("WALLS", 0.25, 0.25, 11.5, 8.5)
        poly("WALLS", 7.0, 0.25, 7.0, 8.75); poly("WALLS", 0.25, 5.0, 7.0, 5.0); poly("WALLS", 7.0, 4.0, 11.75, 4.0)
        arc("DOORS", 7.0, 1.2, 0.9, 90.0, 180.0); arc("DOORS", 3.0, 5.0, 0.9, 0.0, 90.0); arc("DOORS", 7.0, 6.5, 0.9, 180.0, 270.0)
        poly("DOORS", 3.0, 0.0, 5.0, 0.0); poly("DOORS", 12.0, 5.5, 12.0, 7.5)
        circ("COLUMNS", 7.0, 4.5, 0.18)
        poly("DIM", 0.0, -1.0, 12.0, -1.0); line("DIM", 0.0, -1.25, 0.0, -0.75); line("DIM", 12.0, -1.25, 12.0, -0.75)
        text("TEXT", 6.0, -1.8, 0.4, "12.00 m", 1)
        text("TEXT", 3.5, 2.5, 0.45, "Bedroom", 1); text("TEXT", 3.5, 6.8, 0.45, "Kitchen", 1)
        text("TEXT", 9.4, 6.5, 0.45, "Living room", 1); text("TEXT", 9.4, 2.0, 0.45, "Bath", 1)
    }.build()

    private fun plate(): Drawing = B().apply {
        layer("OUTLINE", INK); layer("HOLES", aci(5)); layer("CENTER", aci(1)); layer("TEXT", aci(2))
        val w = 200.0; val h = 120.0; val r = 15.0
        line("OUTLINE", r, 0.0, w - r, 0.0); line("OUTLINE", w, r, w, h - r); line("OUTLINE", w - r, h, r, h); line("OUTLINE", 0.0, h - r, 0.0, r)
        arc("OUTLINE", w - r, r, r, 270.0, 360.0); arc("OUTLINE", w - r, h - r, r, 0.0, 90.0)
        arc("OUTLINE", r, h - r, r, 90.0, 180.0); arc("OUTLINE", r, r, r, 180.0, 270.0)
        for ((x, y) in listOf(25.0 to 25.0, 175.0 to 25.0, 25.0 to 95.0, 175.0 to 95.0)) { circ("HOLES", x, y, 8.0); line("CENTER", x - 12, y, x + 12, y); line("CENTER", x, y - 12, x, y + 12) }
        circ("HOLES", 100.0, 60.0, 30.0); circ("HOLES", 100.0, 60.0, 18.0)
        line("CENTER", 60.0, 60.0, 140.0, 60.0); line("CENTER", 100.0, 20.0, 100.0, 100.0)
        text("TEXT", 100.0, -14.0, 7.0, "PLATE 200 x 120 x 10", 1); text("TEXT", 100.0, 108.0, 5.0, "4x \u00D816  |  \u00D860 / \u00D836", 1)
    }.build()

    private fun site(): Drawing = B().apply {
        layer("PLOT", aci(2)); layer("BUILDING", INK); layer("ROAD", aci(8)); layer("TREES", aci(3)); layer("TEXT", aci(4))
        poly("PLOT", 0.0, 0.0, 60.0, 0.0, 66.0, 38.0, 48.0, 52.0, 6.0, 46.0, closed = true)
        poly("BUILDING", 14.0, 10.0, 40.0, 10.0, 40.0, 24.0, 28.0, 24.0, 28.0, 32.0, 14.0, 32.0, closed = true)
        poly("BUILDING", 46.0, 30.0, 58.0, 30.0, 58.0, 40.0, 46.0, 40.0, closed = true)
        poly("ROAD", -20.0, -8.0, 80.0, -8.0); poly("ROAD", -20.0, -16.0, 80.0, -16.0)
        poly("ROAD", 76.0, -16.0, 90.0, 20.0, 80.0, 60.0)
        for ((x, y) in listOf(8.0 to 4.0, 52.0 to 6.0, 54.0 to 46.0, 10.0 to 40.0)) { circ("TREES", x, y, 2.5); circ("TREES", x, y, 0.4) }
        text("TEXT", 27.0, 17.0, 2.2, "Main house", 1); text("TEXT", 52.0, 34.0, 1.8, "Garage", 1); text("TEXT", 30.0, -12.5, 2.0, "Main Street", 1)
        text("TEXT", 24.0, 42.0, 2.0, "Plot area: see Measure > Area", 0)
    }.build()
}
