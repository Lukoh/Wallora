package com.goforer.wallora

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog
import com.goforer.wallora.feature.common.detail.PhotoInfoDialogCard
import com.goforer.wallora.feature.common.navigation.AuthNavigationResult
import com.goforer.wallora.feature.common.navigation.AuthRoute
import com.goforer.wallora.feature.common.navigation.GalleryRoute
import com.goforer.wallora.feature.common.navigation.LocalResultEventBus
import com.goforer.wallora.feature.common.navigation.PhotoDetailRoute
import com.goforer.wallora.feature.common.navigation.PhotoInfoDialogRoute
import com.goforer.wallora.feature.common.navigation.PopularRoute
import com.goforer.wallora.feature.common.navigation.ResultEffect
import com.goforer.wallora.feature.common.navigation.ResultEventBus
import com.goforer.wallora.feature.common.navigation.TOP_LEVEL_ROUTES
import com.goforer.wallora.feature.common.navigation.rememberNavigationState
import com.goforer.wallora.feature.common.navigation.rememberNavigator
import com.goforer.wallora.feature.common.navigation.toEntries
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@RunWith(AndroidJUnit4::class)
class Navigation3ComposeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun navDisplay_supportsMultiBackStack_dialogSceneOverlay_andResultEventBus() {
        val samplePhoto = DemoWallpaperCatalog.allPhotos.first()

        composeTestRule.setContent {
            MaterialTheme {
                val navState = rememberNavigationState(
                    startKey = GalleryRoute,
                    topLevelKeys = TOP_LEVEL_ROUTES,
                )
                val navigator = rememberNavigator(navState)
                val resultBus = remember { ResultEventBus() }
                val dialogStrategy = remember { DialogSceneStrategy<NavKey>() }
                val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
                val chainedStrategy = remember(dialogStrategy, listDetailStrategy) {
                    dialogStrategy then listDetailStrategy
                }

                val provider = remember(navigator) {
                    entryProvider<NavKey> {
                        entry<GalleryRoute>(
                            metadata = ListDetailSceneStrategy.listPane(),
                        ) {
                            Column {
                                Text("SCREEN_GALLERY")
                                Button(onClick = { navigator.navigate(PhotoDetailRoute(samplePhoto.id)) }) {
                                    Text("OPEN_DETAIL")
                                }
                                Button(onClick = { navigator.navigate(PopularRoute) }) {
                                    Text("SWITCH_POPULAR")
                                }
                            }
                        }

                        entry<PopularRoute>(
                            metadata = ListDetailSceneStrategy.listPane(),
                        ) {
                            Column {
                                Text("SCREEN_POPULAR")
                                Button(onClick = { navigator.navigate(GalleryRoute) }) {
                                    Text("RETURN_GALLERY")
                                }
                            }
                        }

                        entry<PhotoDetailRoute>(
                            metadata = ListDetailSceneStrategy.detailPane(),
                        ) { key ->
                            var authStateLabel by rememberSaveable { mutableStateOf("AUTH_PENDING") }
                            val resultKey = AuthNavigationResult.resultKeyForPhoto(key.photoId)

                            ResultEffect<AuthNavigationResult>(resultKey = resultKey) { res ->
                                authStateLabel = if (res.isAuthenticated) "AUTH_CONFIRMED" else "AUTH_CANCELLED"
                            }

                            Column {
                                Text("DETAIL_${key.photoId}")
                                Text(authStateLabel)
                                Button(onClick = { navigator.navigate(PhotoInfoDialogRoute(key.photoId)) }) {
                                    Text("OPEN_SPEC_DIALOG")
                                }
                                Button(
                                    onClick = {
                                        navigator.navigate(AuthRoute(initialTab = "SIGN_IN", resultKey = resultKey))
                                    }
                                ) {
                                    Text("REQUEST_AUTH")
                                }
                                Button(onClick = { navigator.navigate(PopularRoute) }) {
                                    Text("SWITCH_POPULAR_FROM_DETAIL")
                                }
                            }
                        }

                        entry<PhotoInfoDialogRoute>(
                            metadata = DialogSceneStrategy.dialog(
                                DialogProperties(usePlatformDefaultWidth = false),
                            ),
                        ) {
                            PhotoInfoDialogCard(
                                photo = samplePhoto,
                                screenWidthPx = 1080,
                                screenHeightPx = 2400,
                                onDismiss = { navigator.goBack() },
                            )
                        }

                        entry<AuthRoute> { key ->
                            val bus = LocalResultEventBus.current
                            Column {
                                Text("SCREEN_AUTH_${key.initialTab}")
                                Button(
                                    onClick = {
                                        key.resultKey?.let { rk ->
                                            bus.sendResult(rk, AuthNavigationResult(isAuthenticated = true))
                                        }
                                        navigator.goBack()
                                    }
                                ) {
                                    Text("COMPLETE_AUTH")
                                }
                            }
                        }
                    }
                }

                CompositionLocalProvider(LocalResultEventBus provides resultBus) {
                    NavDisplay(
                        entries = navState.toEntries(entryProvider = provider),
                        sceneStrategy = chainedStrategy,
                        onBack = { navigator.goBack() },
                    )
                }
            }
        }

        // 1. Starts on Gallery and navigates to PhotoDetailRoute
        composeTestRule.onNodeWithText("SCREEN_GALLERY").assertIsDisplayed()
        composeTestRule.onNodeWithText("OPEN_DETAIL").performClick()
        composeTestRule.onNodeWithText("DETAIL_${samplePhoto.id}").assertIsDisplayed()

        // 2. Opens PhotoInfoDialogRoute via DialogSceneStrategy and closes back to detail
        composeTestRule.onNodeWithText("OPEN_SPEC_DIALOG").performClick()
        composeTestRule.onNodeWithText("Wallpaper Specifications").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm").performClick()
        composeTestRule.onNodeWithText("DETAIL_${samplePhoto.id}").assertIsDisplayed()

        // 3. Switches to Popular tab and returns to Gallery tab with PhotoDetailRoute preserved
        composeTestRule.onNodeWithText("SWITCH_POPULAR_FROM_DETAIL").performClick()
        composeTestRule.onNodeWithText("SCREEN_POPULAR").assertIsDisplayed()
        composeTestRule.onNodeWithText("RETURN_GALLERY").performClick()
        composeTestRule.onNodeWithText("DETAIL_${samplePhoto.id}").assertIsDisplayed()

        // 4. Navigates to AuthRoute and delivers AuthNavigationResult back via ResultEventBus
        composeTestRule.onNodeWithText("AUTH_PENDING").assertIsDisplayed()
        composeTestRule.onNodeWithText("REQUEST_AUTH").performClick()
        composeTestRule.onNodeWithText("SCREEN_AUTH_SIGN_IN").assertIsDisplayed()
        composeTestRule.onNodeWithText("COMPLETE_AUTH").performClick()
        composeTestRule.onNodeWithText("AUTH_CONFIRMED").assertIsDisplayed()
    }
}
