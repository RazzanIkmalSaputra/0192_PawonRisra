package com.pawonrisra.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pawonrisra.app.R
import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.RetrofitClient
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(
    tokenManager: TokenManager,
    onSessionValid: (role: String) -> Unit,
    onSessionEmpty: () -> Unit
) {
    LaunchedEffect(Unit) {
        val token = tokenManager.accessToken.first()
        val role = tokenManager.userRole.first()
        if (!token.isNullOrBlank() && !role.isNullOrBlank()) {
            RetrofitClient.setToken(token)
            onSessionValid(role)
        } else {
            RetrofitClient.setToken(null)
            onSessionEmpty()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.brand_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator()
        }
    }
}