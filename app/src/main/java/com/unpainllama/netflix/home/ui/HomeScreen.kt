package com.unpainllama.netflix.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.unpainllama.netflix.catalog.model.CatalogTitle
import com.unpainllama.netflix.catalog.ui.components.CatalogHero
import com.unpainllama.netflix.catalog.ui.components.ContentRow
import com.unpainllama.netflix.core.ui.components.ContentEmptyState
import com.unpainllama.netflix.core.ui.components.ContentErrorState
import com.unpainllama.netflix.core.ui.components.ContentLoadingState
import com.unpainllama.netflix.core.ui.components.CredentialRequiredState
import com.unpainllama.netflix.domain.catalog.RowCatalog
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.result.UiLoadState
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.navigation.BrowseDestination

private val HomeBackground = Color(0xFF050505)
private val ChipContainer = Color(0xFF292929)

/**
 * Home presentation. It consumes domain-backed state and delegates all data loading,
 * navigation, and mutations to its caller.
 *
 * Missing rows are requested from their lazy-list item as it approaches composition,
 * allowing the caller to load rows on demand without Paging 3.
 */
@Composable
fun HomeScreen(
    state: UiLoadState<HomeContentState>,
    navigator: AppNavigator,
    onSectionApproaching: (String) -> Unit,
    onRetry: () -> Unit,
    onInitialCatalogReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        when (state) {
            UiLoadState.Loading -> ContentLoadingState(
                message = "Finding something to watch…",
                modifier = Modifier.fillMaxSize()
            )

            UiLoadState.Empty -> ContentEmptyState(
                title = "Your Home catalogue is empty",
                message = "There are no titles to show right now.",
                modifier = Modifier.fillMaxSize()
            )

            is UiLoadState.CredentialRequired -> CredentialRequiredState(
                title = "Connect your catalogue",
                message = state.message,
                actionLabel = "Open Settings",
                onAction = navigator::navigateToSettings,
                modifier = Modifier.fillMaxSize()
            )

            is UiLoadState.Error -> ContentErrorState(
                title = "We couldn't load Home",
                message = state.message,
                retryLabel = "Retry",
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize()
            )

            is UiLoadState.Content -> HomeCatalogueContent(
                content = state.value,
                navigator = navigator,
                onSectionApproaching = onSectionApproaching,
                onInitialCatalogReady = onInitialCatalogReady
            )
        }
    }
}

@Composable
private fun HomeCatalogueContent(
    content: HomeContentState,
    navigator: AppNavigator,
    onSectionApproaching: (String) -> Unit,
    onInitialCatalogReady: () -> Unit
) {
    val sectionsById = remember(content.catalog.sections) {
        content.catalog.sections.associateBy { it.id }
    }
    val firstReadySection = remember(content.catalog.sections) {
        content.catalog.sections.firstOrNull { it.items.isNotEmpty() }
    }

    LaunchedEffect(content.catalog.hero?.id, firstReadySection?.id) {
        if (content.catalog.hero != null && firstReadySection != null) {
            onInitialCatalogReady()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "home-browse-destinations") {
            BrowseDestinations(
                onNavigate = navigator::navigateToBrowse,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item(key = "home-hero") {
            val hero = content.catalog.hero
            if (hero != null) {
                CatalogHero(
                    item = CatalogTitle.from(hero),
                    genreLabels = hero.genreIds.mapNotNull(content.genreNamesById::get).take(3),
                    modifier = Modifier.padding(horizontal = 14.dp),
                    onPlay = {},
                    onAddToList = {}
                )
            } else {
                ContentEmptyState(
                    title = "Featured title unavailable",
                    message = "There is no featured title to show right now.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(
            items = RowCatalog.definitions,
            key = { definition -> "home-row-${definition.id}" }
        ) { definition ->
            val section = sectionsById[definition.id]
            when {
                section != null && section.items.isNotEmpty() -> {
                    val titleResource = homeRowTitleResource(section.titleKey)
                    if (titleResource != null) {
                        ContentRow(
                            title = stringResource(titleResource),
                            items = section.items.map { CatalogTitle.from(it) },
                            modifier = Modifier.padding(start = 16.dp),
                            onItemClick = { title ->
                                when (title.mediaType) {
                                    MediaType.Movie -> navigator.openMovieDetails(title.id, AppTab.Home)
                                    MediaType.Tv -> navigator.openTvDetails(title.id, AppTab.Home)
                                }
                            }
                        )
                    }
                }

                section == null -> {
                    LaunchedEffect(definition.id) {
                        onSectionApproaching(definition.id)
                    }
                    ContentLoadingState(
                        message = "Loading titles…",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(118.dp)
                    )
                }

                else -> Spacer(Modifier.height(0.dp))
            }
        }
    }
}

@Composable
private fun BrowseDestinations(
    onNavigate: (BrowseDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BrowseDestinationChip("Holidays") { onNavigate(BrowseDestination.Holidays) }
        BrowseDestinationChip("Shows") { onNavigate(BrowseDestination.Shows) }
        BrowseDestinationChip("Movies") { onNavigate(BrowseDestination.Movies) }
    }
}

@Composable
private fun BrowseDestinationChip(
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ChipContainer,
            labelColor = Color.White
        ),
        border = null
    )
}
