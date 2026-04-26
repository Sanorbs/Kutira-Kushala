package com.kutirakushala.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

data class Product(
    val id: String = UUID.randomUUID().toString(),
    val productName: String,
    val description: String,
    val price: String,
    val imageUrl: String = ""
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
    val profileImage: String = "",
    val capacity: Capacity = Capacity(),
    val products: List<Product> = emptyList()
)

data class UiState(
    val businesses: List<Business> = emptyList(),
    val query: String = "",
    val categoryFilter: String = "",
    val locationFilter: String = ""
)

class KutiraViewModel : ViewModel() {
    private val repository = FirebaseRepository()
    private val _uiState = MutableStateFlow(
        UiState(
            businesses = listOf(
                Business(
                    businessName = "Lakshmi Foods",
                    ownerName = "Lakshmi",
                    category = "Food",
                    location = "Mysuru",
                    contact = "9876543210",
                    capacity = Capacity(200, true),
                    products = listOf(
                        Product(productName = "Papad", description = "Bulk handmade papad", price = "Rs 90/kg")
                    )
                ),
                Business(
                    businessName = "Ravi Craft Works",
                    ownerName = "Ravi",
                    category = "Craft",
                    location = "Mandya",
                    contact = "9123456780",
                    capacity = Capacity(120, true)
                )
            )
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.fetchBusinesses()?.let { remoteData ->
                if (remoteData.isNotEmpty()) {
                    _uiState.value = _uiState.value.copy(businesses = remoteData)
                }
            }
        }
    }

    fun updateQuery(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
    }

    fun updateCategoryFilter(value: String) {
        _uiState.value = _uiState.value.copy(categoryFilter = value)
    }

    fun updateLocationFilter(value: String) {
        _uiState.value = _uiState.value.copy(locationFilter = value)
    }

    fun createBusiness(
        businessName: String,
        ownerName: String,
        category: String,
        location: String,
        contact: String,
        profileImage: String
    ) {
        val newBusiness = Business(
            businessName = businessName,
            ownerName = ownerName,
            category = category,
            location = location,
            contact = contact,
            profileImage = profileImage
        )
        _uiState.value = _uiState.value.copy(businesses = _uiState.value.businesses + newBusiness)
        viewModelScope.launch { repository.upsertBusiness(newBusiness) }
    }

    fun updateBusiness(updated: Business) {
        _uiState.value = _uiState.value.copy(
            businesses = _uiState.value.businesses.map {
                if (it.id == updated.id) updated else it
            }
        )
        viewModelScope.launch { repository.upsertBusiness(updated) }
    }

    fun deleteBusiness(businessId: String) {
        _uiState.value = _uiState.value.copy(
            businesses = _uiState.value.businesses.filterNot { it.id == businessId }
        )
        viewModelScope.launch { repository.deleteBusiness(businessId) }
    }

    fun addProduct(
        businessId: String,
        productName: String,
        description: String,
        price: String,
        imageUrl: String
    ) {
        val product = Product(
            productName = productName,
            description = description,
            price = price,
            imageUrl = imageUrl
        )
        _uiState.value = _uiState.value.copy(
            businesses = _uiState.value.businesses.map { business ->
                if (business.id == businessId) {
                    business.copy(products = business.products + product)
                } else {
                    business
                }
            }
        )
        businessById(businessId)?.let { updated ->
            viewModelScope.launch { repository.upsertBusiness(updated) }
        }
    }

    fun deleteProduct(businessId: String, productId: String) {
        _uiState.value = _uiState.value.copy(
            businesses = _uiState.value.businesses.map { business ->
                if (business.id == businessId) {
                    business.copy(products = business.products.filterNot { it.id == productId })
                } else {
                    business
                }
            }
        )
        businessById(businessId)?.let { updated ->
            viewModelScope.launch { repository.upsertBusiness(updated) }
        }
    }

    fun updateCapacity(businessId: String, units: Int, available: Boolean) {
        _uiState.value = _uiState.value.copy(
            businesses = _uiState.value.businesses.map { business ->
                if (business.id == businessId) {
                    business.copy(capacity = Capacity(units, available))
                } else {
                    business
                }
            }
        )
        businessById(businessId)?.let { updated ->
            viewModelScope.launch { repository.upsertBusiness(updated) }
        }
    }

    fun businessById(id: String): Business? = _uiState.value.businesses.find { it.id == id }

    fun filteredBusinesses(): List<Business> {
        val state = _uiState.value
        return state.businesses.filter { business ->
            val queryMatches = state.query.isBlank() ||
                business.businessName.contains(state.query, true) ||
                business.products.any { it.productName.contains(state.query, true) }
            val categoryMatches = state.categoryFilter.isBlank() ||
                business.category.contains(state.categoryFilter, true)
            val locationMatches = state.locationFilter.isBlank() ||
                business.location.contains(state.locationFilter, true)

            queryMatches && categoryMatches && locationMatches
        }
    }
}

class FirebaseRepository {
    private val firestore by lazy {
        runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    }

