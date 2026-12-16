package com.cadview.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.*

enum class Tool { PAN, MEASURE }

class Pal(val dark: Boolean) {
    val bg = (if (dark) 0xFF0C1520 else 0xFFF4F6F8).toInt()
    val panel = (if (dark) 0xFF121E2B else 0xFFFFFFFF).toInt()
    val ink = (if (dark) 0xFFE6EDF3 else 0xFF10171D).toInt()
    val accent = (if (dark) 0xFFFFB347 else 0xFFC4510C).toInt()
    fun fix(c: Int): Int {
        val l = (0.299 * ((c shr 16) and 255) + 0.587 * ((c shr 8) and 255) + 0.114 * (c and 255)) / 255
        return if (dark && l < 0.3) ColorUtils.blendARGB(c, -1, 0.55f)
        else if (!dark && l > 0.8) ColorUtils.blendARGB(c, 0xFF000000.toInt(), 0.5f) else c
    }
}

class ViewerVM : ViewModel() {
    var drawing by mutableStateOf<Drawing?>(null)
    var fileName by mutableStateOf("")
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var hidden by mutableStateOf(setOf<String>())
    var tool by mutableStateOf(Tool.PAN)
    var dark by mutableStateOf(true)
    var fitTick by mutableIntStateOf(0)
    var mpts by mutableStateOf(listOf<Offset>())

    fun addMeasure(p: Offset) { mpts = if (mpts.size >= 2) listOf(p) else mpts + p }

    fun open(c: Context, uri: Uri) {
        busy = true; error = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val name = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: (uri.lastPathSegment ?: "drawing")
                val src = File(c.cacheDir, "in.bin")
                c.contentResolver.openInputStream(uri)!!.use { i -> src.outputStream().use { o -> i.copyTo(o) } }
                val head = src.inputStream().use { val b = ByteArray(24); val n = it.read(b); String(b, 0, max(n, 0), Charsets.ISO_8859_1) }
                val dxf = when {
                    head.startsWith("AC10") -> {
                        val out = File(c.cacheDir, "out.dxf"); out.delete()
                        val r = Native.dwgToDxf(src.path, out.path)
                        if (r != 0 || !out.exists() || out.length() == 0L) error("This DWG could not be read (code $r).")
                        out
                    }
                    head.startsWith("AutoCAD Binary DXF") -> error("Binary DXF is not supported yet.")
                    else -> src
                }
                val d = dxf.inputStream().buffered().use { Dxf.parse(it) }
                drawing = d; fileName = name; hidden = d.layers.values.filter { it.off }.map { it.name }.toSet()
                mpts = emptyList(); tool = Tool.PAN; fitTick++
            } catch (t: Throwable) { error = t.message ?: "Could not open this file." }
            busy = false
        }
    }
}

