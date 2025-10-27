package com.example.learnlink

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainPageActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_page)

        // Initialize FirebaseAuth and Firestore
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Retrieve data from Intent
        val username = intent.getStringExtra("username") ?: "User"
        val role = intent.getStringExtra("role") ?: "N/A"

        // Check if user is teacher and redirect to Teacher Dashboard
        if (role.equals("teacher", ignoreCase = true)) {
            redirectToTeacherDashboard()
            return // Important: return here to stop execution of rest code
        }

        // If not teacher, show student main page
        initializeStudentUI(username, role)
    }

    private fun redirectToTeacherDashboard() {
        val intent = Intent(this, TeacherDashboardActivity::class.java)
        startActivity(intent)
        finish() // Finish MainPageActivity so user can't go back
    }

    private fun initializeStudentUI(username: String, role: String) {
        // Initialize UI components
        val tvWelcome = findViewById<TextView>(R.id.tv_welcome)
        val tvRole = findViewById<TextView>(R.id.tv_role)

        // Set data to TextViews
        tvWelcome.text = "Welcome, $username!"
        tvRole.text = "Your Role: $role"

        // Fetch latest user data from Firestore
        fetchLatestUserData()
    }

    private fun fetchLatestUserData() {
        val currentUser = auth.currentUser
        currentUser?.uid?.let { uid ->
            db.collection("users").document(uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val latestRole = document.getString("role") ?: "N/A"
                        val latestFirstName = document.getString("firstName") ?: ""
                        val latestLastName = document.getString("lastName") ?: ""

                        // Check if role changed to teacher
                        if (latestRole.equals("teacher", ignoreCase = true)) {
                            redirectToTeacherDashboard()
                        } else {
                            // Update the UI with the fetched data
                            val tvRole = findViewById<TextView>(R.id.tv_role)
                            tvRole.text = "Your Role: $latestRole"
                        }
                    }
                }
                .addOnFailureListener { exception ->
                    // Handle error if Firestore data fetch fails
                    println("Error fetching user data: ${exception.message}")
                }
        }
    }
}