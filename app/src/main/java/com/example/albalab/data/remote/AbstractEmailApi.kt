package com.example.albalab.data.remote

import com.example.albalab.data.remote.dto.EmailValidationResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AbstractEmailApi {
    @GET("v1/")
    suspend fun validarEmail(
        @Query("api_key") apiKey: String,
        @Query("email") email: String
    ): Response<EmailValidationResponse>
}
