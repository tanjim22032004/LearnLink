package com.example.learnlink

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import de.hdodenhof.circleimageview.CircleImageView

class TeacherDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    // Header Views
    private lateinit var tvWelcomeName: TextView
    private lateinit var tvTeacherSubject: TextView

    // Profile Picture Views
    private lateinit var ivProfile: CircleImageView
    private lateinit var btnChangePhoto: com.google.android.material.button.MaterialButton

    // Stats Views
    private lateinit var tvStudentsCount: TextView
    private lateinit var tvRating: TextView
    private lateinit var tvPendingMessages: TextView
    private lateinit var tvTotalReviews: TextView
    private lateinit var tvOnlineStatus: TextView

    // Menu Cards
    private lateinit var cardProfile: MaterialCardView
    private lateinit var cardMessages: MaterialCardView
    private lateinit var cardSchedule: MaterialCardView
    private lateinit var cardReviews: MaterialCardView
    private lateinit var cardStudents: MaterialCardView
    private lateinit var cardEarnings: MaterialCardView
    private lateinit var cardLogout: MaterialCardView

    private var imageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        initializeViews()
        setupDashboardCards()
        setupClickListeners()
        loadTeacherData()
    }

    private fun initializeViews() {
        // Header
        tvWelcomeName = findViewById(R.id.tv_welcome_name)
        tvTeacherSubject = findViewById(R.id.tv_teacher_subject)

        // Profile Picture
        ivProfile = findViewById(R.id.iv_profile)
        btnChangePhoto = findViewById(R.id.btn_change_photo)

        // Stats
        tvStudentsCount = findViewById(R.id.tv_students_count)
        tvRating = findViewById(R.id.tv_rating)
        tvPendingMessages = findViewById(R.id.tv_pending_messages)
        tvTotalReviews = findViewById(R.id.tv_total_reviews)
        tvOnlineStatus = findViewById(R.id.tv_online_status)

        // Menu Cards
        cardProfile = findViewById(R.id.card_profile)
        cardMessages = findViewById(R.id.card_messages)
        cardSchedule = findViewById(R.id.card_schedule)
        cardReviews = findViewById(R.id.card_reviews)
        cardStudents = findViewById(R.id.card_students)
        cardEarnings = findViewById(R.id.card_earnings)
        cardLogout = findViewById(R.id.card_logout)
    }

    private fun setupDashboardCards() {
        // Set up each card with icon and title
        setupCard(cardProfile, "My Profile", 0)
        setupCard(cardMessages, "Messages", 0)
        setupCard(cardSchedule, "Schedule", 0)
        setupCard(cardReviews, "Reviews", 0)
        setupCard(cardStudents, "My Students", 0)
        setupCard(cardEarnings, "Earnings", 0)
    }

    private fun setupCard(card: MaterialCardView, title: String, badgeCount: Int) {
        val icon = card.findViewById<android.widget.ImageView>(R.id.iv_card_icon)
        val titleView = card.findViewById<TextView>(R.id.tv_card_title)
        val badge = card.findViewById<TextView>(R.id.tv_card_badge)

        titleView.text = title

        if (badgeCount > 0) {
            badge.text = badgeCount.toString()
            badge.visibility = android.view.View.VISIBLE
        } else {
            badge.visibility = android.view.View.GONE
        }
    }

    private fun setupClickListeners() {
        // Profile picture click
        ivProfile.setOnClickListener {
            openImagePicker()
        }

        btnChangePhoto.setOnClickListener {
            openImagePicker()
        }

        // Menu cards click listeners
        cardProfile.setOnClickListener {
            startActivity(Intent(this, TeacherProfileActivity::class.java))
        }

        cardMessages.setOnClickListener {
            Toast.makeText(this, "Messages feature coming soon", Toast.LENGTH_SHORT).show()
        }

        cardSchedule.setOnClickListener {
            Toast.makeText(this, "Schedule feature coming soon", Toast.LENGTH_SHORT).show()
        }

        cardReviews.setOnClickListener {
            Toast.makeText(this, "Reviews feature coming soon", Toast.LENGTH_SHORT).show()
        }

        cardStudents.setOnClickListener {
            Toast.makeText(this, "Students feature coming soon", Toast.LENGTH_SHORT).show()
        }

        cardEarnings.setOnClickListener {
            Toast.makeText(this, "Earnings feature coming soon", Toast.LENGTH_SHORT).show()
        }

        cardLogout.setOnClickListener {
            logoutTeacher()
        }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        startActivityForResult(Intent.createChooser(intent, "Select Profile Image"), IMAGE_PICK_REQUEST)
    }

    private fun loadTeacherData() {
        val currentUser = auth.currentUser
        currentUser?.uid?.let { userId ->
            db.collection("teachers").document(userId)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val teacher = document.toObject(TeacherProfile::class.java)
                        teacher?.let {
                            updateUI(teacher)
                            loadDashboardStats(userId)
                        }
                    } else {
                        // Create teacher profile if doesn't exist
                        createTeacherProfile(userId)
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to load profile: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun updateUI(teacher: TeacherProfile) {
        tvWelcomeName.text = teacher.firstName
        tvTeacherSubject.text = if (teacher.subjects.isNotEmpty()) {
            "${teacher.subjects.first()} Teacher"
        } else {
            "Teacher"
        }

        tvRating.text = String.format("%.1f", teacher.rating)
        tvTotalReviews.text = teacher.totalReviews.toString()

        // Load profile image
        if (teacher.profileImage.isNotEmpty()) {
            Glide.with(this)
                .load(teacher.profileImage)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(ivProfile)
        }
    }

    private fun loadDashboardStats(teacherId: String) {
        // Load students count
        db.collection("enrollments")
            .whereEqualTo("teacherId", teacherId)
            .get()
            .addOnSuccessListener { documents ->
                tvStudentsCount.text = documents.size().toString()
            }
            .addOnFailureListener { e ->
                tvStudentsCount.text = "0"
            }

        // Load pending messages count
        db.collection("messages")
            .whereEqualTo("receiverId", teacherId)
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { documents ->
                val count = documents.size()
                tvPendingMessages.text = count.toString()
                if (count > 0) {
                    updateCardBadge(cardMessages, count)
                }
            }
            .addOnFailureListener { e ->
                tvPendingMessages.text = "0"
            }
    }

    private fun updateCardBadge(card: MaterialCardView, count: Int) {
        val badge = card.findViewById<TextView>(R.id.tv_card_badge)
        badge.text = count.toString()
        badge.visibility = android.view.View.VISIBLE
    }

    private fun createTeacherProfile(userId: String) {
        val currentUser = auth.currentUser
        val teacherProfile = TeacherProfile(
            userId = userId,
            firstName = currentUser?.displayName?.split(" ")?.get(0) ?: "Teacher",
            lastName = currentUser?.displayName?.split(" ")?.get(1) ?: "",
            email = currentUser?.email ?: ""
        )

        db.collection("teachers").document(userId)
            .set(teacherProfile)
            .addOnSuccessListener {
                tvWelcomeName.text = teacherProfile.firstName
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to create profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun uploadProfileImage(userId: String, imageUri: Uri) {
        val storageRef = storage.reference.child("teacher_profile_images/$userId.jpg")

        storageRef.putFile(imageUri)
            .addOnSuccessListener { taskSnapshot ->
                taskSnapshot.storage.downloadUrl.addOnSuccessListener { uri ->
                    // Update profile image URL in Firestore
                    db.collection("teachers").document(userId)
                        .update("profileImage", uri.toString())
                        .addOnSuccessListener {
                            Glide.with(this)
                                .load(uri)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .into(ivProfile)
                            Toast.makeText(this, "Profile picture updated!", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to upload image: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IMAGE_PICK_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.data
            imageUri?.let {
                // Show selected image preview
                Glide.with(this)
                    .load(it)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivProfile)

                // Upload image
                val userId = auth.currentUser?.uid
                userId?.let { uid ->
                    uploadProfileImage(uid, it)
                }
            }
        }
    }

    private fun logoutTeacher() {
        auth.signOut()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    companion object {
        private const val IMAGE_PICK_REQUEST = 1001
    }
}