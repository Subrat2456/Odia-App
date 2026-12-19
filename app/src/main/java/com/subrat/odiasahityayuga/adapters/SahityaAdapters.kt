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

    var showEnglishSubtitles: Boolean = true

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
            tvPeriodSubMeta.text = if (showEnglishSubtitles && item.nameEnglish.isNotBlank()) {
                "${item.nameEnglish} • ${item.timeRangeOdia}"
            } else {
                item.timeRangeOdia
            }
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

    var showEnglishSubtitles: Boolean = true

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
            tvWriterMeta.text = if (showEnglishSubtitles && item.nameEnglish.isNotBlank()) {
                "${item.nameEnglish} • ${item.lifespanOdia} • ${item.periodNameOdia}"
            } else {
                "${item.lifespanOdia} • ${item.periodNameOdia}"
            }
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
            binding.ivCardChevron.visibility = View.VISIBLE
            binding.root.setOnClickListener { onClick() }
        } else {
            binding.ivCardChevron.visibility = View.GONE
            binding.root.isClickable = false
            binding.root.isFocusable = false
        }
        container.addView(binding.root)
    }

    fun addKeyValueTable(
        container: LinearLayout,
        heading: String,
        rows: List<Pair<String, String>>
    ) {
        val cleanRows = rows.filter { it.second.isNotBlank() }
        if (cleanRows.isEmpty()) return
        if (heading.isNotBlank()) {
            val header = TextView(container.context).apply {
                text = heading
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                val dp16 = (16 * resources.displayMetrics.density).toInt()
                val dp10 = (10 * resources.displayMetrics.density).toInt()
                val dp4 = (4 * resources.displayMetrics.density).toInt()
                setPadding(dp16, dp10, dp16, dp4)
            }
            container.addView(header)
        }
        addBiographyTable(container, cleanRows.map { BiographyRow(it.first, it.second) })
    }

    fun addInteractiveExerciseCard(
        container: LinearLayout,
        number: Int,
        question: String,
        answer: String,
        explanation: String
    ) {
        val ctx = container.context
        val d = ctx.resources.displayMetrics.density
        val card = com.google.android.material.card.MaterialCardView(ctx).apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins((16 * d).toInt(), (6 * d).toInt(), (16 * d).toInt(), (6 * d).toInt())
            layoutParams = lp
            radius = 16 * d
            cardElevation = 1 * d
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val p = (16 * d).toInt()
            setPadding(p, p, p, p)
        }
        val tvQ = TextView(ctx).apply {
            text = "ଅଭ୍ୟାସ ${AcademicUtils.toOdiaDigits(number)}: $question"
            textSize = 15.5f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setLineSpacing(0f, 1.3f)
        }
        val tvAns = TextView(ctx).apply {
            text = buildString {
                append("ଉତ୍ତର: $answer")
                if (explanation.isNotBlank()) append("\n\nବ୍ୟାଖ୍ୟା: $explanation")
            }
            textSize = 14f
            setLineSpacing(0f, 1.35f)
            setPadding(0, (10 * d).toInt(), 0, (4 * d).toInt())
            visibility = View.GONE
        }
        val btnToggle = com.google.android.material.button.MaterialButton(
            ctx,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = (10 * d).toInt()
            layoutParams = lp
            minHeight = (48 * d).toInt()
            text = "ଉତ୍ତର ଓ ବ୍ୟାଖ୍ୟା ଦେଖନ୍ତୁ"
            setOnClickListener {
                val show = tvAns.visibility != View.VISIBLE
                tvAns.visibility = if (show) View.VISIBLE else View.GONE
                text = if (show) "ଉତ୍ତର ଲୁଚାନ୍ତୁ" else "ଉତ୍ତର ଓ ବ୍ୟାଖ୍ୟା ଦେଖନ୍ତୁ"
            }
        }
        inner.addView(tvQ)
        inner.addView(btnToggle)
        inner.addView(tvAns)
        card.addView(inner)
        container.addView(card)
    }

    fun addSelectableOptionCard(
        container: LinearLayout,
        optionLabel: String,
        optionText: String,
        isRevealedCorrect: Boolean? = null,
        isSelectedWrong: Boolean = false,
        onClick: () -> Unit
    ) {
        val ctx = container.context
        val d = ctx.resources.displayMetrics.density
        val card = com.google.android.material.card.MaterialCardView(ctx).apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins((16 * d).toInt(), (5 * d).toInt(), (16 * d).toInt(), (5 * d).toInt())
            layoutParams = lp
            radius = 14 * d
            cardElevation = 1 * d
            isClickable = true
            isFocusable = true
            when {
                isRevealedCorrect == true -> {
                    setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(ctx, com.example.R.color.teal_container))
                    strokeColor = androidx.core.content.ContextCompat.getColor(ctx, com.example.R.color.status_correct)
                    strokeWidth = (2 * d).toInt()
                }
                isSelectedWrong -> {
                    setCardBackgroundColor(0x1AB3261E)
                    strokeColor = androidx.core.content.ContextCompat.getColor(ctx, com.example.R.color.status_wrong)
                    strokeWidth = (2 * d).toInt()
                }
            }
            setOnClickListener { onClick() }
        }
        val tv = TextView(ctx).apply {
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
            minHeight = (48 * d).toInt()
            gravity = android.view.Gravity.CENTER_VERTICAL
            textSize = 15f
            setLineSpacing(0f, 1.3f)
            val suffix = when {
                isRevealedCorrect == true -> "  ✓ (ସଠିକ୍)"
                isSelectedWrong -> "  ✗"
                else -> ""
            }
            text = "($optionLabel) $optionText$suffix"
        }
        card.addView(tv)
        container.addView(card)
    }
}
