package eu.kanade.tachiyomi.ui.main

import android.os.Bundle
import com.bluelinelabs.conductor.Router
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkAll
import io.mockk.verifyOrder
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class RootNavigationTest {
    @AfterEach
    fun tearDown() = unmockkAll()

    @Test
    fun `root state is saved only after child stack is popped`() {
        mockkConstructor(Bundle::class)
        val router = mockk<Router>(relaxed = true)
        val state = router.saveRootState()

        verifyOrder {
            router.popToRoot(any<SimpleSwapChangeHandler>())
            router.saveInstanceState(state)
        }
    }

    @Test
    fun `restoring a tab destroys old controllers before restoring and rebinding`() {
        val router = mockk<Router>(relaxed = true)
        val state = mockk<Bundle>()

        router.restoreRootState(state)

        verifyOrder {
            router.setBackstack(emptyList(), any<SimpleSwapChangeHandler>())
            router.restoreInstanceState(state)
            router.rebindIfNeeded()
        }
    }
}
