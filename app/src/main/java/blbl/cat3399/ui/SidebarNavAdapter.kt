package blbl.cat3399.ui

import android.content.res.ColorStateList
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import blbl.cat3399.R
import blbl.cat3399.core.log.AppLog
import blbl.cat3399.core.image.ImageLoader
import blbl.cat3399.core.image.ImageUrl
import blbl.cat3399.core.ui.ThemeColor
import blbl.cat3399.databinding.ItemSidebarNavBinding
import blbl.cat3399.databinding.ItemSidebarAccountBinding

class SidebarNavAdapter(
    private val onClick: (NavItem) -> Boolean,
    private val onAccountClick: (AccountItem) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    data class NavItem(
        val id: Int,
        val title: String,
        val iconRes: Int,
    )

    data class AccountItem(
        val id: String?,
        val name: String,
        val avatarUrl: String?,
        val isActive: Boolean,
        val isLogin: Boolean = false,
    )

    private val items = ArrayList<NavItem>()
    private var accounts: List<AccountItem> = emptyList()
    private var selectedId: Int = ID_HOME
    private var showLabelsAlways: Boolean = false

    val firstNavPosition: Int get() = accounts.size

    fun submitAccounts(accounts: List<AccountItem>) {
        if (this.accounts == accounts) return
        this.accounts = accounts
        notifyDataSetChanged()
    }

    fun accountAt(position: Int): AccountItem? = accounts.getOrNull(position)

    fun submit(list: List<NavItem>, selectedId: Int) {
        items.clear()
        items.addAll(list)
        this.selectedId = selectedId
        notifyDataSetChanged()
    }

    fun setShowLabelsAlways(enabled: Boolean) {
        if (showLabelsAlways == enabled) return
        showLabelsAlways = enabled
        notifyDataSetChanged()
    }

    fun select(id: Int, trigger: Boolean) {
        if (selectedId == id) {
            if (trigger) items.firstOrNull { it.id == id }?.let { onClick(it) }
            return
        }
        val prevId = selectedId
        selectedId = id
        AppLog.d(
            "Nav",
            "select prev=$prevId new=$id trigger=$trigger t=${SystemClock.uptimeMillis()}",
        )

        val prevPos = navPosition(prevId)
        val newPos = navPosition(id)
        if (prevPos >= 0) notifyItemChanged(prevPos)
        if (newPos >= 0) notifyItemChanged(newPos)

        if (trigger) items.firstOrNull { it.id == id }?.let { onClick(it) }
    }

    private fun navPosition(id: Int): Int {
        val position = items.indexOfFirst { it.id == id }
        return if (position < 0) position else firstNavPosition + position
    }

    fun selectedAdapterPosition(): Int = navPosition(selectedId)

    fun selectedNavId(): Int = selectedId

    fun matches(
        list: List<NavItem>,
        selectedId: Int,
    ): Boolean = items == list && this.selectedId == selectedId

    override fun getItemViewType(position: Int): Int = if (position < firstNavPosition) TYPE_ACCOUNT else TYPE_NAV

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_ACCOUNT) {
            AccountVh(ItemSidebarAccountBinding.inflate(inflater, parent, false))
        } else {
            Vh(ItemSidebarNavBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is AccountVh) {
            val account = accounts[position]
            holder.bind(account) { onAccountClick(account) }
            return
        }
        holder as Vh
        val item = items[position - firstNavPosition]
        val selected = item.id == selectedId
        AppLog.d(
            "Nav",
            "bind pos=$position id=${item.id} selected=$selected labels=$showLabelsAlways t=${SystemClock.uptimeMillis()}",
        )
        holder.bind(item, selected, showLabelsAlways) {
            val handled = onClick(item)
            if (handled) select(item.id, trigger = false)
        }
    }

    override fun getItemCount(): Int = firstNavPosition + items.size

    fun focus(viewHolder: RecyclerView.ViewHolder): Boolean =
        if (viewHolder is AccountVh) viewHolder.focus() else viewHolder.itemView.requestFocus()

    private class AccountVh(private val binding: ItemSidebarAccountBinding) : RecyclerView.ViewHolder(binding.root) {
        fun focus(): Boolean = if (binding.login.visibility == View.VISIBLE) {
            binding.login.requestFocus()
        } else {
            binding.avatar.requestFocus()
        }

        fun bind(item: AccountItem, onClick: () -> Unit) {
            binding.login.visibility = if (item.isLogin) View.VISIBLE else View.GONE
            binding.avatar.visibility = if (item.isLogin) View.GONE else View.VISIBLE
            binding.login.setOnClickListener { onClick() }
            binding.avatar.setOnClickListener { onClick() }
            binding.avatar.contentDescription = item.name
            binding.avatar.colorFilter = if (item.isActive) null else grayscale
            if (!item.isLogin) ImageLoader.loadInto(binding.avatar, ImageUrl.avatar(item.avatarUrl))
        }
    }

    class Vh(private val binding: ItemSidebarNavBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: NavItem,
            selected: Boolean,
            showLabelsAlways: Boolean,
            onClick: () -> Unit,
        ) {
            binding.ivIcon.setImageResource(item.iconRes)
            binding.tvLabel.text = item.title
            binding.tvLabel.visibility = if (showLabelsAlways || selected) View.VISIBLE else View.GONE
            val ctx = binding.root.context
            binding.card.setCardBackgroundColor(
                if (selected) ThemeColor.resolve(ctx, R.attr.blblAccentContainer, R.color.blbl_surface) else 0x00000000,
            )
            binding.card.isSelected = selected
            val iconTint =
                if (selected) {
                    ThemeColor.resolve(ctx, R.attr.blblAccent, R.color.blbl_purple)
                } else {
                    ThemeColor.resolve(ctx, R.attr.blblOnPageBackdropSecondary, R.color.blbl_text_secondary)
                }
            binding.ivIcon.imageTintList = ColorStateList.valueOf(iconTint)

            val heightRes =
                when {
                    showLabelsAlways -> R.dimen.sidebar_nav_item_height_labeled
                    selected -> R.dimen.sidebar_nav_item_height_selected
                    else -> R.dimen.sidebar_nav_item_height_default
                }
            val heightPx = binding.root.resources.getDimensionPixelSize(heightRes).coerceAtLeast(1)
            val lp = binding.card.layoutParams
            if (lp.height != heightPx) {
                lp.height = heightPx
                binding.card.layoutParams = lp
            }
            binding.root.setOnClickListener { onClick() }
        }
    }

    companion object {
        private const val TYPE_NAV = 0
        private const val TYPE_ACCOUNT = 1
        private val grayscale = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        const val ID_SEARCH = 0
        const val ID_HOME = 1
        const val ID_CATEGORY = 2
        const val ID_DYNAMIC = 3
        const val ID_LIVE = 4
        const val ID_MY = 5
        const val ID_CUSTOM = 6
    }
}
