package com.unpainllama.netflix.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unpainllama.netflix.catalog.model.CatalogTitle

/**
 * Horizontally scrolling catalog section. The caller supplies its title,
 * items, and navigation callback; no row taxonomy or catalog data is fixed here.
 * Poster width is derived from the available parent width and can be tuned by
 * the hosting screen for different layouts.
 */
@Composable
fun ContentRow(
    title: String,
    items: List<CatalogTitle>,
    modifier: Modifier = Modifier,
    itemWidthFraction: Float = 0.31f,
    minItemWidth: Dp = 104.dp,
    maxItemWidth: Dp = 156.dp,
    onItemClick: (CatalogTitle) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth * itemWidthFraction)
            .coerceAtLeast(minItemWidth)
            .coerceAtMost(maxItemWidth)
            .coerceAtMost(maxWidth)

        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium
            )
            LazyRow(
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(items = items, key = { it.mediaType.name + "-" + it.id }) { item ->
                    PosterCard(
                        item = item,
                        modifier = Modifier.width(cardWidth),
                        onClick = onItemClick
                    )
                }
            }
        }
    }
}
