package com.HasanRaza.dealsnap

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.HasanRaza.dealsnap.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivitySplashBinding.inflate(layoutInflater)
            setContentView(binding.root)

            auth = FirebaseAuth.getInstance()

            Handler(Looper.getMainLooper()).postDelayed({
                checkUser()
            }, 2000)
        } catch (e: Exception) {
            Log.e("DealSnap", "Splash Crash: ${e.message}")
            Toast.makeText(this, "Splash Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun checkUser() {
        try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
            }
            finish()
        } catch (e: Exception) {
            Log.e("DealSnap", "Navigation Error: ${e.message}")
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