class MainActivity : ComponentActivity() {
    private val vm: ViewerVM by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) intent?.data?.let { vm.open(applicationContext, it) }
        setContent { App(vm) }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); intent.data?.let { vm.open(applicationContext, it) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: ViewerVM) {
    val pal = Pal(vm.dark)
    val scheme = if (vm.dark) darkColorScheme(primary = Color(pal.accent), background = Color(pal.bg), surface = Color(pal.panel), onSurface = Color(pal.ink), onBackground = Color(pal.ink))
    else lightColorScheme(primary = Color(pal.accent), background = Color(pal.bg), surface = Color(pal.panel), onSurface = Color(pal.ink), onBackground = Color(pal.ink))
    MaterialTheme(colorScheme = scheme) {
        val ctx = LocalContext.current
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) vm.open(ctx.applicationContext, u) }
        var layersOpen by remember { mutableStateOf(false) }
        val d = vm.drawing
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(vm.fileName.ifEmpty { "CAD Viewer" }, maxLines = 1, fontWeight = FontWeight.SemiBold) },
                    actions = {
                        IconButton(onClick = { picker.launch(arrayOf("*/*")) }) { Icon(Icons.Outlined.FolderOpen, "Open drawing") }
                        IconButton(onClick = { vm.dark = !vm.dark }) { Icon(if (vm.dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, "Toggle theme") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(pal.panel), titleContentColor = Color(pal.ink), actionIconContentColor = Color(pal.ink))
                )
            },
            bottomBar = {
                if (d != null) NavigationBar(containerColor = Color(pal.panel)) {
                    NavigationBarItem(vm.tool == Tool.PAN, { vm.tool = Tool.PAN }, { Icon(Icons.Outlined.PanTool, null) }, label = { Text("Pan") })
                    NavigationBarItem(vm.tool == Tool.MEASURE, { vm.tool = Tool.MEASURE; vm.mpts = emptyList() }, { Icon(Icons.Outlined.Straighten, null) }, label = { Text("Measure") })
                    NavigationBarItem(false, { layersOpen = true }, { Icon(Icons.Outlined.Layers, null) }, label = { Text("Layers") })
                    NavigationBarItem(false, { vm.fitTick++ }, { Icon(Icons.Outlined.FitScreen, null) }, label = { Text("Fit") })
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().background(Color(pal.bg))) {
                if (d == null) {
                    Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Open a drawing", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("DWG and DXF open directly. Files stay on your device.", color = Color(pal.ink).copy(alpha = .65f))
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choose file") }
                    }
                } else {
                    CadView(vm, d, pal)
                    if (vm.tool == Tool.MEASURE) Readout(vm, pal)
                }
                if (vm.busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
                vm.error?.let {
                    Card(Modifier.align(Alignment.BottomCenter).padding(12.dp)) {
                        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(it, Modifier.weight(1f).padding(vertical = 12.dp)); TextButton({ vm.error = null }) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
        if (layersOpen && d != null) LayerSheet(vm, d, pal) { layersOpen = false }
    }
}

@Composable
fun BoxScope.Readout(vm: ViewerVM, pal: Pal) {
    val p = vm.mpts
    val text = when (p.size) {
        0 -> "Tap the first point. Corners and endpoints snap automatically."
        1 -> "Tap the second point."
        else -> { val dx = (p[1].x - p[0].x).toDouble(); val dy = (p[1].y - p[0].y).toDouble()
            val a = (Math.toDegrees(atan2(dy, dx)) + 360) % 360
            "Distance %.3f   Δx %.3f   Δy %.3f   Angle %.1f°".format(hypot(dx, dy), dx, dy, a) }
    }
    Surface(Modifier.align(Alignment.TopCenter).padding(10.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp), tonalElevation = 3.dp) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontSize = 13.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayerSheet(vm: ViewerVM, d: Drawing, pal: Pal, close: () -> Unit) {
    val counts = remember(d) { d.ents.groupingBy { it.layer }.eachCount() }
    val names = remember(d) { d.layers.keys.sorted() }
    ModalBottomSheet(onDismissRequest = close) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Layers (${names.size})", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            TextButton({ vm.hidden = emptySet() }) { Text("Show all") }
            TextButton({ vm.hidden = names.toSet() }) { Text("Hide all") }
        }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(names) { n ->
                val l = d.layers[n]!!
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(pal.fix(if (l.color == INK) pal.ink else l.color))))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(n, maxLines = 1); Text("${counts[n] ?: 0} objects", fontSize = 12.sp, color = Color(pal.ink).copy(alpha = .6f)) }
                    Switch(n !in vm.hidden, { on -> vm.hidden = if (on) vm.hidden - n else vm.hidden + n })
                }
            }
        }
    }
}

fun buildPaths(d: Drawing, hidden: Set<String>, pal: Pal): Map<Int, Path> {
    val m = HashMap<Int, Path>()
    for (e in d.ents) {
        if (e is Txt || e is Ins || e.layer in hidden) continue
        val p = m.getOrPut(pal.fix(d.colorOf(e, pal.ink))) { Path() }
        when (e) {
            is Poly -> { var k = 0
                while (k < e.p.size) { val x = (e.p[k] - d.ox).toFloat(); val y = (e.p[k + 1] - d.oy).toFloat(); if (k == 0) p.moveTo(x, y) else p.lineTo(x, y); k += 2 }
                if (e.closed) p.close() }
            is Circ -> p.addOval(Rect(Offset((e.x - d.ox).toFloat(), (e.y - d.oy).toFloat()), e.r.toFloat()))
            is Arc -> { var sw = (e.a1 - e.a0) % 360; if (sw <= 0) sw += 360
                p.arcTo(Rect(Offset((e.x - d.ox).toFloat(), (e.y - d.oy).toFloat()), e.r.toFloat()), e.a0.toFloat(), sw.toFloat(), true) }
            else -> {}
        }
    }
    return m
}

