package com.example.learnlink

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etFirstName: TextInputEditText
    private lateinit var etLastName: TextInputEditText
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etLocation: TextInputEditText
    private lateinit var btnRegister: MaterialButton
    private lateinit var tabLayout: TabLayout
    private lateinit var tvLogin: android.widget.TextView

    private var selectedRole: String = "student" // Default role

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_LearnLink)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        initializeViews()
        setupTabLayout()
        setupClickListeners()
    }

    private fun initializeViews() {
        etFirstName = findViewById(R.id.et_first_name)
        etLastName = findViewById(R.id.et_last_name)
        etUsername = findViewById(R.id.et_username)
        etPhone = findViewById(R.id.et_phone)
        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        etLocation = findViewById(R.id.et_location)
        btnRegister = findViewById(R.id.btn_register)
        tabLayout = findViewById(R.id.tab_layout)
        tvLogin = findViewById(R.id.tv_login)
    }

    private fun setupTabLayout() {
        // Set default selection (Student tab)
        val studentTab = tabLayout.getTabAt(0) // Student tab
        studentTab?.select()
        selectedRole = "student" // Explicitly set default role

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                selectedRole = when (tab?.position) {
                    0 -> "student" // Student tab
                    1 -> "teacher" // Teacher tab
                    else -> "student" // Default fallback
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupClickListeners() {
        btnRegister.setOnClickListener {
            registerUser()
        }

        tvLogin.setOnClickListener {
            finish() // Go back to login
        }
    }

    private fun registerUser() {
        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val username = etUsername.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val location = etLocation.text.toString().trim()

        if (validateInputs(firstName, lastName, username, phone, email, password, location)) {
            performRegistration(firstName, lastName, username, phone, email, password, location, selectedRole)
        }
    }

    private fun validateInputs(
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        email: String,
        password: String,
        location: String
    ): Boolean {
        if (firstName.isEmpty() || lastName.isEmpty() || username.isEmpty() ||
            phone.isEmpty() || email.isEmpty() || password.isEmpty() || location.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show()
            return false
        }

        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun performRegistration(
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        email: String,
        password: String,
        location: String,
        role: String
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    user?.let {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName("$firstName $lastName")
                            .build()

                        user.updateProfile(profileUpdates).addOnCompleteListener { profileTask ->
                            if (profileTask.isSuccessful) {
                                saveUserToFirestore(user.uid, firstName, lastName, username, phone, email, location, role)
                            } else {
                                Toast.makeText(this, "Profile update failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun saveUserToFirestore(
        uid: String,
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        email: String,
        location: String,
        role: String
    ) {
        val userMap = hashMapOf(
            "firstName" to firstName,
            "lastName" to lastName,
            "username" to username,
            "phone" to phone,
            "email" to email,
            "location" to location,
            "role" to role,
            "createdAt" to System.currentTimeMillis()
        )

        // Debug log
        println("DEBUG: Saving to Firestore - Role: $role")

        db.collection("users").document(uid)
            .set(userMap)
            .addOnSuccessListener {
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()

                // Sign in the user and navigate to main page
                auth.signInWithEmailAndPassword(email, etPassword.text.toString())
                    .addOnSuccessListener {
                        // Navigate to MainPageActivity
                        val intent = Intent(this, MainPageActivity::class.java)
                        intent.putExtra("username", "$firstName $lastName")
                        intent.putExtra("role", role)
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener {
                        finish() // Go back to login
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save user data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
