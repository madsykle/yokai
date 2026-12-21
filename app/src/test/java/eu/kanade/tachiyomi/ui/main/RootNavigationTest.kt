package eu.kanade.tachiyomi.ui.main

import com.bluelinelabs.conductor.Router
import com.bluelinelabs.conductor.RouterTransaction
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler
import eu.kanade.tachiyomi.R
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RootNavigationTest {
    private fun transaction(id: Int? = null): RouterTransaction = mockk {
        every { tag() } returns id?.toString()
    }

    @Test
    fun `switching reuses existing screens and discards only child transactions`() {
        val library = transaction(R.id.nav_library)
        val browse = transaction(R.id.nav_browse)
        val recents = transaction(R.id.nav_recents)
        val router = mockk<Router>(relaxed = true)
        every { router.backstack } returns mutableListOf(library, browse, recents, transaction())

        router.selectTab(R.id.nav_library) { error("Library was already created") }

        verify { router.setBackstack(mutableListOf(browse, recents, library), any<SimpleSwapChangeHandler>()) }
        verify(exactly = 0) { router.saveInstanceState(any()) }
    }

    @Test
    fun `back navigation stops at the current tab`() {
        val library = transaction(R.id.nav_library)
        val browse = transaction(R.id.nav_browse)
        val details = transaction()
        val router = mockk<Router>(relaxed = true)
        every { router.backstack } returns mutableListOf(library, browse, details)
        assertEquals(listOf(browse, details), router.activeStack)
        router.popToActiveRoot()
        verify { router.popToTag(R.id.nav_browse.toString(), any<SimpleSwapChangeHandler>()) }
    }

    @Test
    fun `standalone routers keep their whole stack`() {
        val stack = mutableListOf(transaction(), transaction())
        val router = mockk<Router>()
        every { router.backstack } returns stack
        assertEquals(stack, router.activeStack)
    }
}
