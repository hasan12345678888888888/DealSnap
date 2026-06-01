package com.HasanRaza.dealsnap

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.HasanRaza.dealsnap.databinding.ItemSellerDealBinding

data class Deal(
    val id: String = "",
    val title: String = "",
    val price: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val description: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0
)

class SellerDealAdapter(
    private var deals: MutableList<Deal>,
    private val onDeleteClick: (String) -> Unit,
    private val onEditClick: (Deal) -> Unit
) : RecyclerView.Adapter<SellerDealAdapter.DealViewHolder>() {

    class DealViewHolder(val binding: ItemSellerDealBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DealViewHolder {
        val binding = ItemSellerDealBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DealViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DealViewHolder, position: Int) {
        val deal = deals[position]
        holder.binding.tvDealTitle.text = deal.title
        holder.binding.tvDealPrice.text = "Rs. ${deal.price}"
        holder.binding.tvDealCategory.text = deal.category

        Glide.with(holder.itemView.context)
            .load(deal.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.binding.ivDealImage)

        holder.binding.btnDeleteDeal.setOnClickListener {
            onDeleteClick(deal.id)
        }

        holder.binding.btnEditDeal.setOnClickListener {
            onEditClick(deal)
        }
    }

    override fun getItemCount(): Int = deals.size

    fun updateList(newList: List<Deal>) {
        deals.clear()
        deals.addAll(newList)
        notifyDataSetChanged()
    }
}
