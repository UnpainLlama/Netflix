package com.unpainllama.netflix.catalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class CatalogCategory(
    val id: String,
    val label: String
)

/**
 * Displays categories supplied by the browse state. Category membership and
 * filtering are deliberately handled by the caller/repository.
 */
@Composable
fun CategoryMenu(
    expanded: Boolean,
    categories: List<CatalogCategory>,
    selectedCategoryId: String?,
    onDismiss: () -> Unit,
    onCategorySelected: (CatalogCategory) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 190.dp)
            .background(Color(0xFF242424))
    ) {
        categories.forEach { category ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = category.label,
                        color = if (category.id == selectedCategoryId) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { onCategorySelected(category) }
            )
        }
    }
}
