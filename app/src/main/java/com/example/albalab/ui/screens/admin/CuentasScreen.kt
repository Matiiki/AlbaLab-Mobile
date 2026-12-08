package com.example.albalab.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.albalab.data.remote.dto.CuentaResponse
import com.example.albalab.data.remote.dto.RolCuenta
import com.example.albalab.ui.viewmodel.CuentaViewModel

@Composable
fun CuentasScreen(
    modifier: Modifier = Modifier,
    token: String,
    puedeCambiarRol: Boolean,
    onVolver: () -> Unit
) {
    val cuenta: CuentaViewModel = viewModel(key = if (puedeCambiarRol) "cuentasAdmin" else "cuentasSoporte")
    var seleccion by remember(token) { mutableStateOf<CuentaResponse?>(null) }

    DisposableEffect(cuenta, token) { onDispose { cuenta.limpiar() } }
    LaunchedEffect(token) { cuenta.cargarCuentas(token) }

    seleccion?.let { usuario ->
        AlertDialog(
            onDismissRequest = { seleccion = null },
            title = { Text("Rol de ${usuario.nombre ?: usuario.email}") },
            text = {
                Column {
                    RolCuenta.entries.forEach { rol ->
                        TextButton(
                            enabled = rol.name != usuario.role,
                            onClick = {
                                seleccion = null
                                cuenta.cambiarRol(token, usuario.id, rol)
                            }
                        ) { Text(rol.etiqueta) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { seleccion = null }) { Text("Cancelar") } }
        )
    }

    LazyColumn(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TextButton(onClick = onVolver) { Text("Volver") }
            Text(if (puedeCambiarRol) "Roles de usuarios" else "Cuentas de usuarios",
                style = MaterialTheme.typography.headlineSmall)
            if (cuenta.cargando) Text("Procesando…")
            if (cuenta.error.isNotEmpty()) {
                Text(cuenta.error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { cuenta.cargarCuentas(token) }) { Text("Volver a cargar") }
            }
            if (cuenta.cuentas?.isEmpty() == true) Text("No hay cuentas registradas.")
        }
        items(cuenta.cuentas.orEmpty(), key = { it.id }) { usuario ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    usuario.nombre?.let { Text(it) }
                    Text(usuario.email)
                    Text(RolCuenta.entries.firstOrNull { it.name == usuario.role }?.etiqueta ?: usuario.role)
                    if (puedeCambiarRol) {
                        TextButton(onClick = { seleccion = usuario }, enabled = !cuenta.cargando) {
                            Text("Cambiar rol")
                        }
                    }
                }
            }
        }
    }
}
