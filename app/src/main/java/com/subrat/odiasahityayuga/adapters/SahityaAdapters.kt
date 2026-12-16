package com.subrat.odiasahityayuga.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.databinding.ItemAcademicCardBinding
import com.example.databinding.ItemArticleBlockBinding
import com.example.databinding.ItemBiogRowBinding
import com.example.databinding.ItemModuleTileBinding
import com.example.databinding.ItemPeriodCardBinding
import com.example.databinding.ItemWriterCardBinding
import com.subrat.odiasahityayuga.data.entities.LiteraryPeriodEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.domain.models.BiographyRow
import com.subrat.odiasahityayuga.utils.AcademicUtils

data class AcademicCardModel(
    val id: String,
    val badgePrimary: String,
    val badgeSecondary: String = "",
    val title: String,
    val subtitle: String = "",
    val body: String = "",
    val payload: Any? = null
)

data class ModuleTileModel(
    val id: String,
    @DrawableRes val iconRes: Int,
    val titleOdia: String,
    val subtitleOdia: String
)

class PeriodListAdapter(
    private val onClick: (LiteraryPeriodEntity) -> Unit
) : ListAdapter<LiteraryPeriodEntity, PeriodListAdapter.VH>(DIFF) {

    class VH(val binding: ItemPeriodCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemPeriodCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvPeriodNumber.text = "କ୍ରମ ${AcademicUtils.toOdiaDigits(item.orderIndex)}"
            tvCategoryBadge.text = item.categoryLabelOdia
            tvPeriodNameOdia.text = item.nameOdia
            tvPeriodSubMeta.text = "${item.nameEnglish} • ${item.timeRangeOdia}"
            tvPeriodSummary.text = item.summaryOdia
            root.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<LiteraryPeriodEntity>() {
            override fun areItemsTheSame(a: LiteraryPeriodEntity, b: LiteraryPeriodEntity) = a.id == b.id
            override fun areContentsTheSame(a: LiteraryPeriodEntity, b: LiteraryPeriodEntity) = a == b
        }
    }
}

class WriterListAdapter(
    private val onClick: (WriterEntity) -> Unit
) : ListAdapter<WriterEntity, WriterListAdapter.VH>(DIFF) {

    class VH(val binding: ItemWriterCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemWriterCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvWriterInitial.text = item.nameOdia.firstOrNull()?.toString() ?: "ଓ"
            tvWriterTitleBadge.text = item.literaryTitle.takeIf { it != "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ" }
                ?: item.periodNameOdia
            tvWriterNameOdia.text = item.nameOdia
            tvWriterMeta.text = "${item.nameEnglish} • ${item.lifespanOdia} • ${item.periodNameOdia}"
            tvWriterWorks.text = "ପ୍ରମୁଖ କୃତି: ${item.majorWorksSummary}"
            root.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<WriterEntity>() {
            override fun areItemsTheSame(a: WriterEntity, b: WriterEntity) = a.id == b.id
            override fun areContentsTheSame(a: WriterEntity, b: WriterEntity) = a == b
        }
    }
}

