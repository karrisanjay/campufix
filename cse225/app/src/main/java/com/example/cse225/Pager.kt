package com.example.cse225
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

class Pager : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PagerScreen()
        }
    }
}

@Composable
@Preview(showBackground = true)
fun PagerScreen() {

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // HORIZONTAL PAGER

        Text(
            text = "Horizontal Pager",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )

        val horizontalPagerState = rememberPagerState(
            pageCount = { 5 }
        )

        HorizontalPager(
            state = horizontalPagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        ) { page ->

            val colors = listOf(
                Color(0xFFEF5350),
                Color(0xFF42A5F5),
                Color(0xFF66BB6A),
                Color(0xFFFFCA28),
                Color(0xFFAB47BC)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors[page]),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "Horizontal Page ${page + 1}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))


        // 🔹 VERTICAL PAGER

        Text(
            text = "Vertical Pager",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )

        val verticalPagerState = rememberPagerState(
            pageCount = { 5 }
        )

        VerticalPager(
            state = verticalPagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        ) { page ->

            val colors = listOf(
                Color(0xFF26A69A),
                Color(0xFFFF7043),
                Color(0xFF5C6BC0),
                Color(0xFF8D6E63),
                Color(0xFF78909C)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors[page]),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "Vertical Page ${page + 1}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }
        }
    }
}