@Composable
fun CadView(vm: ViewerVM, d: Drawing, pal: Pal) {
    var s by remember(d) { mutableFloatStateOf(1f) }
    var off by remember(d) { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(d, size, vm.fitTick) {
        if (size.width > 0) {
            val k = (min(size.width / max(d.w, 1e-9), size.height / max(d.h, 1e-9)) * 0.9).toFloat()
            s = if (k.isFinite() && k > 0) k else 1f
            off = Offset(size.width / 2f, size.height / 2f)
        }
    }
    val paths = remember(d, vm.hidden, pal.dark) { buildPaths(d, vm.hidden, pal) }
    val texts = remember(d) { d.ents.filterIsInstance<Txt>() }
    val snaps = remember(d) { d.snapPts() }
    val tp = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }

    fun onTap(p: Offset) {
        if (vm.tool != Tool.MEASURE) return
        var best = Offset((p.x - off.x) / s, -(p.y - off.y) / s); var bd = 28f; var i = 0
        while (i < snaps.size) {
            val dd = hypot(snaps[i] * s + off.x - p.x, -snaps[i + 1] * s + off.y - p.y)
            if (dd < bd) { bd = dd; best = Offset(snaps[i], snaps[i + 1]) }
            i += 2
        }
        vm.addMeasure(best)
    }

    Canvas(
        Modifier.fillMaxSize().onSizeChanged { size = it }
            .pointerInput(d) {
                detectTransformGestures { c, pan, zoom, _ ->
                    val ns = (s * zoom).coerceIn(1e-5f, 1e8f)
                    off = c - (c - off) * (ns / s) + pan; s = ns
                }
            }
            .pointerInput(d) { detectTapGestures { onTap(it) } }
    ) {
        drawRect(Color(pal.bg))
        withTransform({ translate(off.x, off.y); scale(s, -s, Offset.Zero) }) {
            for ((c, p) in paths) drawPath(p, Color(c), style = Stroke(width = 1.4f / s))
        }
        drawIntoCanvas { cv ->
            val n = cv.nativeCanvas
            for (t in texts) {
                if (t.layer in vm.hidden) continue
                val px = (t.h * s).toFloat(); if (px < 6f || px > 2000f) continue
                val sx = ((t.x - d.ox) * s + off.x).toFloat(); val sy = (-(t.y - d.oy) * s + off.y).toFloat()
                if (sx < -400 || sy < -400 || sx > size.width + 400 || sy > size.height + 400) continue
                tp.textSize = px; tp.color = pal.fix(d.colorOf(t, pal.ink))
                tp.textAlign = when (t.ha) { 1 -> android.graphics.Paint.Align.CENTER; 2 -> android.graphics.Paint.Align.RIGHT; else -> android.graphics.Paint.Align.LEFT }
                n.save(); n.rotate(-t.rot.toFloat(), sx, sy)
                val lines = t.s.split("\n")
                val dy = when (t.va) { 2 -> px * 0.9f; 1 -> px * 0.35f - (lines.size - 1) * px * 0.7f; else -> -(lines.size - 1) * px * 1.4f }
                lines.forEachIndexed { i, ln -> n.drawText(ln, sx, sy + dy + i * px * 1.4f, tp) }
                n.restore()
            }
        }
        val mp = vm.mpts.map { Offset(it.x * s + off.x, -it.y * s + off.y) }
        if (mp.size == 2) drawLine(Color(pal.accent), mp[0], mp[1], strokeWidth = 3f)
        mp.forEach { drawCircle(Color(pal.accent), 10f, it); drawCircle(Color(pal.bg), 4f, it) }
    }
}
