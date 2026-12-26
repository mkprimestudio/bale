package app.bale.ui

import android.content.ContentValues
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bale.ZipKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BaleState(
    val unzipMode: Boolean = false,
    val picked: List<Pair<String, Long>> = emptyList(),
    val archiveName: String = "archive.zip",
    val entries: List<ZipKit.Entry> = emptyList(),
    val archiveLabel: String? = null,
    val message: String? = null,
    val error: String? = null
)

@Composable
fun BaleApp(accent: Color) {
    var state by remember { mutableStateOf(BaleState()) }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var archiveUri by remember { mutableStateOf<Uri?>(null) }
    var archiveBytes by remember { mutableStateOf<ByteArray?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val filesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val listed = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val name = queryName(context, uri) ?: (uri.lastPathSegment ?: "file")
                    val size = context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
                    name to size
                }
            }
            pickedUris = uris
            state = state.copy(picked = listed, message = null, error = null)
        }
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    val name = queryName(context, uri) ?: "archive.zip"
                    Triple(name, bytes, ZipKit.list(bytes))
                }
            }
            loaded.fold(
                onSuccess = { (name, bytes, entries) ->
                    archiveUri = uri
                    archiveBytes = bytes
                    state = state.copy(archiveLabel = name, entries = entries, message = null, error = null)
                },
                onFailure = { state = state.copy(error = "That file is not a ZIP this app can read.") }
            )
        }
    }
    val zipSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val names = mutableListOf<String>()
                    val contents = mutableListOf<ByteArray>()
                    pickedUris.forEach { uri ->
                        val name = queryName(context, uri) ?: (uri.lastPathSegment ?: "file")
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                        names.add(name)
                        contents.add(bytes)
                    }
                    val archive = ZipKit.create(names, contents, 6)
                    context.contentResolver.openOutputStream(target)?.use { it.write(archive) }
                    "${names.size} files · ${ZipKit.humanSize(archive.size.toLong())}"
                }
            }
            state = result.fold(
                onSuccess = { summary -> state.copy(message = "Created $summary") },
                onFailure = { state.copy(error = "Could not create the archive.") }
            )
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val bytes = archiveBytes
        if (tree == null || bytes == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val files = ZipKit.extract(bytes)
                    var written = 0
                    files.forEach { (name, data) ->
                        val parts = name.split("/")
                        var parent = DocumentsContract.getTreeDocumentId(tree)
                        var parentUri = DocumentsContract.buildDocumentUriUsingTree(tree, parent)
                        for (i in 0 until parts.size - 1) {
                            val created = DocumentsContract.createDocument(context.contentResolver, parentUri,
                                DocumentsContract.Document.MIME_TYPE_DIR, parts[i])
                            if (created != null) {
                                parentUri = created
                                parent = DocumentsContract.getDocumentId(created)
                            }
                        }
                        val doc = DocumentsContract.createDocument(context.contentResolver, parentUri, mimeOf(parts.last()), parts.last())
                        if (doc != null) {
                            context.contentResolver.openOutputStream(doc)?.use { it.write(data) }
                            written++
                        }
                    }
                    written
                }
            }
            state = result.fold(
                onSuccess = { count -> state.copy(message = "Extracted $count files into the folder you picked.") },
                onFailure = { state.copy(error = "Could not extract into that folder.") }
            )
        }
    }

    BaleScreen(
        state = state,
        accent = accent,
        onMode = { unzip -> state = state.copy(unzipMode = unzip, message = null, error = null) },
        onPickFiles = { filesPicker.launch(arrayOf("*/*")) },
        onPickArchive = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
        onName = { name -> state = state.copy(archiveName = name) },
        onCreate = { zipSaver.launch(if (state.archiveName.endsWith(".zip")) state.archiveName else state.archiveName + ".zip") },
        onExtract = { folderPicker.launch(null) }
    )
}

private fun queryName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    }
}.getOrNull()

private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "pdf" -> "application/pdf"
    "txt", "md" -> "text/plain"
    "json" -> "application/json"
    else -> "application/octet-stream"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BaleScreen(
    state: BaleState,
    accent: Color,
    onMode: (Boolean) -> Unit,
    onPickFiles: () -> Unit,
    onPickArchive: () -> Unit,
    onName: (String) -> Unit,
    onCreate: () -> Unit,
    onExtract: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(12.dp))
            Text("Bale", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(6.dp))
        Text("Zip files together, or open one up.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))

        FamilyCard {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FamilyChip(text = "Zip files", selected = !state.unzipMode, onClick = { onMode(false) })
                FamilyChip(text = "Unzip", selected = state.unzipMode, onClick = { onMode(true) })
            }
        }

        Spacer(Modifier.height(14.dp))
        if (!state.unzipMode) {
            FamilyCard(accentBar = accent) {
                SectionLabel("Files to zip")
                Spacer(Modifier.height(10.dp))
                if (state.picked.isEmpty()) {
                    Text("Pick the files you want in the archive. They are read on the device and nothing is uploaded.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    FamilyButton("Choose files", onPickFiles)
                } else {
                    state.picked.forEach { (name, size) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(ZipKit.humanSize(size), style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FamilyButtonQuiet("Change files", onPickFiles)
                }
            }
            if (state.picked.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                FamilyCard {
                    SectionLabel("Archive name")
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        BasicTextField(
                            value = state.archiveName,
                            onValueChange = onName,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FamilyButton("Create the ZIP", onCreate, Modifier.fillMaxWidth())
            }
        } else {
            FamilyCard(accentBar = accent) {
                SectionLabel("The archive")
                Spacer(Modifier.height(10.dp))
                if (state.entries.isEmpty()) {
                    Text("Pick a .zip and Bale shows what is inside before anything is written.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    FamilyButton("Choose a ZIP", onPickArchive)
                } else {
                    Text(state.archiveLabel ?: "archive.zip", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text("${state.entries.count { !it.directory }} files · ${ZipKit.humanSize(state.entries.sumOf { it.size })}",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    state.entries.take(8).forEach { entry ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (entry.directory) entry.name else entry.name.substringAfterLast('/'),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(if (entry.directory) "folder" else ZipKit.humanSize(entry.size),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (state.entries.size > 8) {
                        Text("+ ${state.entries.size - 8} more", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    FamilyButtonQuiet("Change archive", onPickArchive)
                }
            }
            if (state.entries.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                FamilyButton("Extract to a folder", onExtract, Modifier.fillMaxWidth())
            }
        }

        if (state.message != null) {
            Spacer(Modifier.height(12.dp))
            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            Text(state.error, style = MaterialTheme.typography.bodyMedium, color = accent)
        }
        Spacer(Modifier.height(18.dp))
        Text("No internet permission. No account. Your files stay on the phone.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
    }
}
