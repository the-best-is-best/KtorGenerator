package io.github.tbib.ktorgeneratorapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.tbib.ktorgeneratorapp.network.KtorApi
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.launch

@Composable
@Preview
fun App() {
//    val image = remember { mutableStateOf<PlatformFile?>(null) }
//    val pick = remember { mutableStateOf(false) }

    val socpe = rememberCoroutineScope()

    fun callApi() {
        socpe.launch {
            val selected = FileKit.openFilePicker(type = FileKitType.Image)

            if (selected != null) {
                println("Created PlatformFile: $selected")
                val bytes = selected.readBytes()


                val multipart = formData {
                    append("file", bytes, Headers.build {
                        append(HttpHeaders.ContentType, "application/octet-stream")
                        append(
                            HttpHeaders.ContentDisposition,
                            "form-data; name=\"file\"; filename=\"${selected.name}\""
                        )
                    })
                }

                KtorApi.ktorApiServices.uploadPhoto(multipart)


                println("Created PartData.FileItem: $multipart")
            }
        }
    }


    MaterialTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = {
                callApi()
            }) {
                Text("Pick image!")
            }

        }
    }
}