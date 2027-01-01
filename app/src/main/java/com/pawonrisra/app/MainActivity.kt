package com.pawonrisra.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.pawonrisra.app.data.repository.StockRepository
import com.pawonrisra.app.data.repository.UserRepository
import com.pawonrisra.app.ui.admin.AdminCategoriesScreen
import com.pawonrisra.app.ui.admin.AdminCategoryViewModel
import com.pawonrisra.app.ui.admin.AdminCategoryViewModelFactory
import com.pawonrisra.app.ui.admin.AdminDashboardScreen
import com.pawonrisra.app.ui.admin.AdminDashboardViewModel
import com.pawonrisra.app.ui.admin.AdminDashboardViewModelFactory
import com.pawonrisra.app.ui.admin.AdminOrderViewModel
import com.pawonrisra.app.ui.admin.AdminOrderViewModelFactory
import com.pawonrisra.app.ui.admin.AdminOrdersScreen
import com.pawonrisra.app.ui.admin.AdminProductViewModel
import com.pawonrisra.app.ui.admin.AdminProductViewModelFactory
import com.pawonrisra.app.ui.admin.AdminProductsScreen
import com.pawonrisra.app.ui.admin.AdminStockScreen
import com.pawonrisra.app.ui.admin.AdminStockViewModel
import com.pawonrisra.app.ui.admin.AdminStockViewModelFactory
import com.pawonrisra.app.ui.admin.AdminUserViewModel
import com.pawonrisra.app.ui.admin.AdminUserViewModelFactory
import com.pawonrisra.app.ui.admin.AdminUsersScreen
import com.pawonrisra.app.ui.auth.AuthViewModel
import com.pawonrisra.app.ui.auth.AuthViewModelFactory
import com.pawonrisra.app.ui.auth.LoginScreen
import com.pawonrisra.app.ui.auth.RegisterScreen
import com.pawonrisra.app.ui.auth.SplashScreen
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
import com.pawonrisra.app.ui.profile.ProfileScreen
import com.pawonrisra.app.ui.profile.SavedFilesScreen
import com.pawonrisra.app.ui.profile.SavedFilesViewModel
import com.pawonrisra.app.ui.profile.SavedFilesViewModelFactory
import com.pawonrisra.app.ui.theme.PawonRisraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tokenManager = TokenManager(applicationContext)
        RetrofitClient.configure(tokenManager)
        val fileStorageHelper = FileStorageHelper(applicationContext)

        val authRepository = AuthRepository(RetrofitClient.apiService, tokenManager)
        val authViewModelFactory = AuthViewModelFactory(authRepository)

        val catalogRepository = CatalogRepository(RetrofitClient.apiService)
        val catalogViewModelFactory = CatalogViewModelFactory(catalogRepository)

        val orderRepository = OrderRepository(RetrofitClient.apiService)
        val orderViewModelFactory = OrderViewModelFactory(orderRepository, fileStorageHelper)

        val stockRepository = StockRepository(RetrofitClient.apiService)
        val userRepository = UserRepository(RetrofitClient.apiService)

        val savedFilesViewModelFactory = SavedFilesViewModelFactory(fileStorageHelper)

        val adminDashboardViewModelFactory = AdminDashboardViewModelFactory(
            orderRepository = orderRepository,
            catalogRepository = catalogRepository
        )
        val adminCategoryViewModelFactory = AdminCategoryViewModelFactory(catalogRepository)
        val adminProductViewModelFactory = AdminProductViewModelFactory(
            repository = catalogRepository,
            fileStorageHelper = fileStorageHelper
        )
        val adminStockViewModelFactory = AdminStockViewModelFactory(
            stockRepository = stockRepository,
            catalogRepository = catalogRepository
        )
        val adminOrderViewModelFactory = AdminOrderViewModelFactory(orderRepository)
        val adminUserViewModelFactory = AdminUserViewModelFactory(userRepository)

        setContent {
            PawonRisraTheme {
                val context = LocalContext.current
                val navController = rememberNavController()

                val authViewModel: AuthViewModel = viewModel(factory = authViewModelFactory)
                val catalogViewModel: CatalogViewModel = viewModel(factory = catalogViewModelFactory)
                val orderViewModel: OrderViewModel = viewModel(factory = orderViewModelFactory)
                val savedFilesViewModel: SavedFilesViewModel =
                    viewModel(factory = savedFilesViewModelFactory)

                val adminDashboardViewModel: AdminDashboardViewModel =
                    viewModel(factory = adminDashboardViewModelFactory)
                val adminCategoryViewModel: AdminCategoryViewModel =
                    viewModel(factory = adminCategoryViewModelFactory)
                val adminProductViewModel: AdminProductViewModel =
                    viewModel(factory = adminProductViewModelFactory)
                val adminStockViewModel: AdminStockViewModel =
                    viewModel(factory = adminStockViewModelFactory)
                val adminOrderViewModel: AdminOrderViewModel =
                    viewModel(factory = adminOrderViewModelFactory)
                val adminUserViewModel: AdminUserViewModel =
                    viewModel(factory = adminUserViewModelFactory)

                val userName by authViewModel.userName.collectAsState(initial = null)
                val currentUserEmail by tokenManager.userEmail.collectAsState(initial = null)
                val userRole by tokenManager.userRole.collectAsState(initial = null)
                val catalogUiState by catalogViewModel.uiState.collectAsState()
                val orderUiState by orderViewModel.uiState.collectAsState()
                val sessionExpiredMessage = stringResource(R.string.session_expired_message)

                val performLogout: () -> Unit = {
                    adminDashboardViewModel.clearState()
                    adminCategoryViewModel.clearState()
                    adminProductViewModel.clearState()
                    adminStockViewModel.clearState()
                    adminOrderViewModel.clearState()
                    adminUserViewModel.clearState()
                    savedFilesViewModel.clearState()
                    catalogViewModel.clearState()
                    orderViewModel.clearState()
                    authViewModel.logout()
                    navController.navigate(Routes.AUTH_GRAPH) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }

                LaunchedEffect(Unit) {
                    RetrofitClient.sessionExpired.collect {
                        val currentRoute = navController.currentBackStackEntry?.destination?.route
                        if (currentRoute != Routes.LOGIN &&
                            currentRoute != Routes.REGISTER &&
                            currentRoute != Routes.SPLASH
                        ) {
                            Toast.makeText(context, sessionExpiredMessage, Toast.LENGTH_SHORT).show()
                            performLogout()
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.SPLASH
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            tokenManager = tokenManager,
                            onSessionValid = { role ->
                                val targetGraph = if (role.equals(UserRoles.ADMIN, ignoreCase = true)) {
                                    Routes.ADMIN_GRAPH
                                } else {
                                    Routes.CUSTOMER_GRAPH
                                }
                                navController.navigate(targetGraph) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            },
                            onSessionEmpty = {
                                navController.navigate(Routes.AUTH_GRAPH) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            name = userName.orEmpty(),
                            email = currentUserEmail.orEmpty(),
                            role = userRole.orEmpty(),
                            onNavigateSavedFiles = {
                                navController.navigate(Routes.SAVED_FILES)
                            },
                            onLogout = performLogout,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SAVED_FILES) {
                        SavedFilesScreen(
                            viewModel = savedFilesViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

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
                            LaunchedEffect(Unit) {
                                adminDashboardViewModel.loadDashboard()
                            }

                            AdminDashboardScreen(
                                userName = userName.orEmpty(),
                                viewModel = adminDashboardViewModel,
                                onNavigateCategories = {
                                    navController.navigate(Routes.ADMIN_CATEGORIES)
                                },
                                onNavigateProducts = {
                                    navController.navigate(Routes.ADMIN_PRODUCTS)
                                },
                                onNavigateStock = {
                                    navController.navigate(Routes.ADMIN_STOCK)
                                },
                                onNavigateOrders = {
                                    navController.navigate(Routes.ADMIN_ORDERS)
                                },
                                onNavigateUsers = {
                                    navController.navigate(Routes.ADMIN_USERS)
                                },
                                onNavigateProfile = {
                                    navController.navigate(Routes.PROFILE)
                                },
                                onLogout = performLogout
                            )
                        }

                        composable(Routes.ADMIN_CATEGORIES) {
                            LaunchedEffect(Unit) {
                                adminCategoryViewModel.loadCategories()
                            }

                            AdminCategoriesScreen(
                                viewModel = adminCategoryViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ADMIN_PRODUCTS) {
                            LaunchedEffect(Unit) {
                                adminProductViewModel.loadInitialData()
                            }

                            AdminProductsScreen(
                                viewModel = adminProductViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ADMIN_STOCK) {
                            LaunchedEffect(Unit) {
                                adminStockViewModel.loadStockData()
                            }

                            AdminStockScreen(
                                viewModel = adminStockViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ADMIN_ORDERS) {
                            LaunchedEffect(Unit) {
                                adminOrderViewModel.loadOrders()
                            }

                            AdminOrdersScreen(
                                viewModel = adminOrderViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ADMIN_USERS) {
                            LaunchedEffect(Unit) {
                                adminUserViewModel.loadUsers()
                            }

                            AdminUsersScreen(
                                currentUserEmail = currentUserEmail.orEmpty(),
                                viewModel = adminUserViewModel,
                                onBack = { navController.popBackStack() }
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
                                onProfileClick = {
                                    navController.navigate(Routes.PROFILE)
                                },
                                onLogout = performLogout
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