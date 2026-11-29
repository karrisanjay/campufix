package com.example.cse226

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ----------------------------------------------------
// CUSTOM REMOVE ICON VECTOR
// ----------------------------------------------------

val RemoveIcon: ImageVector = ImageVector.Builder(
    name = "Remove",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(19f, 13f)
        horizontalLineTo(5f)
        verticalLineTo(11f)
        horizontalLineTo(19f)
        close()
    }
}.build()

// ----------------------------------------------------
// DATA CLASS
// ----------------------------------------------------

data class Product(
    val id: Int,
    val name: String,
    val price: Double,
    val quantity: Int = 0
)

// ----------------------------------------------------
// VIEW MODEL
// ----------------------------------------------------

class CheckoutViewModel : ViewModel() {

    private val _products = MutableStateFlow(
        listOf(
            Product(1, "Smartphone", 699.99),
            Product(2, "Laptop", 1299.99),
            Product(3, "Headphones", 199.99),
            Product(4, "Smartwatch", 249.99),
            Product(5, "Tablet", 499.99)
        )
    )

    val products: StateFlow<List<Product>> = _products.asStateFlow()

    fun incrementQuantity(productId: Int) {
        _products.update { list ->
            list.map { product ->
                if (product.id == productId) {
                    product.copy(quantity = product.quantity + 1)
                } else {
                    product
                }
            }
        }
    }

    fun decrementQuantity(productId: Int) {
        _products.update { list ->
            list.map { product ->
                if (product.id == productId && product.quantity > 0) {
                    product.copy(quantity = product.quantity - 1)
                } else {
                    product
                }
            }
        }
    }

    fun calculateTotal(products: List<Product>): Double {
        return products.sumOf {
            it.price * it.quantity
        }
    }

    fun totalItems(products: List<Product>): Int {
        return products.sumOf {
            it.quantity
        }
    }
}

// ----------------------------------------------------
// CHECKOUT SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: CheckoutViewModel = viewModel()
) {

    val products by viewModel.products.collectAsState()

    val total = viewModel.calculateTotal(products)
    val totalItems = viewModel.totalItems(products)

    Scaffold(

        // ---------------- TOP BAR ----------------

        topBar = {

            CenterAlignedTopAppBar(

                title = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = "Product Checkout",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "$totalItems items in cart",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },

                navigationIcon = {

                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {

                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },

        // ---------------- BOTTOM BAR ----------------

        bottomBar = {

            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 12.dp
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {

                    // Items + Total

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column {

                            Text(
                                text = "Total amount",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "$${"%.2f".format(total)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "$totalItems items",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Checkout Button

                    Button(
                        onClick = {
                            // Handle checkout
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        enabled = totalItems > 0
                    ) {

                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null
                        )

                        Spacer(
                            modifier = Modifier.width(8.dp)
                        )

                        Text(
                            text = "Proceed to Checkout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

    ) { innerPadding ->

        LazyColumn(

            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),

            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 12.dp
            ),

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Header

            item {

                Column(
                    modifier = Modifier.padding(
                        bottom = 4.dp
                    )
                ) {

                    Text(
                        text = "Choose your products",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )

                    Text(
                        text = "Select the quantity you want to purchase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Products

            items(
                products,
                key = { it.id }
            ) { product ->

                ProductItem(

                    product = product,

                    onIncrement = {
                        viewModel.incrementQuantity(
                            product.id
                        )
                    },

                    onDecrement = {
                        viewModel.decrementQuantity(
                            product.id
                        )
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// PRODUCT ITEM
// ----------------------------------------------------

@Composable
fun ProductItem(
    product: Product,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {

    Card(

        modifier = Modifier
            .fillMaxWidth(),

        shape = RoundedCornerShape(20.dp),

        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainerLow
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Row(

            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            // ---------------- PRODUCT ICON ----------------

            ProductIcon(
                productName = product.name
            )

            Spacer(
                modifier = Modifier.width(14.dp)
            )

            // ---------------- PRODUCT INFO ----------------

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text = "$${"%.2f".format(product.price)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                if (product.quantity > 0) {

                    Spacer(
                        modifier = Modifier.height(3.dp)
                    )

                    Text(
                        text = "Subtotal: $${"%.2f".format(
                            product.price * product.quantity
                        )}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(8.dp)
            )

            // ---------------- QUANTITY CONTROL ----------------

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                    .padding(4.dp),

                verticalAlignment = Alignment.CenterVertically
            ) {

                // Minus button

                FilledIconButton(

                    onClick = onDecrement,

                    enabled = product.quantity > 0,

                    modifier = Modifier.size(34.dp),

                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor =
                            MaterialTheme.colorScheme.surface,
                        disabledContainerColor =
                            MaterialTheme.colorScheme.surface
                    )
                ) {

                    Icon(
                        imageVector = RemoveIcon,
                        contentDescription = "Decrease quantity",
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Quantity

                Text(
                    text = product.quantity.toString(),

                    modifier = Modifier
                        .widthIn(min = 32.dp)
                        .padding(horizontal = 4.dp),

                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,

                    style = MaterialTheme.typography.titleMedium,

                    fontWeight = FontWeight.Bold
                )

                // Plus button

                FilledIconButton(

                    onClick = onIncrement,

                    modifier = Modifier.size(34.dp),

                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor =
                            MaterialTheme.colorScheme.primary,
                        contentColor =
                            MaterialTheme.colorScheme.onPrimary
                    )
                ) {

                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase quantity",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// PRODUCT ICON
// ----------------------------------------------------

@Composable
fun ProductIcon(
    productName: String
) {

    val firstLetter = productName.first().uppercase()

    Box(

        modifier = Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                MaterialTheme.colorScheme.primaryContainer
            ),

        contentAlignment = Alignment.Center
    ) {

        Text(
            text = firstLetter,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}