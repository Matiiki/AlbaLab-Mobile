package com.example.albalab.data.remote.dto

data class EmailNotificacionRequest(
    val to: String,
    val subject: String,
    val body: String
)
