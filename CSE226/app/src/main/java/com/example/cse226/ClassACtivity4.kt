package com.example.cse226

import androidx.compose.ui.tooling.preview.Preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

// 1. Data Models
data class FoodItem(
    val id: Int,
    val title: String,
    val rating: Double,
    val price: String,
    val description: String,
    val reviews: List<String>
)

val foodList = listOf(
    FoodItem(1, "Classic Burger", 4.5, "$12.99", "A juicy beef patty with fresh lettuce, tomato, and our secret sauce.", listOf("Best burger in town!", "Very juicy!")),
    FoodItem(2, "Pepperoni Pizza", 4.8, "$15.50", "Wood-fired pizza topped with spicy pepperoni and mozzarella.", listOf("Authentic taste.", "Crust is perfect.")),
    FoodItem(3, "Garden Salad", 4.2, "$9.00", "Fresh organic greens with balsamic vinaigrette.", listOf("Very fresh.", "Healthy and filling.")),
    FoodItem(4, "Sushi Platter", 4.9, "$22.00", "Premium selection of nigiri and maki rolls.", listOf("Incredible quality.", "Must try!"))
)

// 2. Navigation Setup
@Composable
fun FoodApp() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "foodList") {
        composable("foodList") {
            FoodListScreen(onFoodClick = { foodId ->
                navController.navigate("foodDetail/$foodId")
            })
        }
        composable(
            route = "foodDetail/{foodId}",
            arguments = listOf(navArgument("foodId") { type = NavType.IntType })
        ) { backStackEntry ->
            val foodId = backStackEntry.arguments?.getInt("foodId")
            val food = foodList.find { it.id == foodId }
            food?.let {
                FoodDetailScreen(it, onOrderClick = {
                    navController.navigate("orderStatus")
                }, onBack = { navController.popBackStack() })
            }
        }
        composable("orderStatus") {
            OrderStatusScreen(onCancelClick = {
                navController.popBackStack("foodList", inclusive = false)
            })
        }
    }
}

// 3. Screen 1: Food Listing
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodListScreen(onFoodClick: (Int) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Available Food") }) }
    ) { padding ->
        LazyColumn(modifier = Modifier
            .padding(padding)
            .padding(16.dp)) {
            items(foodList) { food ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { onFoodClick(food.id) },
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Placeholder for Food Image
                        Icon(
                            imageVector = Icons.Default.Fastfood,
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(food.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                                Text(" ${food.rating}  •  ${food.price}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. Screen 2: Food Ordering Page
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(food: FoodItem, onOrderClick: () -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(food.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Large Image Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .padding(bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(100.dp), tint = Color.LightGray)
            }

            Text("Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(food.description, style = MaterialTheme.typography.bodyLarge)

            Spacer(modifier = Modifier.height(24.dp))

            Text("Reviews", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            food.reviews.forEach { review ->
                Text("• $review", modifier = Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onOrderClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Order Now - ${food.price}", fontSize = 18.sp)
            }
        }
    }
}

// 5. Screen 3: Order Status
@Composable
fun OrderStatusScreen(onCancelClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(100.dp), tint = Color(0xFF4CAF50))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Order Successful!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Your food is on the way.", color = Color.Gray)

        Spacer(modifier = Modifier.height(48.dp))

        OutlinedButton(onClick = onCancelClick) {
            Text("Cancel Order", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FoodAppPreview() {
    FoodApp()
}
