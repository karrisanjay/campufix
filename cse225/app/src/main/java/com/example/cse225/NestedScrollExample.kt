package com.example.myfirstapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.tooling.preview.Preview

class NestedScrollExample : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NestedScrollScreen()
        }
    }
}

@Composable
fun NestedScrollScreen() {

    var headerHeight by remember { mutableStateOf(200f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {

                val delta = available.y
                val newHeight = headerHeight + delta

                headerHeight = newHeight.coerceIn(80f, 200f)

                return Offset.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight.dp)
                .background(Color.Blue),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Collapsing Header",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge
            )
        }

        LazyColumn {

            val itemsList = (1..30).map { "Item $it" }

            items(itemsList) { item ->

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .background(Color.LightGray)
                ) {

                    Text(
                        text = item,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
@Composable
fun preview(){
    NestedScrollScreen()
}
