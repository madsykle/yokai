package eu.kanade.tachiyomi.ui.download

import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.ItemTouchHelper
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.databinding.DownloadItemBinding
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.util.chapter.ChapterUtil.Companion.preferredChapterName
import yokai.i18n.MR
import yokai.util.lang.getString

/**
 * Class used to hold the data of a download.
 * All the elements from the layout file "download_item" are available in this class.
 *
 * @param view the inflated view for this holder.
 * @constructor creates a new download holder.
 */
class DownloadHolder(private val view: View, val adapter: DownloadAdapter) :
    BaseFlexibleViewHolder(view, adapter) {

    private val binding = DownloadItemBinding.bind(view)
    init {
        setDragHandleView(binding.reorder)
        binding.downloadMenu.setOnClickListener { it.post { showPopupMenu(it) } }
    }

    private lateinit var download: Download

    /**
     * Binds this holder with the given category.
     *
     * @param download The download to bind.
     */
    fun bind(download: Download) {
        this.download = download
        // Update the chapter name.
        binding.chapterTitle.text = download.chapter
            .preferredChapterName(itemView.context, download.manga, adapter.preferences)

        // Update the manga title
        binding.title.text = download.manga.title

        // Reset recycled progress before applying the current download.
        binding.downloadProgress.max = (download.pages?.size?.times(100) ?: 1).coerceAtLeast(1)
        binding.downloadProgress.progress = download.pageProgress
        notifyDownloadedPages()
        binding.downloadMenu.contentDescription =
            "${view.context.getString(MR.strings.more)} · ${download.manga.title} · ${binding.chapterTitle.text}"
    }

    /**
     * Updates the progress bar of the download.
     */
    fun notifyProgress() {
        val pages = download.pages ?: return
        binding.downloadProgress.max = (pages.size * 100).coerceAtLeast(1)
        binding.downloadProgress.setProgressCompat(download.pageProgress, true)
    }

    /**
     * Updates the text field of the number of downloaded pages.
     */
    fun notifyDownloadedPages() {
        val status = view.context.getString(
            when (download.status) {
                Download.State.DOWNLOADING -> MR.strings.downloading
                Download.State.DOWNLOADED -> MR.strings.downloaded
                Download.State.ERROR -> MR.strings.download_error
                else -> MR.strings.pending
            },
        )
        val pages = download.pages
        binding.downloadProgressText.text = if (pages.isNullOrEmpty()) {
            status
        } else {
            "$status · ${download.downloadedImages}/${pages.size}"
        }
        val color = view.context.getColor(
            if (download.status == Download.State.ERROR) {
                R.color.download_queue_error
            } else {
                R.color.download_queue_secondary
            },
        )
        binding.downloadProgressText.setTextColor(color)
    }

    override fun onActionStateChanged(position: Int, actionState: Int) {
        super.onActionStateChanged(position, actionState)
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
            binding.root.isDragged = true
        }
    }

    override fun onItemReleased(position: Int) {
        super.onItemReleased(position)
        adapter.downloadItemListener.onItemReleased(position)
        binding.root.isDragged = false
        binding.root.cardElevation = 0f
    }

    private fun showPopupMenu(view: View) {
        adapter.getItem(flexibleAdapterPosition) ?: return

        // Create a PopupMenu, giving it the clicked view for an anchor
        val popup = PopupMenu(view.context, view)

        // Inflate our menu resource into the PopupMenu's Menu
        popup.menuInflater.inflate(R.menu.download_single, popup.menu)

        popup.menu.findItem(R.id.move_to_top).isVisible = flexibleAdapterPosition != 0
        popup.menu.findItem(R.id.move_to_bottom).isVisible = flexibleAdapterPosition != adapter
            .itemCount - 1

        // Set a listener so we are notified if a menu item is clicked
        popup.setOnMenuItemClickListener { menuItem ->
            adapter.downloadItemListener.onMenuItemClick(flexibleAdapterPosition, menuItem)
            true
        }

        // Finally show the PopupMenu
        popup.show()
    }

    override fun getFrontView(): View {
        return binding.frontView
    }

    override fun getRearStartView(): View {
        return binding.startView
    }

    override fun getRearEndView(): View {
        return binding.endView
    }
}
