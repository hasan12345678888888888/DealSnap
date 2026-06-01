package com.HasanRaza.dealsnap

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.HasanRaza.dealsnap.databinding.ActivityFavoritesBinding

class FavoritesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFavoritesBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: SellerDealAdapter // Reusing the same adapter for simplicity
    private val favoritesList = mutableListOf<Deal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        loadFavorites()
    }

    private fun setupRecyclerView() {
        // In FavoritesActivity, 'onDeleteClick' will act as "Remove from Favorites"
        adapter = SellerDealAdapter(
            deals = favoritesList,
            onDeleteClick = { dealId -> removeFromFavorites(dealId) },
            onEditClick = { /* Editing not allowed in Favorites */ }
        )
        binding.rvFavorites.layoutManager = LinearLayoutManager(this)
        binding.rvFavorites.adapter = adapter
    }

    private fun loadFavorites() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users").document(userId).collection("favorites")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error loading favorites", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                val dealIds = snapshot?.documents?.map { it.id } ?: emptyList()
                if (dealIds.isEmpty()) {
                    adapter.updateList(emptyList())
                    return@addSnapshotListener
                }

                // Fetch deal details for each favorite ID
                val deals = mutableListOf<Deal>()
                var count = 0
                for (id in dealIds) {
                    db.collection("deals").document(id).get()
                        .addOnSuccessListener { doc ->
                            if (doc.exists()) {
                                deals.add(Deal(
                                    id = doc.id,
                                    title = doc.getString("title") ?: "",
                                    price = doc.getString("price") ?: "",
                                    category = doc.getString("category") ?: "",
                                    imageUrl = doc.getString("imageUrl") ?: "",
                                    description = doc.getString("description") ?: ""
                                ))
                            }
                            count++
                            if (count == dealIds.size) {
                                adapter.updateList(deals)
                            }
                        }
                        .addOnFailureListener {
                            count++
                            if (count == dealIds.size) {
                                adapter.updateList(deals)
                            }
                        }
                }
            }
    }

    private fun removeFromFavorites(dealId: String) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).collection("favorites").document(dealId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show()
            }
    }
}
