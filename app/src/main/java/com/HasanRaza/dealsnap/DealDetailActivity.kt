package com.HasanRaza.dealsnap

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.HasanRaza.dealsnap.databinding.ActivityDealDetailBinding

class DealDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDealDetailBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var isFavorite = false
    private var currentDealId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDealDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        currentDealId = intent.getStringExtra("dealId")
        if (currentDealId == null) {
            Toast.makeText(this, "Deal ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadDealDetail(currentDealId!!)
        checkIfFavorite(currentDealId!!)

        binding.btnFavorite.setOnClickListener {
            toggleFavorite(currentDealId!!)
        }
    }

    private fun loadDealDetail(dealId: String) {
        db.collection("deals").document(dealId)
            .get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    Toast.makeText(this, "Deal not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                binding.tvTitle.text = doc.getString("title") ?: ""
                binding.tvPrice.text = "Rs. ${doc.getString("price") ?: ""}"
                binding.tvCategory.text = doc.getString("category") ?: ""
                binding.tvDescription.text = doc.getString("description") ?: ""
                binding.tvSeller.text = "Posted by: ${doc.getString("sellerEmail") ?: ""}"

                val imageUrl = doc.getString("imageUrl") ?: ""
                if (imageUrl.isNotEmpty()) {
                    Glide.with(this)
                        .load(imageUrl)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(binding.ivPhoto)
                }
            }
    }

    private fun checkIfFavorite(dealId: String) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).collection("favorites").document(dealId)
            .get()
            .addOnSuccessListener { doc ->
                isFavorite = doc.exists()
                updateFavoriteIcon()
            }
    }

    private fun toggleFavorite(dealId: String) {
        val userId = auth.currentUser?.uid ?: return
        val favRef = db.collection("users").document(userId).collection("favorites").document(dealId)

        if (isFavorite) {
            favRef.delete().addOnSuccessListener {
                isFavorite = false
                updateFavoriteIcon()
                Toast.makeText(this, "Removed from Favorites", Toast.LENGTH_SHORT).show()
            }
        } else {
            val favData = hashMapOf(
                "dealId" to dealId,
                "timestamp" to Timestamp.now()
            )
            favRef.set(favData).addOnSuccessListener {
                isFavorite = true
                updateFavoriteIcon()
                Toast.makeText(this, "Added to Favorites", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateFavoriteIcon() {
        val icon = if (isFavorite) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off
        binding.btnFavorite.setImageResource(icon)
    }
}
