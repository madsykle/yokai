package eu.kanade.tachiyomi.ui.main

import com.bluelinelabs.conductor.Controller
import com.bluelinelabs.conductor.Router
import com.bluelinelabs.conductor.RouterTransaction
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler
import eu.kanade.tachiyomi.R

private fun RouterTransaction.isTab(): Boolean = when (tag()?.toIntOrNull()) {
    R.id.nav_library, R.id.nav_recents, R.id.nav_browse -> true
    else -> false
}

// Detached tabs stay below the current tab. Only screens above it are Back destinations.
internal val Router.activeStack: List<RouterTransaction>
    get() {
        val stack = backstack
        val root = stack.indexOfLast { it.isTab() }
        return if (root > 0) stack.subList(root, stack.size) else stack
    }

internal fun Router.popToActiveRoot() {
    val root = activeStack.firstOrNull() ?: return
    if (root.isTab()) popToTag(requireNotNull(root.tag()), SimpleSwapChangeHandler())
    else popToRoot(SimpleSwapChangeHandler())
}

internal fun Router.selectTab(id: Int, create: () -> Controller) {
    val tabs = backstack.filter { it.isTab() }
    val target = tabs.firstOrNull { it.tag() == id.toString() }
        ?: RouterTransaction.with(create())
            .pushChangeHandler(SimpleSwapChangeHandler())
            .popChangeHandler(SimpleSwapChangeHandler())
            .tag(id.toString())
    // Conductor retains transactions still in the new stack and destroys only child screens.
    setBackstack(tabs.filterNot { it === target } + target, SimpleSwapChangeHandler())
}
