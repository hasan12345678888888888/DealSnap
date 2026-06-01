package com.HasanRaza.dealsnap

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.HasanRaza.dealsnap.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser

        if (user != null) {
            binding.tvUserName.text = user.displayName ?: "No Name"
            binding.tvUserEmail.text = user.email ?: "No Email"
            
            // If user has a profile picture (e.g. from Google Sign-In)
            user.photoUrl?.let {
                Glide.with(this).load(it).into(binding.ivProfilePic)
            }
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }
}
