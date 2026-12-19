package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute
import com.github.jameshnsears.chance.ui.navigation.rememberNavigationState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun CollectionScreenPreview() {
    val components = remember { RepositoryFactory.buildPreview() }

    val navigationState =
        rememberNavigationState(
            startRoute = CollectionRoute,
            topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute),
        )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    ChanceTheme {
        CollectionScreen(
            collectionRepository = components.collectionRepository,
            setRepository = components.setRepository,
            navigator = navigator,
        )
    }
}