class AcademicCardAdapter(
    private val onClick: (AcademicCardModel) -> Unit,
    private val onLongClick: ((AcademicCardModel) -> Unit)? = null
) : ListAdapter<AcademicCardModel, AcademicCardAdapter.VH>(DIFF) {

    class VH(val binding: ItemAcademicCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemAcademicCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvBadgePrimary.text = item.badgePrimary
            tvBadgePrimary.visibility = if (item.badgePrimary.isNotBlank()) View.VISIBLE else View.GONE
            tvBadgeSecondary.text = item.badgeSecondary
            tvBadgeSecondary.visibility = if (item.badgeSecondary.isNotBlank()) View.VISIBLE else View.GONE
            tvTitle.text = item.title
            tvSubtitle.text = item.subtitle
            tvSubtitle.visibility = if (item.subtitle.isNotBlank()) View.VISIBLE else View.GONE
            tvBody.text = item.body
            tvBody.visibility = if (item.body.isNotBlank()) View.VISIBLE else View.GONE
            root.setOnClickListener { onClick(item) }
            if (onLongClick != null) {
                root.setOnLongClickListener {
                    onLongClick.invoke(item)
                    true
                }
            } else {
                root.setOnLongClickListener(null)
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AcademicCardModel>() {
            override fun areItemsTheSame(a: AcademicCardModel, b: AcademicCardModel) = a.id == b.id
            override fun areContentsTheSame(a: AcademicCardModel, b: AcademicCardModel) = a == b
        }
    }
}

class ModuleTileAdapter(
    private val onClick: (ModuleTileModel) -> Unit
) : ListAdapter<ModuleTileModel, ModuleTileAdapter.VH>(DIFF) {

    class VH(val binding: ItemModuleTileBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemModuleTileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            ivTileIcon.setImageResource(item.iconRes)
            tvTileTitle.text = item.titleOdia
            tvTileSubtitle.text = item.subtitleOdia
            root.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ModuleTileModel>() {
            override fun areItemsTheSame(a: ModuleTileModel, b: ModuleTileModel) = a.id == b.id
            override fun areContentsTheSame(a: ModuleTileModel, b: ModuleTileModel) = a == b
        }
    }
}

object AcademicSectionInflater {
    fun addSectionBlock(container: LinearLayout, heading: String, body: String) {
        if (body.isBlank()) return
        val binding = ItemArticleBlockBinding.inflate(LayoutInflater.from(container.context), container, false)
        binding.tvBlockHeading.text = heading
        binding.tvBlockBody.text = body
        container.addView(binding.root)
    }

    fun addBiographyTable(container: LinearLayout, rows: List<BiographyRow>) {
        if (rows.isEmpty()) return
        val inflater = LayoutInflater.from(container.context)
        val card = com.google.android.material.card.MaterialCardView(container.context).apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val dp16 = (16 * resources.displayMetrics.density).toInt()
            val dp6 = (6 * resources.displayMetrics.density).toInt()
            lp.setMargins(dp16, dp6, dp16, dp6)
            layoutParams = lp
            radius = 16 * resources.displayMetrics.density
            cardElevation = 1 * resources.displayMetrics.density
        }
        val inner = LinearLayout(container.context).apply {
            orientation = LinearLayout.VERTICAL
        }
        rows.forEachIndexed { idx, row ->
            val rowBinding = ItemBiogRowBinding.inflate(inflater, inner, false)
            rowBinding.tvBioLabel.text = row.label
            rowBinding.tvBioValue.text = row.value.ifBlank { "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ" }
            inner.addView(rowBinding.root)
            if (idx < rows.lastIndex) {
                val divider = View(container.context).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
                    setBackgroundColor(0x22000000)
                }
                inner.addView(divider)
            }
        }
        card.addView(inner)
        container.addView(card)
    }

    fun addSimpleClickableCard(
        container: LinearLayout,
        badge: String,
        title: String,
        subtitle: String,
        body: String,
        onClick: (() -> Unit)? = null
    ) {
        val binding = ItemAcademicCardBinding.inflate(LayoutInflater.from(container.context), container, false)
        binding.tvBadgePrimary.text = badge
        binding.tvBadgePrimary.visibility = if (badge.isNotBlank()) View.VISIBLE else View.GONE
        binding.tvTitle.text = title
        binding.tvSubtitle.text = subtitle
        binding.tvSubtitle.visibility = if (subtitle.isNotBlank()) View.VISIBLE else View.GONE
        binding.tvBody.text = body
        binding.tvBody.visibility = if (body.isNotBlank()) View.VISIBLE else View.GONE
        if (onClick != null) {
            binding.root.setOnClickListener { onClick() }
        }
        container.addView(binding.root)
    }
}
