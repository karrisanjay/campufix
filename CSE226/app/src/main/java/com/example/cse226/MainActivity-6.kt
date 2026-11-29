package com.example.u1bottomsheet
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
// Compose Layouts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
// Material 3 Components
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity6 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Makes app draw behind status bar
        enableEdgeToEdge()
        setContent {
            // Calling our composable screen
            PlaceScreen()
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview(showBackground = true)
fun PlaceScreen() {
    // Controls the state (Expanded / Hidden) of Modal Bottom Sheet
    val sheetState = rememberModalBottomSheetState()
    // Boolean variable to decide whether Bottom Sheet should appear
    var showBottomSheet by remember {
        mutableStateOf(false)
    }
    Scaffold(
        // Top App Bar
        topBar = {
            TopAppBar(
                title = {
                    Text("LPU Place Finder")
                }
            )
        }

    ) { padding ->

        // Main container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)

                // Background Gradient
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE3F2FD),
                            Color.White
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Card containing the place image
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),

                    shape = RoundedCornerShape(20.dp),

                    elevation = CardDefaults.cardElevation(8.dp)
                ) {

                    Image(
                        imageVector =  Icons.Default.AccountCircle,
                        contentDescription = "LPU Image",

                        modifier = Modifier.fillMaxSize(),

                        contentScale = ContentScale.Crop
                    )

                }

                Spacer(modifier = Modifier.height(25.dp))

                // Heading
                Text(
                    text = "Explore Nearby Places",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sub Heading
                Text(
                    text = "Tap below to view place details",
                    color = Color.Gray,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(25.dp))

                // Button to open Bottom Sheet
                Button(
                    onClick = {

                        // Make Bottom Sheet visible
                        showBottomSheet = true

                    }
                ) {

                    Text("Show Place Details")

                }

            }

            // Bottom Sheet appears only if this condition becomes true
            if (showBottomSheet) {

                ModalBottomSheet(

                    // Executed when user taps outside
                    // or swipes down the Bottom Sheet
                    onDismissRequest = {

                        // Hide Bottom Sheet
                        showBottomSheet = false

                    },

                    // Bottom Sheet State
                    sheetState = sheetState

                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {

                        // Place Name
                        Text(
                            text = "📍 Lovely Professional University",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Rating
                        Text(
                            text = "⭐ Rating : 4.4 (25K Reviews)",
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Location
                        Text(
                            text = "📍Phagwara, Punjab",
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(25.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),

                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {

                            Button(onClick = { }) {

                                Text("Directions")

                            }

                            Button(onClick = { }) {

                                Text("Call")

                            }

                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }

                }
            }
        }
    }
}