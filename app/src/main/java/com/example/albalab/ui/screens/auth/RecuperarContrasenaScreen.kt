package com.example.albalab.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.albalab.ui.viewmodel.CuentaViewModel

@Composable
fun RecuperarContrasenaScreen(
    modifier: Modifier = Modifier,
    onVolver: () -> Unit,
    cuenta: CuentaViewModel = viewModel(key = "recuperacion")
) {
    var email by rememberSaveable { mutableStateOf("") }
    var restablecida by rememberSaveable { mutableStateOf(false) }
    var codigo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    DisposableEffect(cuenta) { onDispose { cuenta.limpiar() } }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Recuperar contraseña", style = MaterialTheme.typography.headlineSmall)
        if (restablecida) {
            Text("Contraseña actualizada. Ya puedes iniciar sesión con tu nueva contraseña.")
        } else if (cuenta.codigoSolicitado) {
            Text("Si existe una cuenta con ese correo, recibirás un código de 8 dígitos válido por 15 minutos.")
            OutlinedTextField(codigo, { codigo = it }, Modifier.fillMaxWidth(),
                label = { Text("Código del correo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
                label = { Text("Nueva contraseña") }, singleLine = true,
                supportingText = { Text("Mínimo 8 caracteres, con una letra y un número") },
                visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(confirmacion, { confirmacion = it }, Modifier.fillMaxWidth(),
                label = { Text("Confirmar contraseña") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation())
            Button(onClick = {
                cuenta.confirmar(email, codigo, password, confirmacion) {
                    codigo = ""
                    password = ""
                    confirmacion = ""
                    restablecida = true
                }
            },
                enabled = !cuenta.cargando) { Text("Cambiar contraseña") }
            TextButton(onClick = { cuenta.solicitar(email) }, enabled = !cuenta.cargando) {
                Text("Reenviar código")
            }
        } else {
            OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(),
                label = { Text("Correo electrónico") }, singleLine = true,
                enabled = !cuenta.cargando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            Button(onClick = { cuenta.solicitar(email) }, enabled = !cuenta.cargando) {
                Text("Enviar código")
            }
        }
        if (cuenta.cargando) Text("Procesando…")
        if (cuenta.error.isNotEmpty()) Text(cuenta.error, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onVolver) { Text("Volver al inicio de sesión") }
    }
}
