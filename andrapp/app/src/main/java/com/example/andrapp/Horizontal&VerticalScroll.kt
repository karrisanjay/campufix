package com.example.myfirstapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class ScrollViewTask : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Column() {
                MainScrollContainer()
            }
        }
    }
}
@Composable
fun MainScrollContainer() {
    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Text("Horizontal Scroll", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(8.dp))
        HorizontalScrollExample()
        Spacer(modifier = Modifier.height(16.dp))
        Text("Simple Vertical Scroll", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            ScrollExample()
        }
        Text("Nested LazyColumn", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            NestedScrollExample()
        }
    }
}
@Composable
fun ScrollExample() {

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {

        for (i in 1..60) {
            Text(
                text = "Item $i",
                fontSize = 22.sp,
                modifier = Modifier.padding(10.dp)
            )
        }

    }
}
@Composable
fun HorizontalScrollExample() {

    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .horizontalScroll(scrollState)
            .padding(36.dp)
    ) {

        for (i in 1..20) {
            Text(
                text = "Item $i  ",
                fontSize = 20.sp,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}
@Composable
fun NestedScrollExample() {

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(46.dp)
    ) {

        Text(
            text = "Top Section",
            fontSize = 24.sp,
            modifier = Modifier.padding(10.dp)
        )

        LazyColumn(
            modifier = Modifier
                .height(300.dp)
        ) {

            items(21) { index ->
                Text(
                    text = "Nested Item $index",
                    fontSize = 20.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }

        }

        Text(
            text = "Bottom Section",
            fontSize = 24.sp,
            modifier = Modifier.padding(10.dp)
        )
        LazyColumn(
            modifier = Modifier
                .height(300.dp)
        ) {

            items(20) { index ->
                Text(
                    text = "Nested Item $index",
                    fontSize = 20.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }

        }

    }
}
@Preview(showBackground = true)
@Composable
fun ScrollPreview() {
    MainScrollContainer()
//    NestedScrollExample()
}
