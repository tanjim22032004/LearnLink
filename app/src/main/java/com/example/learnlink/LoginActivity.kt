package com.example.learnlink

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var etEmailOrPhone: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        // Theme set করুন setContentView এর আগে
        setTheme(R.style.Theme_LearnLink)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance() // Firestore initialize করুন

        etEmailOrPhone = findViewById(R.id.et_email_or_phone)
        etPassword = findViewById(R.id.et_password)
        btnLogin = findViewById(R.id.btn_login)
        val tvForgotPassword = findViewById<android.widget.TextView>(R.id.tv_forgot_password)
        val tvRegister = findViewById<android.widget.TextView>(R.id.tv_register)

        // Login button click listener
        btnLogin.setOnClickListener {
            val emailOrPhone = etEmailOrPhone.text.toString()
            val password = etPassword.text.toString()

            // Validate the input fields
            if (emailOrPhone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in both fields", Toast.LENGTH_SHORT).show()
            } else {
                loginUser(emailOrPhone, password)
            }
        }

        // Forgot password click listener
        tvForgotPassword.setOnClickListener {
            Toast.makeText(this, "Forgot Password clicked", Toast.LENGTH_SHORT).show()
        }

        // Register click listener
        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    // Function to handle login process
    private fun loginUser(emailOrPhone: String, password: String) {
        auth.signInWithEmailAndPassword(emailOrPhone, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    user?.let {
                        // Firestore থেকে user data fetch করুন
                        fetchUserDataFromFirestore(user.uid)
                    }
                } else {
                    Toast.makeText(this, "Login failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    // Firestore থেকে user data fetch করার function
    private fun fetchUserDataFromFirestore(uid: String) {
        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Firestore থেকে data নিন
                    val firstName = document.getString("firstName") ?: ""
                    val lastName = document.getString("lastName") ?: ""
                    val username = document.getString("username") ?: ""
                    val role = document.getString("role") ?: "N/A"

                    // Display name তৈরি করুন
                    val displayName = if (firstName.isNotEmpty() && lastName.isNotEmpty()) {
                        "$firstName $lastName"
                    } else if (username.isNotEmpty()) {
                        username
                    } else {
                        "User"
                    }

                    // Role অনুযায়ী navigate করুন
                    navigateToNext(displayName, role)
                } else {
                    // যদি Firestore-এ data না থাকে, শুধু displayName ব্যবহার করুন
                    val user = auth.currentUser
                    val displayName = user?.displayName ?: "User"
                    navigateToNext(displayName, "N/A")
                }
            }
            .addOnFailureListener {
                // Firestore fail হলে শুধু basic data নিয়ে navigate করুন
                val user = auth.currentUser
                val displayName = user?.displayName ?: "User"
                Toast.makeText(this, "Login successful, but couldn't fetch user details", Toast.LENGTH_SHORT).show()
                navigateToNext(displayName, "N/A")
            }
    }

    // Role অনুযায়ী সঠিক স্ক্রিনে পাঠানো
    private fun navigateToNext(username: String, role: String) {
        if (role.equals("teacher", ignoreCase = true)) {
            // Redirect to Teacher Dashboard
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            // Redirect to Student Main Page
            val intent = Intent(this, MainPageActivity::class.java)
            intent.putExtra("username", username)
            intent.putExtra("role", role)
            startActivity(intent)
            finish()
        }
    }
}
