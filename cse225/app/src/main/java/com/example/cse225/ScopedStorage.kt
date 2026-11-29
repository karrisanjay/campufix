package com.example.myfirstapplication

import android.content.ContentValues
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

class ScopedStorage: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScopedStorageScreen()
        }
    }
}

@Composable
@Preview(showBackground = true)
fun ScopedStorageScreen() {

    val context = LocalContext.current
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Scoped Storage Demo",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Enter text to save") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                saveFileToDownloads(context, text)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save to Downloads")
        }
    }
}


// FUNCTION: SAVE FILE USING SCOPED STORAGE


fun saveFileToDownloads(context: android.content.Context, content: String) {

    val fileName = "my_file_${System.currentTimeMillis()}.txt"

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
    }

    val resolver = context.contentResolver

    val uri = resolver.insert(
        MediaStore.Files.getContentUri("external"),
        contentValues
    )

    uri?.let {
        resolver.openOutputStream(it)?.use { outputStream ->
            outputStream.write(content.toByteArray())
        }

        Toast.makeText(context, "File saved to Downloads!", Toast.LENGTH_LONG).show()
    } ?: run {
        Toast.makeText(context, "Error saving file", Toast.LENGTH_SHORT).show()
    }
}
