package com.HasanRaza.dealsnap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.HasanRaza.dealsnap.databinding.ActivityPostDealBinding
import java.io.File
import java.util.UUID

class PostDealActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityPostDealBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var selectedImageUri: Uri? = null  
    private var cameraImageUri: Uri? = null    
    private var mGoogleMap: GoogleMap? = null
    private var selectedLatLng: LatLng? = null 

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedImageUri = it
            binding.ivDealPhoto.setImageURI(it)
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            cameraImageUri?.let {
                selectedImageUri = it
                binding.ivDealPhoto.setImageURI(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPostDealBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        initCloudinary()

        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapSelectFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        binding.btnGallery.setOnClickListener { galleryLauncher.launch("image/*") }

        binding.btnCamera.setOnClickListener {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 200)
            }
        }

        binding.btnPostDeal.setOnClickListener {
            val title = binding.etTitle.text.toString().trim()
            val price = binding.etPrice.text.toString().trim()
            val category = binding.etCategory.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()

            if (title.isEmpty() || price.isEmpty() || category.isEmpty() || selectedImageUri == null || selectedLatLng == null) {
                Toast.makeText(this, "Please fill all details & select location on map", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            uploadToCloudinary(title, price, category, description)
        }
    }

    private fun initCloudinary() {
        val config = hashMapOf(
            "cloud_name" to "dwjf5zgri",
            "api_key" to "486643173964159",
            "api_secret" to "cSl-jGJwdIrgTxWz0VzvZell9K4"
        )
        try { MediaManager.init(this, config) } catch (e: Exception) { }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mGoogleMap = googleMap
        val defaultLoc = LatLng(24.8607, 67.0011) // Karachi
        mGoogleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLoc, 11f))

        mGoogleMap?.setOnMapClickListener { latLng ->
            mGoogleMap?.clear()
            mGoogleMap?.addMarker(MarkerOptions().position(latLng).title("Selected Location"))
            selectedLatLng = latLng
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mGoogleMap?.isMyLocationEnabled = true
            LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { loc ->
                loc?.let {
                    val current = LatLng(it.latitude, it.longitude)
                    mGoogleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 15f))
                    selectedLatLng = current
                    mGoogleMap?.addMarker(MarkerOptions().position(current).title("Your Location"))
                }
            }
        }
    }

    private fun openCamera() {
        val photoFile = File(cacheDir, "deal_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(this, "${packageName}.provider", photoFile)
        cameraImageUri = uri
        cameraLauncher.launch(uri)
    }

    private fun uploadToCloudinary(title: String, price: String, category: String, description: String) {
        val imageUri = selectedImageUri ?: return
        Toast.makeText(this, "Broadcasting deal...", Toast.LENGTH_SHORT).show()
        binding.btnPostDeal.isEnabled = false

        MediaManager.get().upload(imageUri)
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {}
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                override fun onSuccess(requestId: String?, resultData: MutableMap<Any?, Any?>?) {
                    val imageUrl = resultData?.get("secure_url").toString()
                    saveDataToFirestore(title, price, category, description, imageUrl)
                }
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    Toast.makeText(this@PostDealActivity, "Upload failed: ${error?.description}", Toast.LENGTH_SHORT).show()
                    binding.btnPostDeal.isEnabled = true
                }
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
            })
            .dispatch()
    }

    private fun saveDataToFirestore(title: String, price: String, category: String, description: String, imageUrl: String) {
        val user = auth.currentUser ?: return
        val deal = hashMapOf(
            "title" to title, "price" to price, "category" to category, "description" to description,
            "imageUrl" to imageUrl, "sellerId" to user.uid, "sellerEmail" to (user.email ?: ""),
            "lat" to (selectedLatLng?.latitude ?: 0.0), "lng" to (selectedLatLng?.longitude ?: 0.0),
            "timestamp" to Timestamp.now()
        )

        db.collection("deals").add(deal)
            .addOnSuccessListener {
                Toast.makeText(this, "Deal posted successfully!", Toast.LENGTH_SHORT).show()
                finish() 
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Firestore Error: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btnPostDeal.isEnabled = true
            }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 200 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) openCamera()
    }
}