    suspend fun fetchBusinesses(): List<Business>? {
        val db = firestore ?: return null
        return runCatching {
            db.collection("businesses").get().await().documents.mapNotNull { doc ->
                val productsMap = doc.get("products") as? List<Map<String, Any?>> ?: emptyList()
                val products = productsMap.map { p ->
                    Product(
                        id = p["id"] as? String ?: UUID.randomUUID().toString(),
                        productName = p["productName"] as? String ?: "",
                        description = p["description"] as? String ?: "",
                        price = p["price"] as? String ?: "",
                        imageUrl = p["imageUrl"] as? String ?: ""
                    )
                }
                Business(
                    id = doc.id,
                    businessName = doc.getString("businessName").orEmpty(),
                    ownerName = doc.getString("ownerName").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    location = doc.getString("location").orEmpty(),
                    contact = doc.getString("contact").orEmpty(),
                    profileImage = doc.getString("profileImage").orEmpty(),
                    capacity = Capacity(
                        availableUnits = (doc.getLong("availableUnits") ?: 0L).toInt(),
                        status = doc.getBoolean("status") ?: false
                    ),
                    products = products
                )
            }
        }.getOrNull()
    }

    suspend fun upsertBusiness(business: Business) {
        val db = firestore ?: return
        val products = business.products.map { p ->
            mapOf(
                "id" to p.id,
                "productName" to p.productName,
                "description" to p.description,
                "price" to p.price,
                "imageUrl" to p.imageUrl
            )
        }
        val payload = mapOf(
            "businessName" to business.businessName,
            "ownerName" to business.ownerName,
            "category" to business.category,
            "location" to business.location,
            "contact" to business.contact,
            "profileImage" to business.profileImage,
            "availableUnits" to business.capacity.availableUnits,
            "status" to business.capacity.status,
            "products" to products
        )
        runCatching {
            db.collection("businesses").document(business.id).set(payload).await()
        }
    }

