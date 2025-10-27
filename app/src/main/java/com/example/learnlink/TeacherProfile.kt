package com.example.learnlink

data class TeacherProfile(
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val profileImage: String = "",
    val bio: String = "",
    val subjects: List<String> = emptyList(),
    val classRange: String = "",
    val experience: String = "",
    val rating: Double = 0.0,
    val totalReviews: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)