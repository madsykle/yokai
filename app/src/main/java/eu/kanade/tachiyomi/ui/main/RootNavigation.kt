package eu.kanade.tachiyomi.ui.main

import android.os.Bundle
import com.bluelinelabs.conductor.Router
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler

internal fun Router.saveRootState(): Bundle {
    popToRoot(SimpleSwapChangeHandler())
    return Bundle().also(::saveInstanceState)
}

internal fun Router.restoreRootState(state: Bundle) {
    // Destroy the outgoing controllers before restoring; bundles never retain their views.
    setBackstack(emptyList(), SimpleSwapChangeHandler())
    restoreInstanceState(state)
    rebindIfNeeded()
}
