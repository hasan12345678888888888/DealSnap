package com.HasanRaza.dealsnap

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.HasanRaza.dealsnap.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMainBinding
    private var googleMap: GoogleMap? = null
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private lateinit var db: FirebaseFirestore
    private var isFirstLoad = true

    private val allDeals = mutableListOf<DealData>()
    private val markers = mutableListOf<Marker>()

    data class DealData(
        val id: String,
        val title: String,
        val category: String,
        val lat: Double,
        val lng: Double
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            db = FirebaseFirestore.getInstance()
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

            createNotificationChannel()

            val mapFragment = supportFragmentManager
                .findFragmentById(R.id.mapFragment) as? SupportMapFragment
            mapFragment?.getMapAsync(this)

            setupUIListeners()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
            
        } catch (e: Exception) {
            Log.e("DealSnap", "Error: ${e.message}")
        }
    }

    private fun setupUIListeners() {
        binding.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnDashboard.setOnClickListener {
            startActivity(Intent(this, SellerDashboardActivity::class.java))
        }

        binding.btnFavorites.setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
        }

        binding.fabPostDeal.setOnClickListener {
            startActivity(Intent(this, PostDealActivity::class.java))
        }

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Category Filter logic
        binding.chipGroupCategories.setOnCheckedStateChangeListener { group, checkedIds ->
            filterDeals()
        }

        // Search logic
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filterDeals()
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                filterDeals()
                return true
            }
        })
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap?.isMyLocationEnabled = true
            moveToUserLocation()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
        }

        listenForDeals()

        googleMap?.setOnMarkerClickListener { marker ->
            val dealId = marker.tag as? String
            if (dealId != null) {
                openDealDetail(dealId)
            }
            true
        }
    }

    private fun listenForDeals() {
        db.collection("deals")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                allDeals.clear()
                for (doc in snapshot.documents) {
                    val title = doc.getString("title") ?: "Deal"
                    val category = doc.getString("category") ?: ""
                    val lat = doc.getDouble("lat") ?: continue
                    val lng = doc.getDouble("lng") ?: continue
                    
                    val deal = DealData(doc.id, title, category, lat, lng)
                    allDeals.add(deal)
                }
                
                // Show only if it's a new addition for global broadcast (simple check)
                snapshot.documentChanges.forEach { dc ->
                    if (dc.type == com.google.firebase.firestore.DocumentChange.Type.ADDED && !isFirstLoad) {
                         val title = dc.document.getString("title") ?: "Deal"
                         val lat = dc.document.getDouble("lat") ?: 0.0
                         val lng = dc.document.getDouble("lng") ?: 0.0
                         triggerBroadcastUI(title, LatLng(lat, lng), dc.document.id)
                         checkNearbyAndNotify(title, LatLng(lat, lng), dc.document.id)
                    }
                }
                
                isFirstLoad = false
                filterDeals()
            }
    }

    private fun filterDeals() {
        val query = binding.searchView.query.toString().lowercase()
        val selectedChipId = binding.chipGroupCategories.checkedChipId
        val selectedCategory = when (selectedChipId) {
            R.id.chipFood -> "Food"
            R.id.chipElectronics -> "Electronics"
            R.id.chipFashion -> "Fashion"
            else -> "All"
        }

        googleMap?.clear()
        markers.clear()

        for (deal in allDeals) {
            val titleMatches = deal.title.lowercase().contains(query)
            val categoryMatches = selectedCategory == "All" || deal.category.equals(selectedCategory, ignoreCase = true)

            if (titleMatches && categoryMatches) {
                val marker = googleMap?.addMarker(
                    MarkerOptions().position(LatLng(deal.lat, deal.lng)).title(deal.title)
                )
                marker?.tag = deal.id
                marker?.let { markers.add(it) }
            }
        }
    }

    private fun checkNearbyAndNotify(title: String, dealPos: LatLng, dealId: String) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return

        fusedLocationClient?.lastLocation?.addOnSuccessListener { userLoc ->
            if (userLoc != null) {
                val results = FloatArray(1)
                Location.distanceBetween(userLoc.latitude, userLoc.longitude, dealPos.latitude, dealPos.longitude, results)
                val distanceInMeters = results[0]

                if (distanceInMeters < 10000) { 
                    showSystemNotification(title, dealId)
                }
            }
        }
    }

    private fun triggerBroadcastUI(title: String, position: LatLng, dealId: String) {
        binding.tvBroadcastMessage.text = "🚀 GLOBAL LIVE: $title just posted!"
        binding.broadcastCard.visibility = View.VISIBLE
        binding.broadcastCard.alpha = 0f
        binding.broadcastCard.setOnClickListener { openDealDetail(dealId) }
        binding.broadcastCard.animate().alpha(1f).setDuration(600).start()

        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))

        Handler(Looper.getMainLooper()).postDelayed({
            binding.broadcastCard.animate().alpha(0f).setDuration(600).withEndAction {
                binding.broadcastCard.visibility = View.GONE
            }.start()
        }, 7000)
    }

    private fun showSystemNotification(title: String, dealId: String) {
        val intent = Intent(this, DealDetailActivity::class.java).apply {
            putExtra("dealId", dealId)
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, 
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val builder = NotificationCompat.Builder(this, "deals_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("New Deal Nearby! 📍")
            .setContentText("$title is available close to you.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), builder.build())
        } catch (e: SecurityException) {
            Log.e("DealSnap", "Notification permission missing")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("deals_channel", "Nearby Deals", NotificationManager.IMPORTANCE_HIGH)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun openDealDetail(dealId: String) {
        val intent = Intent(this, DealDetailActivity::class.java)
        intent.putExtra("dealId", dealId)
        startActivity(intent)
    }

    private fun moveToUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        fusedLocationClient?.lastLocation?.addOnSuccessListener { location ->
            location?.let {
                val userLatLng = LatLng(it.latitude, it.longitude)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 12f))
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == 100) moveToUserLocation()
        }
    }
}
