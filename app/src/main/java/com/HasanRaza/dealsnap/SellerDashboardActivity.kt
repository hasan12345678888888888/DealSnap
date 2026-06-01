package com.HasanRaza.dealsnap

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.HasanRaza.dealsnap.databinding.ActivitySellerDashboardBinding

class SellerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerDashboardBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: SellerDealAdapter
    private val myDealsList = mutableListOf<Deal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        loadMyDeals()
    }

    private fun setupRecyclerView() {
        adapter = SellerDealAdapter(
            deals = myDealsList,
            onDeleteClick = { dealId -> showDeleteDialog(dealId) },
            onEditClick = { deal -> showEditDialog(deal) }
        )
        binding.rvMyDeals.layoutManager = LinearLayoutManager(this)
        binding.rvMyDeals.adapter = adapter
    }

    private fun loadMyDeals() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("deals")
            .whereEqualTo("sellerId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error loading deals", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                val deals = snapshot?.documents?.map { doc ->
                    Deal(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        price = doc.getString("price") ?: "",
                        category = doc.getString("category") ?: "",
                        imageUrl = doc.getString("imageUrl") ?: "",
                        description = doc.getString("description") ?: ""
                    )
                } ?: emptyList()

                adapter.updateList(deals)
            }
    }

    private fun showDeleteDialog(dealId: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Deal")
            .setMessage("Are you sure you want to delete this deal?")
            .setPositiveButton("Delete") { _, _ ->
                deleteDeal(dealId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog(deal: Deal) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_deal, null)
        val etTitle = dialogView.findViewById<EditText>(R.id.etEditTitle)
        val etPrice = dialogView.findViewById<EditText>(R.id.etEditPrice)

        etTitle.setText(deal.title)
        etPrice.setText(deal.price)

        AlertDialog.Builder(this)
            .setTitle("Edit Deal")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val newTitle = etTitle.text.toString()
                val newPrice = etPrice.text.toString()
                if (newTitle.isNotEmpty() && newPrice.isNotEmpty()) {
                    updateDeal(deal.id, newTitle, newPrice)
                } else {
                    Toast.makeText(this, "Fields cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateDeal(dealId: String, title: String, price: String) {
        val updates = mapOf(
            "title" to title,
            "price" to price
        )
        db.collection("deals").document(dealId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Deal updated successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deleteDeal(dealId: String) {
        db.collection("deals").document(dealId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Deal deleted", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
