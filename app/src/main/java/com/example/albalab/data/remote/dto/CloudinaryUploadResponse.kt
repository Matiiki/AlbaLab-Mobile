package com.example.albalab.data.remote.dto

data class CloudinaryUploadResponse(
    val public_id: String? = null,
    val version: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val format: String? = null,
    val resource_type: String? = null,
    val created_at: String? = null,
    val bytes: Long? = null,
    val url: String? = null,
    val secure_url: String? = null
)
