package eu.kanade.tachiyomi.ui.source

import android.content.res.ColorStateList
import android.view.View
import androidx.core.view.isVisible
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import eu.kanade.tachiyomi.R
import yokai.i18n.MR
import yokai.util.lang.getString
import eu.kanade.tachiyomi.databinding.SourceItemBinding
import eu.kanade.tachiyomi.source.LocalSource
import eu.kanade.tachiyomi.source.icon
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.compatToolTipText
import android.R as AR

class SourceHolder(view: View, val adapter: SourceAdapter) :
    BaseFlexibleViewHolder(view, adapter) {

    val binding = SourceItemBinding.bind(view)

    init {
        binding.sourcePin.setOnClickListener {
            adapter.sourceListener.onPinClick(flexibleAdapterPosition)
        }
        binding.sourceLatest.setOnClickListener {
            adapter.sourceListener.onLatestClick(flexibleAdapterPosition)
        }
    }

    fun bind(item: SourceItem) {
        val source = item.source
        val position = flexibleAdapterPosition
        val previous = if (position > 0) adapter.getItem(position - 1) as? SourceItem else null
        val next = if (position + 1 < adapter.itemCount) adapter.getItem(position + 1) as? SourceItem else null
        val first = previous == null || previous.header != item.header
        val last = next == null || next.header != item.header
        val radius = itemView.resources.getDimension(R.dimen.oboro_panel_radius)
        binding.card.background = MaterialShapeDrawable(
            ShapeAppearanceModel.builder()
                .setTopLeftCornerSize(if (first) radius else 0f)
                .setTopRightCornerSize(if (first) radius else 0f)
                .setBottomLeftCornerSize(if (last) radius else 0f)
                .setBottomRightCornerSize(if (last) radius else 0f)
                .build(),
        ).apply {
            fillColor = ColorStateList.valueOf(itemView.context.getResourceColor(R.attr.colorSurface))
        }
        val top = if (item.header == null) itemView.resources.getDimensionPixelSize(R.dimen.oboro_gutter) else 0
        val params = itemView.layoutParams as? android.view.ViewGroup.MarginLayoutParams
        if (params != null && params.topMargin != top) {
            params.topMargin = top
            itemView.layoutParams = params
        }
        binding.sourceDivider.isVisible = !last
        binding.card.clipToOutline = true
        itemView.background = binding.card.background.constantState?.newDrawable()
        itemView.clipToOutline = true

        val underPinnedSection = item.header?.code?.equals(SourcePresenter.PINNED_KEY) ?: false
        val isPinned = item.isPinned ?: underPinnedSection
        val sourceName = source.name
        binding.title.text = sourceName
        binding.sourceLanguage.isVisible = source.id != LocalSource.ID && source.lang.isNotBlank()
        binding.sourceLanguage.text = if (binding.sourceLanguage.isVisible) {
            LocaleHelper.getLocalizedDisplayName(source.lang)
        } else {
            null
        }

        binding.sourcePin.apply {
            isVisible = item.header != null
            imageTintList = ColorStateList.valueOf(
                context.getResourceColor(
                    if (isPinned) {
                        R.attr.colorSecondary
                    } else {
                        AR.attr.textColorSecondary
                    },
                ),
            )
            contentDescription = context.getString(if (isPinned) MR.strings.unpin else MR.strings.pin)
            compatToolTipText = contentDescription
            setImageResource(
                if (isPinned) {
                    R.drawable.ic_pin_24dp
                } else {
                    R.drawable.ic_pin_outline_24dp
                },
            )
        }

        // Bind synchronously so a recycled row cannot receive the previous source's icon.
        val icon = if (source.id == LocalSource.ID) null else source.icon()
        when {
            icon != null -> binding.sourceImage.setImageDrawable(icon)
            source.id == LocalSource.ID -> binding.sourceImage.setImageResource(R.drawable.oboro_folder)
            else -> binding.sourceImage.setImageResource(R.drawable.ic_browse_outline_24dp)
        }
        binding.sourceLatest.contentDescription = "${binding.sourceLatest.text} · $sourceName"
        binding.sourcePin.contentDescription = "${binding.sourcePin.contentDescription} · $sourceName"
        binding.sourceLatest.isVisible = source.supportsLatest
    }

    override fun getFrontView(): View {
        return binding.card
    }

    override fun getRearStartView(): View {
        return binding.startView
    }

    override fun getRearEndView(): View {
        return binding.endView
    }
}
