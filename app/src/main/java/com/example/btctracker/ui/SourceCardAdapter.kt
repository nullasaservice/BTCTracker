package com.example.btctracker.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.btctracker.R
import com.example.btctracker.network.PriceData
import com.example.btctracker.repository.SourceBalance
import com.example.btctracker.repository.SourceKind
import com.example.btctracker.repository.SourceStatus
import com.google.android.material.color.MaterialColors

class SourceCardAdapter(
    private val onConfigure: () -> Unit
) : RecyclerView.Adapter<SourceCardAdapter.Holder>() {

    private var sources: List<SourceBalance> = emptyList()
    private var prices: PriceData? = null

    var balancesHidden = false
        set(value) {
            field = value
            // A payload rebinds the existing pages in place, so the pager keeps its position.
            notifyItemRangeChanged(0, itemCount, PRIVACY_PAYLOAD)
        }

    fun submit(sources: List<SourceBalance>, prices: PriceData) {
        this.sources = sources
        this.prices = prices
        notifyDataSetChanged()
    }

    override fun getItemCount() = sources.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_source_card, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(sources[position], prices!!)
    }

    inner class Holder(view: View) : RecyclerView.ViewHolder(view) {

        private val content: View = view.findViewById(R.id.cardContent)
        private val title: TextView = view.findViewById(R.id.txtTitle)
        private val subtitle: TextView = view.findViewById(R.id.txtSubtitle)
        private val balance: TextView = view.findViewById(R.id.txtBalance)
        private val fiatUsd: TextView = view.findViewById(R.id.txtFiatUsd)
        private val fiatEur: TextView = view.findViewById(R.id.txtFiatEur)
        private val status: TextView = view.findViewById(R.id.txtStatus)

        fun bind(source: SourceBalance, prices: PriceData) {

            title.text = source.title
            subtitle.text = source.subtitle
            subtitle.visibility = if (source.subtitle == null) View.GONE else View.VISIBLE

            when (val s = source.status) {

                is SourceStatus.Ok -> {
                    balance.text = Format.btc(s.btc)
                    fiatUsd.text = Format.fiat(s.btc * prices.btcUsd, "USD")
                    fiatEur.text = Format.fiat(s.btc * prices.btcEur, "EUR")
                    setStatus(null, com.google.android.material.R.attr.colorOnSurfaceVariant)
                    setClickable(false)
                }

                SourceStatus.NotConfigured -> {
                    showEmptyBalance()
                    val hint =
                        if (source.kind == SourceKind.WALLET) "Tap to add a wallet address"
                        else "Tap to add API keys"
                    setStatus(hint, com.google.android.material.R.attr.colorPrimary)
                    setClickable(true)
                }

                is SourceStatus.Failed -> {
                    showEmptyBalance()
                    setStatus(s.message, com.google.android.material.R.attr.colorError)
                    setClickable(false)
                }
            }

            applyPrivacy()
        }

        // Blur the whole card on Android 12+; older versions have no blur, so mask the numbers.
        private fun applyPrivacy() {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val radius = itemView.resources.getDimension(R.dimen.balance_blur_radius)
                content.setRenderEffect(
                    if (balancesHidden) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.DECAL)
                    else null
                )
            } else if (balancesHidden) {
                listOf(subtitle, balance, fiatUsd, fiatEur)
                    .filter { !it.text.isNullOrEmpty() }
                    .forEach { it.text = MASK }
            }
        }

        private fun showEmptyBalance() {
            balance.text = "—"
            fiatUsd.text = null
            fiatEur.text = null
        }

        private fun setStatus(text: String?, colorAttr: Int) {
            status.text = text
            status.visibility = if (text == null) View.GONE else View.VISIBLE
            status.setTextColor(MaterialColors.getColor(status, colorAttr))
        }

        private fun setClickable(clickable: Boolean) {
            if (clickable) itemView.setOnClickListener { onConfigure() }
            else itemView.setOnClickListener(null)
            itemView.isClickable = clickable
        }
    }

    private companion object {
        const val MASK = "•••••"
        const val PRIVACY_PAYLOAD = "privacy"
    }
}
