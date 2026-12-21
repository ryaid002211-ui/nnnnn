package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.viewmodel.StoreViewModel

@Composable
fun SuppliersScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    AccountsScreen(kind = "supplier", viewModel = viewModel, onBack = onBack)
}
