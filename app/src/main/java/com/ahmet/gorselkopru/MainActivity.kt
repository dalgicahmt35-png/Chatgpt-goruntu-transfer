package com.ahmet.gorselkopru

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class Mark(
    val tool: String,
    val points: List<Offset>,
    val text: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { VisualBridgeScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisualBridgeScreen() {
    val context = LocalContext.current
    val images = remember { mutableStateListOf<Uri>() }
    val annotations = remember { mutableStateMapOf<String, List<Mark>>() }
    var notes by remember { mutableStateOf("") }
    var project by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var editingUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { picked ->
        if (picked.isEmpty()) {
            Toast.makeText(context, "Görsel seçilmedi.", Toast.LENGTH_SHORT).show()
        } else {
            picked.take(200).forEach { uri ->
                if (!images.contains(uri)) {
                    try {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Exception) {
                        // Some document providers grant temporary access only.
                    }
                    images.add(uri)
                }
            }
            if (picked.size > 200) {
                Toast.makeText(context, "En fazla 200 görsel eklendi.", Toast.LENGTH_LONG).show()
            }
            report = ""
        }
    }

    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraUri != null) {
            images.add(cameraUri!!)
            report = ""
        }
    }

    fun makeReport(): String {
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date())
        return buildString {
            appendLine("GÖRSEL KÖPRÜ – TASARIM VE TEKNİK İNCELEME")
            appendLine("Tarih: $date")
            appendLine("Proje/Uygulama: ${project.ifBlank { "Belirtilmedi" }}")
            appendLine("Ekli görsel sayısı: ${images.size}")
            appendLine()
            appendLine("KULLANICI NOTLARI")
            appendLine(notes.ifBlank { "Henüz açıklama girilmedi." })
            appendLine()
            appendLine("GÖRSEL ÜZERİNDEKİ İŞARETLEMELER")
            var total = 0
            images.forEachIndexed { index, uri ->
                val marks = annotations[uri.toString()].orEmpty()
                if (marks.isNotEmpty()) {
                    appendLine("Görsel ${index + 1}:")
                    marks.forEachIndexed { markIndex, mark ->
                        total++
                        val description = when (mark.tool) {
                            "Daire" -> "Daire içine alınan alan"
                            "Ok" -> "Ok ile gösterilen alan"
                            "Serbest çizim" -> "Serbest çizimle işaretlenen alan"
                            "Açıklama" -> "Not: ${mark.text}"
                            else -> mark.tool
                        }
                        appendLine("  ${markIndex + 1}. $description")
                    }
                }
            }
            if (total == 0) appendLine("İşaretleme eklenmedi.")
            appendLine()
            appendLine("CHATGPT İÇİN İSTEK")
            appendLine("Ekli görselleri ve üzerlerindeki kırmızı işaretlemeleri incele.")
            appendLine("İşaretlenen her bölgeyi, kullanıcı notlarını ve istenen değişiklikleri dikkate al.")
            appendLine("Arayüz düzenlemesi isteniyorsa önce değişiklikleri maddeler halinde açıkla;")
            appendLine("ardından uygulanabilir tasarım önerisi ve gerekiyorsa kod değişikliğini hazırla.")
            appendLine("Önceki proje kararlarını koru; emin olmadığın noktaları açıkça belirt.")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("Görsel Köprü 2.0", fontWeight = FontWeight.SemiBold)
                    Text("Görsel seç • işaretle • ChatGPT'ye aktar", style = MaterialTheme.typography.labelSmall)
                }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = project, onValueChange = { project = it; report = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Proje / uygulama adı") }, singleLine = true
            )

            Text("1. Görseller", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    try {
                        galleryPicker.launch(arrayOf("image/*"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Galeri açılamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Galeriden seç") }
                OutlinedButton(onClick = {
                    val file = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                    cameraUri = uri
                    cameraLauncher.launch(uri)
                }) { Text("Kamera") }
            }
            Text("${images.size} görsel seçildi • En fazla 200 görsel seçebilirsin", style = MaterialTheme.typography.bodySmall)
            if (images.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(images) { index, uri ->
                        Card(
                            modifier = Modifier.width(126.dp),
                            onClick = { editingUri = uri }
                        ) {
                            Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(model = uri, contentDescription = "Görsel ${index + 1}", modifier = Modifier.size(112.dp))
                                Text("Görsel ${index + 1}", style = MaterialTheme.typography.labelMedium)
                                val count = annotations[uri.toString()].orEmpty().size
                                Text(if (count > 0) "$count işaret" else "Düzenlemek için aç", style = MaterialTheme.typography.labelSmall)
                                TextButton(onClick = {
                                    images.remove(uri)
                                    annotations.remove(uri.toString())
                                    report = ""
                                }) { Text("Kaldır") }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { images.clear(); annotations.clear(); report = "" }) {
                    Text("Tüm görselleri temizle")
                }
            }

            Text("2. Genel açıklama", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = notes, onValueChange = { notes = it; report = "" },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("Örn. Bu ekrandaki alt açıklama kaldırılsın...") }
            )

            Button(onClick = { report = makeReport() }, modifier = Modifier.fillMaxWidth()) {
                Text("İşaretlemeleri ve raporu hazırla")
            }

            if (report.isNotBlank()) {
                Text("3. ChatGPT'ye aktar", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = report, onValueChange = { report = it }, modifier = Modifier.fillMaxWidth(), minLines = 8)
                OutlinedButton(onClick = {
                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("Görsel Köprü raporu", report))
                    Toast.makeText(context, "Rapor kopyalandı", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Raporu kopyala") }

                Button(onClick = {
                    try {
                        val outgoing = ArrayList<Uri>()
                        images.forEachIndexed { index, uri ->
                            val marks = annotations[uri.toString()].orEmpty()
                            val exported = if (marks.isNotEmpty()) renderAnnotatedImage(context, uri, marks, index) else uri
                            outgoing.add(exported)
                        }
                        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "image/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, outgoing)
                            putExtra(Intent.EXTRA_TEXT, report)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            if (outgoing.isNotEmpty()) {
                                val clip = ClipData.newUri(context.contentResolver, "Görsel Köprü", outgoing.first())
                                outgoing.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                                clipData = clip
                            }
                        }
                        context.startActivity(Intent.createChooser(send, "İşaretli görselleri ve raporu paylaş"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Paylaşım hazırlanamadı: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Görselleri ve raporu paylaş") }
            }

            Text(
                "İşaretleme araçları: daire, ok, serbest çizim ve bölgeye özel yazılı not. İşaretler görselin üzerine işlenerek dışa aktarılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    editingUri?.let { uri ->
        AnnotationEditor(
            uri = uri,
            initialMarks = annotations[uri.toString()].orEmpty(),
            onDismiss = { editingUri = null },
            onSave = { marks ->
                annotations[uri.toString()] = marks
                report = ""
                editingUri = null
            }
        )
    }
}

@Composable
private fun AnnotationEditor(
    uri: Uri,
    initialMarks: List<Mark>,
    onDismiss: () -> Unit,
    onSave: (List<Mark>) -> Unit
) {
    var marks by remember(uri) { mutableStateOf(initialMarks) }
    var tool by remember { mutableStateOf("Daire") }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var draftPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var textDialog by remember { mutableStateOf(false) }
    var textValue by remember { mutableStateOf("") }
    var textPoint by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Görseli işaretle", style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = { onSave(marks) }) { Text("Kaydet") }
                        TextButton(onClick = onDismiss) { Text("Kapat") }
                    }
                }
                Text("Aracı seç, görsel üzerinde parmağınla çiz veya dokun.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Daire", "Ok", "Serbest çizim", "Açıklama").forEach { item ->
                        FilterChip(selected = tool == item, onClick = { tool = item }, label = { Text(item) })
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF202124), RoundedCornerShape(10.dp))) {
                    AsyncImage(model = uri, contentDescription = "Düzenlenen görsel", modifier = Modifier.fillMaxSize())
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(tool) {
                            if (tool == "Açıklama") {
                                detectTapGestures { point ->
                                    textPoint = Offset(point.x / size.width, point.y / size.height)
                                    textValue = ""
                                    textDialog = true
                                }
                            } else {
                                detectDragGestures(
                                    onDragStart = { point ->
                                        val normalized = Offset(point.x / size.width, point.y / size.height)
                                        dragStart = normalized
                                        draftPoints = listOf(normalized)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val normalized = Offset(
                                            (change.position.x / size.width).coerceIn(0f, 1f),
                                            (change.position.y / size.height).coerceIn(0f, 1f)
                                        )
                                        if (tool == "Serbest çizim") draftPoints = draftPoints + normalized
                                        else draftPoints = listOfNotNull(dragStart, normalized)
                                    },
                                    onDragEnd = {
                                        if (draftPoints.size >= 2) marks = marks + Mark(tool, draftPoints)
                                        dragStart = null
                                        draftPoints = emptyList()
                                    }
                                )
                            }
                        }
                    ) {
                        (marks + if (draftPoints.isNotEmpty()) listOf(Mark(tool, draftPoints)) else emptyList()).forEach { mark ->
                            drawMark(mark)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { if (marks.isNotEmpty()) marks = marks.dropLast(1) }, modifier = Modifier.weight(1f)) {
                        Text("Son işareti geri al")
                    }
                    OutlinedButton(onClick = { marks = emptyList(); draftPoints = emptyList() }, modifier = Modifier.weight(1f)) {
                        Text("Temizle")
                    }
                }
            }
        }
    }

    if (textDialog) {
        AlertDialog(
            onDismissRequest = { textDialog = false },
            title = { Text("Bu bölge için talimat") },
            text = {
                OutlinedTextField(
                    value = textValue, onValueChange = { textValue = it },
                    label = { Text("Örn. Bu butonu daire yap") }, minLines = 2
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (textValue.isNotBlank()) marks = marks + Mark("Açıklama", listOf(textPoint), textValue.trim())
                    textDialog = false
                }) { Text("Ekle") }
            },
            dismissButton = { TextButton(onClick = { textDialog = false }) { Text("Vazgeç") } }
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMark(mark: Mark) {
    if (mark.points.isEmpty()) return
    val red = Color(0xFFFF3030)
    val pts = mark.points.map { Offset(it.x * size.width, it.y * size.height) }
    when (mark.tool) {
        "Daire" -> if (pts.size >= 2) {
            val a = pts.first()
            val b = pts.last()
            drawOval(
                color = red,
                topLeft = Offset(minOf(a.x, b.x), minOf(a.y, b.y)),
                size = Size(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y)),
                style = Stroke(width = 5.dp.toPx())
            )
        }
        "Ok" -> if (pts.size >= 2) {
            val a = pts.first()
            val b = pts.last()
            drawLine(red, a, b, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            val angle = atan2(b.y - a.y, b.x - a.x)
            val length = 24.dp.toPx()
            val left = Offset(b.x - length * cos(angle - 0.55f), b.y - length * sin(angle - 0.55f))
            val right = Offset(b.x - length * cos(angle + 0.55f), b.y - length * sin(angle + 0.55f))
            drawLine(red, b, left, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(red, b, right, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        }
        "Serbest çizim" -> if (pts.size >= 2) {
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, red, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
        }
        "Açıklama" -> {
            drawCircle(red, radius = 9.dp.toPx(), center = pts.first())
            drawContext.canvas.nativeCanvas.drawText(
                mark.text,
                pts.first().x + 12.dp.toPx(),
                pts.first().y - 12.dp.toPx(),
                Paint().apply { color = android.graphics.Color.RED; textSize = 16.sp.toPx(); isFakeBoldText = true }
            )
        }
    }
}

private fun renderAnnotatedImage(context: android.content.Context, uri: Uri, marks: List<Mark>, index: Int): Uri {
    val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        ?: throw IllegalStateException("Görsel okunamadı")
    val canvas = android.graphics.Canvas(bitmap)
    val scale = bitmap.width.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.RED
        style = Paint.Style.STROKE
        strokeWidth = (scale / 360f * 4.5f).coerceAtLeast(4f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    marks.forEach { mark ->
        val points = mark.points.map { Offset(it.x * bitmap.width, it.y * bitmap.height) }
        if (points.isEmpty()) return@forEach
        when (mark.tool) {
            "Daire" -> if (points.size >= 2) {
                val a = points.first(); val b = points.last()
                canvas.drawOval(RectF(minOf(a.x,b.x), minOf(a.y,b.y), maxOf(a.x,b.x), maxOf(a.y,b.y)), paint)
            }
            "Ok" -> if (points.size >= 2) {
                val a = points.first(); val b = points.last()
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
                val angle = atan2(b.y-a.y, b.x-a.x)
                val len = (scale / 360f * 22f).coerceAtLeast(18f)
                canvas.drawLine(b.x, b.y, b.x-len*cos(angle-0.55f), b.y-len*sin(angle-0.55f), paint)
                canvas.drawLine(b.x, b.y, b.x-len*cos(angle+0.55f), b.y-len*sin(angle+0.55f), paint)
            }
            "Serbest çizim" -> if (points.size >= 2) {
                val path = android.graphics.Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                canvas.drawPath(path, paint)
            }
            "Açıklama" -> {
                val p = points.first()
                canvas.drawCircle(p.x, p.y, (scale / 360f * 7f).coerceAtLeast(6f), paint)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.RED
                    textSize = (scale / 360f * 17f).coerceAtLeast(15f)
                    style = Paint.Style.FILL
                    isFakeBoldText = true
                }
                canvas.drawText(mark.text.take(100), p.x + 12f, p.y - 12f, textPaint)
            }
        }
    }
    val outDir = File(context.cacheDir, "annotated").apply { mkdirs() }
    val outFile = File(outDir, "gorsel_${index + 1}_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) }
    bitmap.recycle()
    return FileProvider.getUriForFile(context, "${context.packageName}.provider", outFile)
}
