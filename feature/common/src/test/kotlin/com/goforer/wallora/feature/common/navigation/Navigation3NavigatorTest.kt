package com.goforer.wallora.feature.common.navigation

import androidx.navigation3.runtime.NavBackStack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Navigation3NavigatorTest {

    private fun createNavigator(): Pair<NavigationState, Navigator> {
        val state = NavigationState(
            startKey = GalleryRoute,
            topLevelStack = NavBackStack(GalleryRoute),
            subStacks = TOP_LEVEL_ROUTES.associateWith { key -> NavBackStack(key) },
        )
        return state to Navigator(state)
    }

    @Test
    fun initialState_startsAtGalleryTopLevelTab() {
        val (state, _) = createNavigator()
        assertEquals(GalleryRoute, state.currentTopLevelKey)
        assertEquals(GalleryRoute, state.currentKey)
        assertEquals(GalleryRoute, state.activeContentKey)
        assertFalse(state.isOverlayFullScreenRoute)
        assertFalse(state.isPairedWithListPane)
    }

    @Test
    fun switchingTopLevelTabs_preservesSubStacksAndRestoresState() {
        val (state, navigator) = createNavigator()

        navigator.navigate(PhotoDetailRoute("wallora-studio-0"))
        assertEquals(PhotoDetailRoute("wallora-studio-0"), state.currentKey)
        assertTrue(state.isPairedWithListPane)

        navigator.navigate(PopularRoute)
        assertEquals(PopularRoute, state.currentTopLevelKey)
        assertEquals(PopularRoute, state.currentKey)

        navigator.navigate(PhotoDetailRoute("wallora-studio-3"))
        assertEquals(PhotoDetailRoute("wallora-studio-3"), state.currentKey)

        // Returning to Gallery restores its sub-stack intact
        navigator.navigate(GalleryRoute)
        assertEquals(GalleryRoute, state.currentTopLevelKey)
        assertEquals(PhotoDetailRoute("wallora-studio-0"), state.currentKey)
    }

    @Test
    fun reselectingActiveTopLevelTab_clearsSubStackToTabRoot() {
        val (state, navigator) = createNavigator()

        navigator.navigate(PhotoDetailRoute("wallora-studio-1"))
        navigator.navigate(PhotoInfoDialogRoute("wallora-studio-1"))
        assertEquals(3, state.currentSubStack.size)

        // Reselecting Gallery clears detail and dialog back to GalleryRoute
        navigator.navigate(GalleryRoute)
        assertEquals(listOf(GalleryRoute), state.currentSubStack.toList())
        assertEquals(GalleryRoute, state.currentKey)
    }

    @Test
    fun photoDetailNavigation_replacesActiveDetailForTwoPaneSelection_andStacksAfterNotifications() {
        val (state, navigator) = createNavigator()

        // Master-Detail consecutive selection replaces active PhotoDetailRoute
        navigator.navigate(PhotoDetailRoute("wallora-studio-0"))
        navigator.navigate(PhotoDetailRoute("wallora-studio-2"))
        assertEquals(
            listOf(GalleryRoute, PhotoDetailRoute("wallora-studio-2")),
            state.currentSubStack.toList(),
        )

        // Navigating from Notifications stacks PhotoDetailRoute on top of NotificationsRoute
        navigator.navigate(GalleryRoute)
        navigator.navigate(NotificationsRoute)
        navigator.navigate(PhotoDetailRoute("wallora-studio-5"))
        assertEquals(
            listOf(GalleryRoute, NotificationsRoute, PhotoDetailRoute("wallora-studio-5")),
            state.currentSubStack.toList(),
        )
        assertFalse(state.isPairedWithListPane)
    }

    @Test
    fun dialogRoute_overlaysDetailWithoutBreakingActiveContentOrListDetailPairing() {
        val (state, navigator) = createNavigator()

        navigator.navigate(PhotoDetailRoute("wallora-studio-7"))
        navigator.navigate(PhotoInfoDialogRoute("wallora-studio-7"))

        assertEquals(PhotoInfoDialogRoute("wallora-studio-7"), state.currentKey)
        assertEquals(PhotoDetailRoute("wallora-studio-7"), state.activeContentKey)
        assertTrue(state.isPairedWithListPane)
        assertFalse(state.isOverlayFullScreenRoute)
    }

    @Test
    fun goBack_popsDialogThenDetailThenTopLevelHistory_andReturnsFalseAtRoot() {
        val (state, navigator) = createNavigator()

        navigator.navigate(BookmarksRoute)
        navigator.navigate(PhotoDetailRoute("wallora-studio-4"))
        navigator.navigate(PhotoInfoDialogRoute("wallora-studio-4"))

        // 1. Pop dialog
        assertTrue(navigator.goBack())
        assertEquals(PhotoDetailRoute("wallora-studio-4"), state.currentKey)

        // 2. Pop detail back to BookmarksRoute
        assertTrue(navigator.goBack())
        assertEquals(BookmarksRoute, state.currentKey)

        // 3. Pop top-level history back to startKey (GalleryRoute)
        assertTrue(navigator.goBack())
        assertEquals(GalleryRoute, state.currentTopLevelKey)
        assertEquals(GalleryRoute, state.currentKey)

        // 4. At startKey root, goBack returns false so Activity/system handles exit
        assertFalse(navigator.goBack())
    }

    @Test
    fun resultEventBus_deliversAuthResultOncePerPhotoResultKey() = runBlocking {
        val bus = ResultEventBus()
        val key = AuthNavigationResult.resultKeyForPhoto("wallora-studio-9")

        bus.sendResult(key, AuthNavigationResult(isAuthenticated = true))
        val received = bus.getResultFlow<AuthNavigationResult>(key).first()

        assertTrue(received.isAuthenticated)
    }
}
