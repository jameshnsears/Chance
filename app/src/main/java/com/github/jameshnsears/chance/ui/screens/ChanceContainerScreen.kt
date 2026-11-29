package com.github.jameshnsears.chance.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute

@Composable
fun ChanceContainerScreen(
    navigator: Navigator,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val currentRoute = navigator.state.topLevelRoute

    val setsTitle = stringResource(R.string.setup_screen_tab_sets)
    val playsTitle = stringResource(R.string.setup_screen_tab_plays)
    val collectionsTitle = stringResource(R.string.setup_screen_tab_collections)
    val tabs =
        remember(setsTitle, playsTitle, collectionsTitle) {
            listOf(
                setsTitle to SetRoute,
                playsTitle to PlayRoute,
                collectionsTitle to CollectionRoute,
            )
        }

    val selectedIndex =
        when (currentRoute) {
            PlayRoute -> 1
            CollectionRoute -> 2
            else -> 0
        }

    Scaffold(
        floatingActionButton = floatingActionButton,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedIndex,
            ) {
                tabs.forEachIndexed { index, (title, route) ->
                    Tab(
                        selected = currentRoute == route,
                        onClick = { navigator.navigate(route) },
                        text = { Text(title) },
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                content(PaddingValues(bottom = innerPadding.calculateBottomPadding()))
            }
        }
    }
}
