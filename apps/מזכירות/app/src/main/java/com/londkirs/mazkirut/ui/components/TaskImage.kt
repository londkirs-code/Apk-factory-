package com.londkirs.mazkirut.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** Photos attached to tasks live in app storage, scaled down to at most 1600 px. */
object TaskImages {
    fun dir(context: Context) = File(context.filesDir, "images").apply { mkdirs() }

    fun importFrom(context: Context, uri: Uri): String? = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > 1600) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: null
        bitmap?.let { b ->
            val file = File(dir(context), UUID.randomUUID().toString() + ".jpg")
            file.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            file.absolutePath
        }
    } catch (e: Exception) {
        null
    }

    fun load(path: String?, maxSize: Int = 1200): Bitmap? = path?.let {
        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(it, opts)
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > maxSize) sample *= 2
            BitmapFactory.decodeFile(it, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            null
        }
    }

    fun delete(path: String?) { path?.let { runCatching { File(it).delete() } } }
}

/** Editor block: the photo (tap to enlarge), and buttons to take or pick one. */
@Composable
fun TaskImageEditor(path: String?, onChange: (String?) -> Unit) {
    val context = LocalContext.current
    var big by remember { mutableStateOf(false) }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { TaskImages.importFrom(context, it) }?.let { TaskImages.delete(path); onChange(it) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = cameraFile
        if (ok && f != null) {
            TaskImages.importFrom(context, Uri.fromFile(f))?.let { TaskImages.delete(path); onChange(it) }
        }
        f?.delete()
    }
    val bitmap = remember(path) { TaskImages.load(path, 900) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bitmap?.let { b ->
            Image(
                b.asImageBitmap(), contentDescription = "התמונה של המשימה. הקשה להגדלה",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp).clickable { big = true },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val f = File(context.cacheDir, "camera").apply { mkdirs() }.let { File(it, "shot.jpg") }
                cameraFile = f
                camera.launch(FileProvider.getUriForFile(context, context.packageName + ".files", f))
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("📷 לצלם") }
            OutlinedButton(onClick = {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("🖼 מהטלפון") }
            if (path != null) TextButton(onClick = { TaskImages.delete(path); onChange(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("להסיר תמונה", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (big && bitmap != null) {
        AlertDialog(
            onDismissRequest = { big = false },
            text = { Image(TaskImages.load(path, 2000)?.asImageBitmap() ?: bitmap.asImageBitmap(), contentDescription = "התמונה של המשימה", modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { big = false }) { Text("סגירה") } },
        )
    }
}
