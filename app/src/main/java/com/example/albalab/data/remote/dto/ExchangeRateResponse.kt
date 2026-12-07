package com.example.albalab.data.remote.dto

data class ExchangeRateResponse(
    val result: String? = null,
    val base_code: String? = null,
    val rates: Map<String, Double> = emptyMap()
)
