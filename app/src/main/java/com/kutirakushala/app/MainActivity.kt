package com.kutirakushala.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import java.util.UUID

data class Product(
    val id: String = UUID.randomUUID().toString(),
    val productName: String,
    val description: String,
    val price: String
)

data class Capacity(
    val availableUnits: Int = 0,
    val status: Boolean = false
)

data class Business(
    val id: String = UUID.randomUUID().toString(),
    val businessName: String,
    val ownerName: String,
    val category: String,
    val location: String,
    val contact: String,
    val capacity: Capacity = Capacity(),
    val products: List<Product> = emptyList()
)

class KutiraViewModel : ViewModel() {
    var businesses by mutableStateOf(
        listOf(
            Business(
                businessName = "Lakshmi Foods",
                ownerName = "Lakshmi",
                category = "Food",
                location = "Mysuru",
                contact = "9876543210",
                capacity = Capacity(200, true),
                products = listOf(
                    Product(productName = "Papad", description = "Handmade papad", price = "Rs 90/kg")
                )
            )
        )
    )
    var query by mutableStateOf("")
    var categoryFilter by mutableStateOf("")
    var locationFilter by mutableStateOf("")

    fun filteredBusinesses(): List<Business> =
        businesses.filter { b ->
            (query.isBlank() || b.businessName.contains(query, true) || b.products.any { it.productName.contains(query, true) }) &&
                (categoryFilter.isBlank() || b.category.contains(categoryFilter, true)) &&
                (locationFilter.isBlank() || b.location.contains(locationFilter, true))
        }

    fun addBusiness(b: Business) {
        businesses = businesses + b
    }

    fun updateBusiness(updated: Business) {
        businesses = businesses.map { if (it.id == updated.id) updated else it }
    }

    fun deleteBusiness(id: String) {
        businesses = businesses.filterNot { it.id == id }
    }

    fun addProduct(businessId: String, p: Product) {
        businesses = businesses.map { b ->
            if (b.id == businessId) b.copy(products = b.products + p) else b
        }
    }

    fun deleteProduct(businessId: String, productId: String) {
        businesses = businesses.map { b ->
            if (b.id == businessId) b.copy(products = b.products.filterNot { it.id == productId }) else b
        }
    }

    fun updateCapacity(businessId: String, units: Int, available: Boolean) {
        businesses = businesses.map { b ->
            if (b.id == businessId) b.copy(capacity = Capacity(units, available)) else b
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KutiraKushalaTheme {
                KutiraApp()
            }
        }
    }
}

@Composable
fun KutiraApp(vm: KutiraViewModel = viewModel()) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate("form/new") },
                onOpen = { nav.navigate("detail/$it") }
            )
        }
        composable("form/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val business = vm.businesses.find { it.id == id }
            BusinessForm(
                existing = if (id == "new") null else business,
                onSave = {
                    if (id == "new") vm.addBusiness(it) else vm.updateBusiness(it)
                    nav.popBackStack()
                },
                onCancel = { nav.popBackStack() }
            )
        }
        composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            vm.businesses.find { it.id == id }?.let { b ->
                BusinessDetail(
                    business = b,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("form/${b.id}") },
                    onDelete = {
                        vm.deleteBusiness(b.id)
                        nav.popBackStack()
                    },
                    onAddProduct = { name, desc, price ->
                        vm.addProduct(b.id, Product(productName = name, description = desc, price = price))
                    },
                    onDeleteProduct = { pid -> vm.deleteProduct(b.id, pid) },
                    onCapacityChange = { units, avail -> vm.updateCapacity(b.id, units, avail) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: KutiraViewModel, onAdd: () -> Unit, onOpen: (String) -> Unit) {
    val list = vm.filteredBusinesses()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Kutira-Kushala")
                        Text(
                            "Business Management Dashboard",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "add")
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                DashboardHeader(total = vm.businesses.size, visible = list.size)
            }
            item {
                SearchAndFilterCard(
                    query = vm.query,
                    categoryFilter = vm.categoryFilter,
                    locationFilter = vm.locationFilter,
                    onQueryChange = { vm.query = it },
                    onCategoryChange = { vm.categoryFilter = it },
                    onLocationChange = { vm.locationFilter = it },
                    onClear = {
                        vm.query = ""
                        vm.categoryFilter = ""
                        vm.locationFilter = ""
                        scope.launch { snackbarHostState.showSnackbar("Filters cleared") }
                    }
                )
            }
            items(list) { business ->
                BusinessOverviewCard(
                    business = business,
                    onOpen = { onOpen(business.id) },
                    onContact = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${business.contact}")))
                        } catch (_: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Unable to open dialer") }
                        }
                    }
                )
            }
            if (list.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No businesses found", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Try changing filters or add a new business using the + button.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardHeader(total: Int, visible: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Marketplace Overview", fontWeight = FontWeight.Bold)
            Text(
                "Manage businesses, products, and seller availability in one place.",
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text("Total: $total") })
                AssistChip(onClick = {}, label = { Text("Showing: $visible") })
            }
        }
    }
}

