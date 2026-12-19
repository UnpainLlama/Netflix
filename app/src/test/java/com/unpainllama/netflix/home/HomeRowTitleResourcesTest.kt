package com.unpainllama.netflix.home

import com.unpainllama.netflix.domain.catalog.RowCatalog
import com.unpainllama.netflix.home.ui.homeRowTitleResource
import org.junit.Assert.assertNotNull
import org.junit.Test

class HomeRowTitleResourcesTest {
    @Test
    fun everyDomainHomeRowHasAVisiblePresentationTitle() {
        RowCatalog.definitions.forEach { definition ->
            assertNotNull(
                "Missing Home title resource for ${definition.titleKey}",
                homeRowTitleResource(definition.titleKey)
            )
        }
    }
}
