package com.example.learnlink  // সঠিক প্যাকেজ নাম ব্যবহার করুন

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import androidx.appcompat.app.AppCompatActivity
import com.example.learnlink.R  // সঠিক রেফারেন্স ব্যবহার করুন

class SplashScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.splash_screen)  // সঠিক লেআউট রেফারেন্স

        // Splash screen for 2 seconds, then navigate to Login
        Handler().postDelayed({
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()  // Close Splash Screen activity
        }, 2000)  // 2000 ms delay (2 seconds)
    }
}
