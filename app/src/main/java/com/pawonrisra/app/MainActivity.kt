package com.pawonrisra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.repository.AuthRepository
import com.pawonrisra.app.ui.auth.AuthViewModel
import com.pawonrisra.app.ui.auth.AuthViewModelFactory
import com.pawonrisra.app.ui.auth.LoginScreen
import com.pawonrisra.app.ui.auth.RegisterScreen
import com.pawonrisra.app.ui.theme.PawonRisraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tokenManager = TokenManager(applicationContext)
        val authRepository = AuthRepository(RetrofitClient.apiService, tokenManager)
        val authViewModelFactory = AuthViewModelFactory(authRepository)

        setContent {
            PawonRisraTheme {
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel(factory = authViewModelFactory)
                val userName by authViewModel.userName.collectAsState(initial = null)

                NavHost(
                    navController = navController,
                    startDestination = "login"
                ) {
                    composable("login") {
                        LoginScreen(
                            viewModel = authViewModel,
                            onLoginSuccess = { role ->
                                val target = if (role.equals("admin", ignoreCase = true)) "admin_home" else "customer_home"
                                navController.navigate(target) {
                                    popUpTo("login") { inclusive = true }
                                }
                            },
                            onNavigateToRegister = {
                                navController.navigate("register")
                            }
                        )
                    }

                    composable("register") {
                        RegisterScreen(
                            viewModel = authViewModel,
                            onRegisterSuccess = { role ->
                                val target = if (role.equals("admin", ignoreCase = true)) "admin_home" else "customer_home"
                                navController.navigate(target) {
                                    popUpTo("login") { inclusive = true }
                                }
                            },
                            onNavigateToLogin = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("admin_home") {
                        PlaceholderHomeScreen(
                            title = "Dashboard Admin",
                            userName = userName ?: "Admin",
                            onLogout = {
                                authViewModel.logout()
                                navController.navigate("login") {
                                    popUpTo("admin_home") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("customer_home") {
                        PlaceholderHomeScreen(
                            title = "Beranda Customer",
                            userName = userName ?: "Customer",
                            onLogout = {
                                authViewModel.logout()
                                navController.navigate("login") {
                                    popUpTo("customer_home") { inclusive = true }
                                }
                            }
                        )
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Selamat datang, $userName!", style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onLogout) {
                Text("Keluar (Logout)")
            }
        }
    }
}