package com.example.albalab.data.remote.dto

data class CuentaResponse(
    val id: Long,
    val email: String,
    val role: String,
    val nombre: String?
)

data class SolicitarRecuperacionRequest(val email: String)
data class ConfirmarRecuperacionRequest(val email: String, val codigo: String, val password: String)
data class ActualizarPerfilRequest(val nombre: String)
data class CambiarRolRequest(val rol: RolCuenta)

enum class RolCuenta(val etiqueta: String) {
    USER("Usuario"),
    CATALOGO("Catálogo"),
    SOPORTE("Soporte")
}
