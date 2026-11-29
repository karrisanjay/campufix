package com.example.andrapp



import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PersistableBundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class CameraPermission: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent{
            CameraPermissionScreen()
        }
    }
}
@Composable
@Preview(showBackground = true)
fun CameraPermissionScreen(){
    val context= LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            )==PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher= rememberLauncherForActivityResult(
        contract= ActivityResultContracts.RequestPermission()){
            isGranted->hasPermission = isGranted
        }
    Column(
        modifier=Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text="Camera Permission")
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = {
            launcher.launch(Manifest.permission.CAMERA)
        }) {
            Text("Request Permission")
        }
        Spacer(modifier = Modifier.height(20.dp))
        if(hasPermission){
            Text("Permission Granted")
        }else{
            Text("Permission Denied")
        }
    }
}

