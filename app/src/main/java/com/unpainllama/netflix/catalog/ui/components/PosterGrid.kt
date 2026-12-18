package com.unpainllama.netflix.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.unpainllama.netflix.catalog.model.CatalogTitle

/**
 * Three-column browse/search grid. Intended to own the screen's vertical
 * scrolling container rather than be nested inside another lazy list.
 */
@Composable
fun PosterGrid(
    items: List<CatalogTitle>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    onItemClick: (CatalogTitle) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(items = items, key = { it.mediaType.name + "-" + it.id }) { item ->
            PosterCard(item = item, onClick = onItemClick)
        }
    }
}