    suspend fun deleteBusiness(businessId: String) {
        val db = firestore ?: return
        runCatching {
            db.collection("businesses").document(businessId).delete().await()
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
fun KutiraApp(viewModel: KutiraViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") {
            SplashScreen {
                navController.navigate("home") {
                    popUpTo("splash") { inclusive = true }
                }
            }
        }
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onAddBusiness = { navController.navigate("businessForm/new") },
                onOpenBusiness = { businessId -> navController.navigate("businessDetail/$businessId") }
            )
        }
        composable(
            route = "businessForm/{businessId}",
            arguments = listOf(navArgument("businessId") { type = NavType.StringType })
        ) { backStackEntry ->
            val businessId = backStackEntry.arguments?.getString("businessId").orEmpty()
            BusinessFormScreen(
                existingBusiness = if (businessId == "new") null else viewModel.businessById(businessId),
                onSave = { business ->
                    if (businessId == "new") {
                        viewModel.createBusiness(
                            businessName = business.businessName,
                            ownerName = business.ownerName,
                            category = business.category,
                            location = business.location,
                            contact = business.contact,
                            profileImage = business.profileImage
                        )
                    } else {
                        viewModel.updateBusiness(business)
                    }
                    navController.popBackStack()
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            route = "businessDetail/{businessId}",
            arguments = listOf(navArgument("businessId") { type = NavType.StringType })
        ) { backStackEntry ->
            val businessId = backStackEntry.arguments?.getString("businessId").orEmpty()
            val business = viewModel.businessById(businessId)
            if (business != null) {
                BusinessDetailScreen(
                    business = business,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("businessForm/$businessId") },
                    onDeleteBusiness = {
                        viewModel.deleteBusiness(businessId)
                        navController.popBackStack()
                    },
                    onAddProduct = { name, desc, price, image ->
                        viewModel.addProduct(businessId, name, desc, price, image)
                    },
                    onDeleteProduct = { productId ->
                        viewModel.deleteProduct(businessId, productId)
                    },
                    onUpdateCapacity = { units, available ->
                        viewModel.updateCapacity(businessId, units, available)
                    }
                )
            }
        }
    }
}

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1400)
        onTimeout()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Kutira-Kushala", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Micro-Factory Showcase for Home-Based Businesses")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: KutiraViewModel,
    onAddBusiness: () -> Unit,
    onOpenBusiness: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val businesses = viewModel.filteredBusinesses()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kutira-Kushala") }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddBusiness) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    label = { Text("Search by business / product") }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.categoryFilter,
                    onValueChange = viewModel::updateCategoryFilter,
                    label = { Text("Filter by category") }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.locationFilter,
                    onValueChange = viewModel::updateLocationFilter,
                    label = { Text("Filter by location") }
                )
            }
            items(businesses) { business ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBusiness(business.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(business.businessName, fontWeight = FontWeight.Bold)
                        Text("Owner: ${business.ownerName}")
                        Text("Category: ${business.category}")
                        Text("Location: ${business.location}")
                        Text(
                            if (business.capacity.status) "Ready for ${business.capacity.availableUnits} units this week"
                            else "Currently not available",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (businesses.isEmpty()) {
                item {
                    TextButton(onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar("No matching businesses. Try clearing filters.")
                        }
                    }) {
                        Text("No results found")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessFormScreen(
    existingBusiness: Business?,
    onSave: (Business) -> Unit,
    onCancel: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var businessName by remember { mutableStateOf(existingBusiness?.businessName.orEmpty()) }
    var ownerName by remember { mutableStateOf(existingBusiness?.ownerName.orEmpty()) }
    var category by remember { mutableStateOf(existingBusiness?.category.orEmpty()) }
    var location by remember { mutableStateOf(existingBusiness?.location.orEmpty()) }
    var contact by remember { mutableStateOf(existingBusiness?.contact.orEmpty()) }
    var profileImage by remember { mutableStateOf(existingBusiness?.profileImage.orEmpty()) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) profileImage = uri.toString()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(if (existingBusiness == null) "Add Business" else "Edit Business") }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business Name") }
                )
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner Name") }
                )
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Skill Type / Category") }
                )
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") }
                )
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Contact Number") }
                )
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = profileImage,
                    onValueChange = { profileImage = it },
                    label = { Text("Profile Image URL") }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { imagePicker.launch("image/*") }) {
                        Text("Pick Image")
                    }
                    if (profileImage.isNotBlank()) {
                        AsyncImage(
                            model = profileImage,
                            contentDescription = "Profile image",
                            modifier = Modifier.height(64.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            when {
                                businessName.isBlank() -> scope.launch { snackbarHostState.showSnackbar("Business name is required") }
                                ownerName.isBlank() -> scope.launch { snackbarHostState.showSnackbar("Owner name is required") }
                                !contact.matches(Regex("^[0-9]{10}$")) ->
                                    scope.launch { snackbarHostState.showSnackbar("Contact number must be 10 digits") }
                                else -> {
                                onSave(
                                    Business(
                                        id = existingBusiness?.id ?: UUID.randomUUID().toString(),
                                        businessName = businessName,
                                        ownerName = ownerName,
                                        category = category.ifBlank { "General" },
                                        location = location.ifBlank { "Unknown" },
                                        contact = contact,
                                        profileImage = profileImage,
                                        capacity = existingBusiness?.capacity ?: Capacity(),
                                        products = existingBusiness?.products ?: emptyList()
                                    )
                                )
                                }
                            }
                        }
                    ) { Text(if (existingBusiness == null) "Create" else "Update") }
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDetailScreen(
    business: Business,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleteBusiness: () -> Unit,
    onAddProduct: (String, String, String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateCapacity: (Int, Boolean) -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var unitsText by remember(business.id) { mutableStateOf(business.capacity.availableUnits.toString()) }
    var available by remember(business.id) { mutableStateOf(business.capacity.status) }
    var showAddProduct by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(business.businessName) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = null) }
                    IconButton(onClick = onDeleteBusiness) { Icon(Icons.Default.Delete, contentDescription = null) }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddProduct = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("Owner: ${business.ownerName}") }
            item { Text("Category: ${business.category}") }
            item { Text("Location: ${business.location}") }
            if (business.profileImage.isNotBlank()) {
                item {
                    AsyncImage(
                        model = business.profileImage,
                        contentDescription = "Business profile image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Available")
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = available,
                        onCheckedChange = {
                            available = it
                            onUpdateCapacity(unitsText.toIntOrNull() ?: 0, available)
                        }
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = {
                        unitsText = it
                        onUpdateCapacity(unitsText.toIntOrNull() ?: 0, available)
                    },
                    label = { Text("Weekly production units") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    text = if (available) "Ready for ${unitsText.toIntOrNull() ?: 0} units this week"
                    else "Currently not available",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            item {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${business.contact}")))
                        scope.launch { snackbarHostState.showSnackbar("Opened dialer for ${business.ownerName}") }
                    }
                ) {
                    Icon(Icons.Default.Call, contentDescription = null)
                    Text(" Contact Seller")
                }
            }
            item {
                Text("Products", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(business.products) { product ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(product.productName, fontWeight = FontWeight.Bold)
                        Text(product.description)
                        Text(product.price, color = MaterialTheme.colorScheme.primary)
                        if (product.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = "Product image",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                        TextButton(onClick = { onDeleteProduct(product.id) }) { Text("Delete") }
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onConfirm = { name, desc, price, image ->
                onAddProduct(name, desc, price, image)
                showAddProduct = false
            }
        )
    }
}

@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var image by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) image = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Bulk Price") })
                OutlinedTextField(value = image, onValueChange = { image = it }, label = { Text("Image URL") })
                Button(onClick = { imagePicker.launch("image/*") }) { Text("Pick Product Image") }
                if (image.isNotBlank()) {
                    AsyncImage(
                        model = image,
                        contentDescription = "Picked product image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        name.isBlank() -> scope.launch { snackbarHostState.showSnackbar("Product name is required") }
                        price.isBlank() -> scope.launch { snackbarHostState.showSnackbar("Product price is required") }
                        else -> onConfirm(name, description, price, image)
                    }
                }
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
