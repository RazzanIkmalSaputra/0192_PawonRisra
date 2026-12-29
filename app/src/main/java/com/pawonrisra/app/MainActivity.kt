package com.pawonrisra.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.pawonrisra.app.data.local.FileStorageHelper
import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.repository.AuthRepository
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.data.repository.OrderRepository
import com.pawonrisra.app.ui.auth.AuthViewModel
import com.pawonrisra.app.ui.auth.AuthViewModelFactory
import com.pawonrisra.app.ui.auth.LoginScreen
import com.pawonrisra.app.ui.auth.RegisterScreen
import com.pawonrisra.app.ui.catalog.CatalogViewModel
import com.pawonrisra.app.ui.catalog.CatalogViewModelFactory
import com.pawonrisra.app.ui.catalog.CustomerCatalogScreen
import com.pawonrisra.app.ui.catalog.ProductDetailScreen
import com.pawonrisra.app.ui.navigation.Routes
import com.pawonrisra.app.ui.navigation.UserRoles
import com.pawonrisra.app.ui.order.CartOrderScreen
import com.pawonrisra.app.ui.order.CustomerOrdersScreen
import com.pawonrisra.app.ui.order.OrderViewModel
import com.pawonrisra.app.ui.order.OrderViewModelFactory
import com.pawonrisra.app.ui.theme.PawonRisraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tokenManager = TokenManager(applicationContext)
        val fileStorageHelper = FileStorageHelper(applicationContext)

        val authRepository = AuthRepository(RetrofitClient.apiService, tokenManager)
        val authViewModelFactory = AuthViewModelFactory(authRepository)

        val catalogRepository = CatalogRepository(RetrofitClient.apiService)
        val catalogViewModelFactory = CatalogViewModelFactory(catalogRepository)

        val orderRepository = OrderRepository(RetrofitClient.apiService)
        val orderViewModelFactory = OrderViewModelFactory(orderRepository, fileStorageHelper)

        setContent {
            PawonRisraTheme {
                val context = LocalContext.current
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel(factory = authViewModelFactory)
                val catalogViewModel: CatalogViewModel = viewModel(factory = catalogViewModelFactory)
                val orderViewModel: OrderViewModel = viewModel(factory = orderViewModelFactory)

                val userName by authViewModel.userName.collectAsState(initial = null)
                val catalogUiState by catalogViewModel.uiState.collectAsState()
                val orderUiState by orderViewModel.uiState.collectAsState()

                NavHost(
                    navController = navController,
                    startDestination = Routes.AUTH_GRAPH
                ) {
                    // Grafik Navigasi Umum (Autentikasi)
                    navigation(
                        startDestination = Routes.LOGIN,
                        route = Routes.AUTH_GRAPH
                    ) {
                        composable(Routes.LOGIN) {
                            LoginScreen(
                                viewModel = authViewModel,
                                onLoginSuccess = { role ->
                                    val targetGraph = if (role.equals(UserRoles.ADMIN, ignoreCase = true)) {
                                        Routes.ADMIN_GRAPH
                                    } else {
                                        Routes.CUSTOMER_GRAPH
                                    }
                                    navController.navigate(targetGraph) {
                                        popUpTo(Routes.AUTH_GRAPH) { inclusive = true }
                                    }
                                },
                                onNavigateToRegister = {
                                    navController.navigate(Routes.REGISTER)
                                }
                            )
                        }

                        composable(Routes.REGISTER) {
                            val registerSuccessMessage = stringResource(R.string.register_success_message)
                            RegisterScreen(
                                viewModel = authViewModel,
                                onRegisterSuccess = {
                                    Toast.makeText(
                                        context,
                                        registerSuccessMessage,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.navigate(Routes.LOGIN) {
                                        popUpTo(Routes.REGISTER) { inclusive = true }
                                    }
                                },
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // Grafik Navigasi Khusus Admin
                    navigation(
                        startDestination = Routes.ADMIN_HOME,
                        route = Routes.ADMIN_GRAPH
                    ) {
                        composable(Routes.ADMIN_HOME) {
                            PlaceholderHomeScreen(
                                title = stringResource(R.string.admin_dashboard_title),
                                userName = userName.orEmpty(),
                                onLogout = {
                                    authViewModel.logout()
                                    navController.navigate(Routes.AUTH_GRAPH) {
                                        popUpTo(Routes.ADMIN_GRAPH) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }

                    // Grafik Navigasi Khusus Customer
                    navigation(
                        startDestination = Routes.CUSTOMER_HOME,
                        route = Routes.CUSTOMER_GRAPH
                    ) {
                        composable(Routes.CUSTOMER_HOME) {
                            LaunchedEffect(Unit) {
                                catalogViewModel.loadCategories()
                                catalogViewModel.loadProducts()
                            }

                            CustomerCatalogScreen(
                                userName = userName.orEmpty(),
                                viewModel = catalogViewModel,
                                cartItemCount = orderUiState.totalCartCount,
                                onProductClick = { product ->
                                    catalogViewModel.selectProduct(product)
                                    navController.navigate(Routes.PRODUCT_DETAIL)
                                },
                                onCartClick = {
                                    navController.navigate(Routes.CART_ORDER)
                                },
                                onOrdersClick = {
                                    navController.navigate(Routes.CUSTOMER_ORDERS)
                                },
                                onLogout = {
                                    orderViewModel.clearState()
                                    catalogViewModel.clearState()
                                    authViewModel.logout()
                                    navController.navigate(Routes.AUTH_GRAPH) {
                                        popUpTo(Routes.CUSTOMER_GRAPH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.PRODUCT_DETAIL) {
                            ProductDetailScreen(
                                product = catalogUiState.selectedProduct,
                                cartItemCount = orderUiState.totalCartCount,
                                feedbackMessage = orderUiState.errorMessage ?: orderUiState.successMessage,
                                onConsumeFeedback = { orderViewModel.clearMessages() },
                                onAddToCart = { product -> orderViewModel.addToCart(product) },
                                onCartClick = { navController.navigate(Routes.CART_ORDER) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.CART_ORDER) {
                            CartOrderScreen(
                                viewModel = orderViewModel,
                                onBack = { navController.popBackStack() },
                                onOrderCreated = {
                                    navController.navigate(Routes.CUSTOMER_ORDERS) {
                                        popUpTo(Routes.CART_ORDER) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.CUSTOMER_ORDERS) {
                            LaunchedEffect(Unit) {
                                orderViewModel.loadMyOrders()
                            }

                            CustomerOrdersScreen(
                                viewModel = orderViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderHomeScreen(
    title: String,
    userName: String,
    onLogout: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            if (userName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.greeting_welcome, userName),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onLogout) {
                Text(stringResource(R.string.action_logout_full))
            }
        }
    }
}