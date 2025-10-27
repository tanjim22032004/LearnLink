package com.example.learnlink

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import de.hdodenhof.circleimageview.CircleImageView

class TeacherProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private lateinit var ivProfile: CircleImageView

    // NOTE: EditText ব্যবহার করেছি যাতে XML-এ TextInputEditText / AppCompatEditText—দুটোর সাথেই সামঞ্জস্য থাকে
    private lateinit var etFirstName: EditText
    private lateinit var etLastName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etBio: EditText
    private lateinit var etExperience: EditText

    private lateinit var autoCompleteSubjects: MaterialAutoCompleteTextView
    private lateinit var autoCompleteClassRange: MaterialAutoCompleteTextView
    private lateinit var btnUpdate: MaterialButton
    private lateinit var btnChangePhoto: MaterialButton

    private var imageUri: Uri? = null

    // Dropdown data
    private val subjects = arrayOf("Mathematics", "Physics", "Chemistry", "Biology", "English", "Bangla", "ICT", "Accounting")
    private val classRanges = arrayOf("Class 6-8", "Class 9-10", "SSC", "HSC", "University", "Admission Test")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        initializeViews()
        setupAdapters()
        setupClickListeners()
        loadTeacherProfile()
    }

    private fun initializeViews() {
        ivProfile = findViewById(R.id.iv_profile)

        // IDs অপরিবর্তিত, টাইপ বেস EditText রাখা হয়েছে (ক্র্যাশ-প্রুফ)
        etFirstName = findViewById(R.id.et_first_name)
        etLastName = findViewById(R.id.et_last_name)
        etEmail = findViewById(R.id.et_email)
        etPhone = findViewById(R.id.et_phone)
        etAddress = findViewById(R.id.et_address)
        etBio = findViewById(R.id.et_bio)
        etExperience = findViewById(R.id.et_experience)

        autoCompleteSubjects = findViewById(R.id.auto_complete_subjects)
        autoCompleteClassRange = findViewById(R.id.auto_complete_class_range)

        btnUpdate = findViewById(R.id.btn_update)
        btnChangePhoto = findViewById(R.id.btn_change_photo)
    }

    private fun setupAdapters() {
        val subjectsAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, subjects)
        autoCompleteSubjects.setAdapter(subjectsAdapter)

        val classRangeAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, classRanges)
        autoCompleteClassRange.setAdapter(classRangeAdapter)
    }

    private fun setupClickListeners() {
        btnChangePhoto.setOnClickListener { openImagePicker() }
        ivProfile.setOnClickListener { openImagePicker() }
        btnUpdate.setOnClickListener { updateTeacherProfile() }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        startActivityForResult(Intent.createChooser(intent, "Select Profile Image"), IMAGE_PICK_REQUEST)
    }

    private fun loadTeacherProfile() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("teachers").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val teacher = document.toObject(TeacherProfile::class.java)
                    teacher?.let {
                        etFirstName.setText(it.firstName)
                        etLastName.setText(it.lastName)
                        etEmail.setText(it.email)
                        etPhone.setText(it.phone)
                        etAddress.setText(it.address)
                        etBio.setText(it.bio)
                        etExperience.setText(it.experience)
                        autoCompleteSubjects.setText(it.subjects.joinToString(", "))
                        autoCompleteClassRange.setText(it.classRange)

                        if (it.profileImage.isNotEmpty()) {
                            Glide.with(this)
                                .load(it.profileImage)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_gallery)
                                .into(ivProfile)
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateTeacherProfile() {
        val userId = auth.currentUser?.uid ?: return

        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val bio = etBio.text.toString().trim()
        val experience = etExperience.text.toString().trim()

        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedSubjects = autoCompleteSubjects.text.toString()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val teacherProfile = TeacherProfile(
            userId = userId,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,
            address = address,
            bio = bio,
            experience = experience,
            subjects = selectedSubjects,
            classRange = autoCompleteClassRange.text.toString().trim(),
            profileImage = "" // নির্বাচিত হলে আপলোডের পরে সেট হবে
        )

        btnUpdate.text = "Updating..."
        btnUpdate.isEnabled = false

        if (imageUri != null) {
            uploadProfileImage(userId, imageUri!!) { imageUrl ->
                updateProfileInFirestore(teacherProfile.copy(profileImage = imageUrl))
            }
        } else {
            updateProfileInFirestore(teacherProfile)
        }
    }

    private fun uploadProfileImage(userId: String, imageUri: Uri, onComplete: (String) -> Unit) {
        val storageRef = storage.reference.child("teacher_profile_images/$userId.jpg")

        storageRef.putFile(imageUri)
            .addOnSuccessListener { taskSnapshot ->
                taskSnapshot.storage.downloadUrl.addOnSuccessListener { uri ->
                    // ছবি আপলোড সফল — UI তে ইনস্ট্যান্ট ফিডব্যাক
                    Glide.with(this)
                        .load(uri)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(ivProfile)

                    Toast.makeText(this, "Profile picture updated successfully!", Toast.LENGTH_SHORT).show()
                    onComplete(uri.toString())
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to upload image: ${e.message}", Toast.LENGTH_SHORT).show()
                onComplete("")
            }
    }

    private fun updateProfileInFirestore(teacherProfile: TeacherProfile) {
        db.collection("teachers").document(teacherProfile.userId)
            .set(teacherProfile)
            .addOnSuccessListener {
                btnUpdate.text = "Update Profile"
                btnUpdate.isEnabled = true
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()

                if (teacherProfile.profileImage.isNotEmpty()) {
                    Glide.with(this)
                        .load(teacherProfile.profileImage)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(ivProfile)
                }
            }
            .addOnFailureListener { e ->
                btnUpdate.text = "Update Profile"
                btnUpdate.isEnabled = true
                Toast.makeText(this, "Failed to update profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IMAGE_PICK_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.data
            imageUri?.let {
                Glide.with(this)
                    .load(it)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivProfile)

                Toast.makeText(this, "Image selected", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val IMAGE_PICK_REQUEST = 1001
    }
}
