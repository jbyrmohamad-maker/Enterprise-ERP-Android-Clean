package com.enterprise.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enterprise.erp.ui.screens.LoginScreen
import com.enterprise.erp.ui.screens.MainErpScreen
import com.enterprise.erp.viewmodel.ErpViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    val viewModel: ErpViewModel = viewModel()
                    val session by viewModel.session.collectAsState()
                    val branches by viewModel.branches.collectAsState()
                    val statusMessage by viewModel.statusMessage.collectAsState()
                    val snackbarHostState = remember { SnackbarHostState() }

                    LaunchedEffect(statusMessage) {
                        statusMessage?.let {
                            snackbarHostState.showSnackbar(it)
                            viewModel.clearMessage()
                        }
                    }

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                            if (!session.isLoggedIn) {
                                LoginScreen(
                                    branches = branches,
                                    onLoginClick = { userId, pass, branch, year ->
                                        viewModel.login(userId, pass, branch, year)
                                    }
                                )
                            } else {
                                MainErpScreen(viewModel = viewModel, session = session)
                            }
                        }
                    }
                }
            }
        }
    }
}