@Composable
fun SearchAndFilterCard(
    query: String,
    categoryFilter: String,
    locationFilter: String,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Search & Filters", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onClear) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                    Text(" Clear")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search by business or product") }
            )
            OutlinedTextField(
                value = categoryFilter,
                onValueChange = onCategoryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Category") }
            )
            OutlinedTextField(
                value = locationFilter,
                onValueChange = onLocationChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Location") }
            )
        }
    }
}

@Composable
fun BusinessOverviewCard(
    business: Business,
    onOpen: () -> Unit,
    onContact: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(business.businessName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text("Owner: ${business.ownerName}")
            Text("Category: ${business.category} | Location: ${business.location}")
            Text(
                if (business.capacity.status) {
                    "Available: ${business.capacity.availableUnits} units/week"
                } else {
                    "Currently unavailable"
                },
                color = if (business.capacity.status) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FeatureButton("Profile", onOpen)
                FeatureButton("Products", onOpen)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FeatureButton("Capacity", onOpen)
                FeatureButton("Contact", onContact)
            }
        }
    }
}

@Composable
fun RowScope.FeatureButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.weight(1f)
    ) { Text(label) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessForm(existing: Business?, onSave: (Business) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf(existing?.businessName.orEmpty()) }
    var owner by remember { mutableStateOf(existing?.ownerName.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category.orEmpty()) }
    var location by remember { mutableStateOf(existing?.location.orEmpty()) }
    var contact by remember { mutableStateOf(existing?.contact.orEmpty()) }
    val canSave = name.isNotBlank() && owner.isNotBlank() && contact.matches(Regex("^[0-9]{10}$"))

    Scaffold(topBar = { TopAppBar(title = { Text(if (existing == null) "Add Business" else "Edit Business") }) }) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(owner, { owner = it }, label = { Text("Owner Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(location, { location = it }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                contact,
                { contact = it.filter { ch -> ch.isDigit() }.take(10) },
                label = { Text("Contact (10 digits)") },
                supportingText = {
                    if (contact.isNotBlank() && contact.length != 10) {
                        Text("Enter exactly 10 digits")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = canSave,
                    onClick = {
                        onSave(
                            Business(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                businessName = name.trim(),
                                ownerName = owner.trim(),
                                category = category.trim().ifBlank { "General" },
                                location = location.trim().ifBlank { "Unknown" },
                                contact = contact,
                                capacity = existing?.capacity ?: Capacity(),
                                products = existing?.products ?: emptyList()
                            )
                        )
                    }
                ) { Text(if (existing == null) "Create" else "Update") }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDetail(
    business: Business,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddProduct: (String, String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onCapacityChange: (Int, Boolean) -> Unit
) {
    val ctx = LocalContext.current
    var units by remember(business.id) { mutableStateOf(business.capacity.availableUnits.toString()) }
    var status by remember(business.id) { mutableStateOf(business.capacity.status) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val parsedUnits = units.toIntOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(business.businessName) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "edit") }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "delete")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "product")
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text("Owner: ${business.ownerName}") }
            item { Text("Category: ${business.category}") }
            item { Text("Location: ${business.location}") }
            item { HorizontalDivider() }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Available")
                    Spacer(Modifier.weight(1f))
                    Switch(checked = status, onCheckedChange = { status = it })
                }
            }
            item {
                OutlinedTextField(
                    value = units,
                    onValueChange = { units = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Weekly units") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = {
                        onCapacityChange(parsedUnits ?: 0, status)
                        scope.launch { snackbarHostState.showSnackbar("Capacity updated") }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Capacity") }
            }
            item {
                Button(
                    onClick = {
                        try {
                            ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${business.contact}")))
                        } catch (_: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Unable to open dialer") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Call, contentDescription = "call")
                    Text(" Contact Seller")
                }
            }
            item { HorizontalDivider() }
            item { Text("Products", fontWeight = FontWeight.Bold) }
            items(business.products) { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(p.productName, fontWeight = FontWeight.Bold)
                        Text(p.description)
                        Text(p.price, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { onDeleteProduct(p.id) }) { Text("Delete") }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Business") },
            text = { Text("This will remove the business and all its products.") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddDialog) {
        AddProductDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { n, d, pr ->
                onAddProduct(n, d, pr)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddProductDialog(onDismiss: () -> Unit, onConfirm: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Product Name") })
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                OutlinedTextField(price, { price = it }, label = { Text("Bulk Price") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && price.isNotBlank()) onConfirm(name.trim(), desc.trim(), price.trim())
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
