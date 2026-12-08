package com.example.albalab.ui.viewmodel

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.albalab.data.remote.RetrofitClient
import com.example.albalab.data.remote.dto.ActualizarPerfilRequest
import com.example.albalab.data.remote.dto.CambiarRolRequest
import com.example.albalab.data.remote.dto.ConfirmarRecuperacionRequest
import com.example.albalab.data.remote.dto.CuentaResponse
import com.example.albalab.data.remote.dto.RolCuenta
import com.example.albalab.data.remote.dto.SolicitarRecuperacionRequest
import com.example.albalab.data.remote.mensajeDeError
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.Response

class CuentaViewModel(
    private val emailValido: (String) -> Boolean = { Patterns.EMAIL_ADDRESS.matcher(it).matches() }
) : ViewModel() {
    private val api = RetrofitClient.apiService
    private var operacion: Job? = null

    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var codigoSolicitado by mutableStateOf(false)
        private set
    var perfil by mutableStateOf<CuentaResponse?>(null)
        private set
    var cuentas by mutableStateOf<List<CuentaResponse>?>(null)
        private set

    fun solicitar(email: String) {
        val correo = email.trim()
        if (correo.length > 150 || !emailValido(correo)) {
            error = "Ingresa un correo válido."
            return
        }
        ejecutar("No se pudo solicitar la recuperación.",
            { api.solicitarRecuperacion(SolicitarRecuperacionRequest(correo)) }) {
            codigoSolicitado = true
        }
    }

    fun confirmar(email: String, codigo: String, password: String, confirmacion: String, onSuccess: () -> Unit) {
        val correo = email.trim()
        val codigoLimpio = codigo.trim()
        val errorPassword = errorContrasenaNueva(password)
        error = when {
            !Regex("[0-9]{8}").matches(codigoLimpio) -> "Ingresa los 8 dígitos del código."
            errorPassword != null -> errorPassword
            password != confirmacion -> "Las contraseñas no coinciden."
            else -> ""
        }
        if (error.isNotEmpty()) return

        ejecutar("No se pudo cambiar la contraseña.",
            { api.confirmarRecuperacion(ConfirmarRecuperacionRequest(correo, codigoLimpio, password)) }) {
            onSuccess()
        }
    }

    fun cargarPerfil(token: String) {
        ejecutar("No se pudo cargar tu perfil.", { api.obtenerPerfil("Bearer $token") }) {
            perfil = it
        }
    }

    fun guardarPerfil(token: String, nombre: String, onSuccess: () -> Unit) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty() || nombreLimpio.length > 80) {
            error = "Ingresa un nombre de hasta 80 caracteres."
            return
        }
        ejecutar("No se pudo guardar tu perfil.",
            { api.actualizarPerfil("Bearer $token", ActualizarPerfilRequest(nombreLimpio)) }) {
            perfil = it
            onSuccess()
        }
    }

    fun cargarCuentas(token: String) {
        ejecutar("No se pudieron cargar las cuentas.", { api.listarCuentas("Bearer $token") }) {
            cuentas = it
        }
    }

    fun cambiarRol(token: String, id: Long, rol: RolCuenta) {
        ejecutar("No se pudo cambiar el rol.",
            { api.cambiarRol("Bearer $token", id, CambiarRolRequest(rol)) }) { cuenta ->
            if (cuenta != null) cuentas = cuentas?.map { if (it.id == cuenta.id) cuenta else it }
        }
    }

    fun limpiarError() {
        error = ""
    }

    fun limpiar() {
        operacion?.cancel()
        cargando = false
        error = ""
        codigoSolicitado = false
        perfil = null
        cuentas = null
    }

    private fun <T> ejecutar(
        mensaje: String,
        solicitud: suspend () -> Response<T>,
        exito: (T?) -> Unit
    ) {
        if (cargando) return
        cargando = true
        error = ""
        operacion = viewModelScope.launch {
            try {
                val respuesta = solicitud()
                if (respuesta.isSuccessful) exito(respuesta.body())
                else error = respuesta.mensajeDeError(mensaje)
            } catch (e: IOException) {
                error = "No se pudo conectar con el servidor."
            } finally {
                if (isActive) cargando = false
            }
        }
    }
}
