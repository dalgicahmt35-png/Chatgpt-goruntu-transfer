package com.ahmet.gorselkopru

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var notes by remember { mutableStateOf("") }
    var project by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { picked ->
        picked.forEach { if (!images.contains(it)) images.add(it) }
        report = ""
    }

    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraUri != null) {
            images.add(cameraUri!!)
            report = ""
        }
    }

    fun makeReport(): String {
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date())
        return buildString {
            appendLine("GÖRSEL KÖPRÜ – TEKNİK İNCELEME RAPORU")
            appendLine("Tarih: $date")
            appendLine("Proje/Uygulama: ${project.ifBlank { "Belirtilmedi" }}")
            appendLine("Ekli görsel sayısı: ${images.size}")
            appendLine()
            appendLine("KULLANICI NOTLARI")
            appendLine(notes.ifBlank { "Henüz açıklama girilmedi." })
            appendLine()
            appendLine("CHATGPT İÇİN İSTEK")
            appendLine("Eklediğim görselleri dikkatlice incele. Ekran görüntülerindeki hata mesajlarını,")
            appendLine("kodları, arayüz sorunlarını ve önemli ayrıntıları tespit et.")
            appendLine("Önceki proje kararlarını koru; emin olmadığın noktaları açıkça belirt.")
            appendLine("Bana Türkçe, adım adım ve uygulanabilir çözüm öner.")
            appendLine("Görsel sayısı: ${images.size}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("Görsel Köprü")
                    Text("Fotoğrafları ve teknik notları ChatGPT'ye aktar", style = MaterialTheme.typography.labelSmall)
                }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("1. Proje bilgisi", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = project, onValueChange = { project = it; report = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Proje / uygulama adı") }, singleLine = true
            )

            Text("2. Görsel ekle", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Galeriden seç") }
                OutlinedButton(onClick = {
                    val file = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                    cameraUri = uri
                    cameraLauncher.launch(uri)
                }) { Text("Kamera") }
            }

            Text("${images.size} görsel seçildi")
            if (images.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(images) { index, uri ->
                        Column {
                            AsyncImage(model = uri, contentDescription = "Seçilen görsel ${index + 1}", modifier = Modifier.size(112.dp))
                            TextButton(onClick = { images.remove(uri); report = "" }) { Text("Kaldır") }
                        }
                    }
                }
                OutlinedButton(onClick = { images.clear(); report = "" }) { Text("Tüm görselleri temizle") }
            }

            Text("3. Açıklama ve hata notları", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = notes, onValueChange = { notes = it; report = "" },
                modifier = Modifier.fillMaxWidth(), minLines = 4,
                label = { Text("Örneğin: Bu ekranda mikrofon çalışmıyor...") }
            )

            Button(onClick = { report = makeReport() }, modifier = Modifier.fillMaxWidth()) {
                Text("Teknik rapor oluştur")
            }

            if (report.isNotBlank()) {
                Text("4. Aktarım", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = report, onValueChange = { report = it },
                    modifier = Modifier.fillMaxWidth(), minLines = 8,
                    label = { Text("ChatGPT'ye gönderilecek rapor") }
                )
                Button(onClick = {
                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Görsel Köprü raporu", report))
                    Toast.makeText(context, "Rapor kopyalandı", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Raporu kopyala") }

                Button(onClick = {
                    if (images.isEmpty()) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(send, "Raporu paylaş"))
                    } else {
                        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "image/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(images))
                            putExtra(Intent.EXTRA_TEXT, report)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            val clip = ClipData.newUri(context.contentResolver, "Görsel Köprü görselleri", images.first())
                            images.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                            clipData = clip
                        }
                        context.startActivity(Intent.createChooser(send, "Görselleri ve raporu paylaş"))
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Fotoğrafları ve raporu paylaş") }
            }

            Text(
                "Not: Bu sürüm görselleri otomatik analiz etmez. Görselleri ve hazırlanan teknik isteği paylaşarak ChatGPT'de inceletebilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
