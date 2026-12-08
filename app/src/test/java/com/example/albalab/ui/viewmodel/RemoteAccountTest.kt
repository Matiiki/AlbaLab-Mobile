package com.example.albalab.ui.viewmodel

import com.example.albalab.data.remote.AdminApi
import com.example.albalab.data.remote.AlbalabApi
import com.example.albalab.data.remote.RetrofitClient
import com.example.albalab.data.remote.GoogleDnsApi
import com.example.albalab.model.Usuario
import com.example.albalab.data.remote.dto.*
import io.mockk.*
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteAccountTest {
    private val api = mockk<AlbalabApi>()
    private val admin = mockk<AdminApi>()
    private val email = "persona@example.com"
    private val password = "Password123"
    private val emailValido: (String) -> Boolean = { it == email }

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkObject(RetrofitClient)
        every { RetrofitClient.apiService } returns api
        every { RetrofitClient.adminApiService } returns admin
    }

    @After fun tearDown() {
        unmockkObject(RetrofitClient)
        Dispatchers.resetMain()
    }

    @Test fun `recuperacion valida campos y maneja respuesta y error de red`() = runTest {
        val vm = CuentaViewModel(emailValido)
        vm.solicitar("invalido")
        assertTrue(vm.error.contains("correo válido"))
        vm.confirmar(email, "1234567a", password, password) { fail() }
        assertTrue(vm.error.contains("8 dígitos"))
        val codigo = "01234567"
        vm.confirmar(email, codigo, "", "") { fail() }
        assertEquals("Escribe una contraseña nueva.", vm.error)
        vm.confirmar(email, codigo, "corta", "corta") { fail() }
        assertEquals("La contraseña debe tener al menos 8 caracteres.", vm.error)
        val extensa = "á".repeat(37)
        vm.confirmar(email, codigo, extensa, extensa) { fail() }
        assertTrue(vm.error.contains("demasiado larga"))
        for (clave in listOf("12345678", "SoloLetras")) {
            vm.confirmar(email, codigo, clave, clave) { fail() }
            assertEquals("La contraseña debe incluir al menos una letra y un número.", vm.error)
        }
        vm.confirmar(email, codigo, password, "distinta") { fail() }
        assertTrue(vm.error.contains("no coinciden"))

        coEvery { api.solicitarRecuperacion(SolicitarRecuperacionRequest(email)) } returns Response.success(null)
        vm.solicitar(" $email ")
        vm.solicitar(email)
        advanceUntilIdle()
        assertTrue(vm.codigoSolicitado)
        coVerify(exactly = 1) { api.solicitarRecuperacion(any()) }

        coEvery { api.confirmarRecuperacion(any()) } returns Response.error(400, """{"detail":"Código vencido"}""".toResponseBody())
        vm.confirmar(email, codigo, password, password) { fail() }
        advanceUntilIdle()
        assertEquals("Código vencido", vm.error)

        coEvery { api.confirmarRecuperacion(any()) } throws IOException()
        vm.confirmar(email, codigo, password, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.error.contains("conectar"))

        coEvery { api.confirmarRecuperacion(ConfirmarRecuperacionRequest(email, codigo, password)) } returns Response.success(null)
        var confirmada = false
        vm.confirmar(" $email ", " $codigo ", password, password) { confirmada = true }
        advanceUntilIdle()
        assertTrue(confirmada)
        vm.limpiar()
        assertFalse(vm.codigoSolicitado)
        assertFalse(vm.cargando)
    }

    @Test fun `editar perfil normaliza nombre y actualizar rol refresca la cuenta correcta`() = runTest {
        val vm = CuentaViewModel(emailValido)
        val cuenta = CuentaResponse(1, email, "USER", null)
        val otra = CuentaResponse(2, "otra@example.com", "USER", null)
        val editada = cuenta.copy(nombre = "Ana")
        coEvery { api.obtenerPerfil("Bearer jwt") } returns Response.success(cuenta)
        coEvery { api.actualizarPerfil("Bearer jwt", ActualizarPerfilRequest("Ana")) } returns Response.success(editada)
        coEvery { api.listarCuentas("Bearer jwt") } returns Response.success(listOf(editada, otra))
        coEvery { api.cambiarRol("Bearer jwt", 1, CambiarRolRequest(RolCuenta.SOPORTE)) } returns Response.success(editada.copy(role = "SOPORTE"))
        vm.cargarPerfil("jwt")
        advanceUntilIdle()
        assertEquals(cuenta, vm.perfil)
        vm.guardarPerfil("jwt", "  ") { fail() }
        assertTrue(vm.error.contains("nombre"))
        vm.limpiarError()
        assertEquals("", vm.error)
        var guardado = false
        vm.guardarPerfil("jwt", " Ana ") { guardado = true }
        advanceUntilIdle()
        assertTrue(guardado)
        assertEquals(editada, vm.perfil)
        vm.cargarCuentas("jwt")
        advanceUntilIdle()
        vm.cambiarRol("jwt", 1, RolCuenta.SOPORTE)
        advanceUntilIdle()
        assertEquals(listOf(editada.copy(role = "SOPORTE"), otra), vm.cuentas)
        vm.limpiar()
        assertNull(vm.cuentas)
        assertNull(vm.perfil)
    }

    @Test fun `sesion de usuario toma el rol del backend y conserva errores de acceso`() = runTest {
        val vm = AuthViewModel(emailValido)
        vm.login("invalido", password) { fail() }
        assertNotNull(vm.errorEmail)
        coEvery { api.loginUsuario(any()) } returns Response.error(401, "".toResponseBody())
        vm.login(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("incorrectos"))
        coEvery { api.loginUsuario(any()) } throws IOException()
        vm.login(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        coEvery { api.loginUsuario(any()) } returns Response.success(LoginResponse(token = "jwt", role = "CATALOGO"))
        var token = ""
        vm.login(" $email ", password) { token = it }
        advanceUntilIdle()
        assertEquals("jwt", token)
        assertEquals("CATALOGO", vm.rol)
        assertFalse(vm.cargando)
    }

    @Test fun `administrador inicia sesion y modifica el listado por API`() = runTest {
        val vm = AdminViewModel(emailValido)
        val cuenta = Administrador(5, email, "ADMIN")
        coEvery { admin.loginAdmin(any()) } returns Response.error(401, "".toResponseBody())
        vm.login(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("incorrectos"))
        coEvery { admin.loginAdmin(AdminLoginRequest(email, password)) } returns Response.success(AdminLoginResponse(token = "jwt"))
        vm.login(email, password) {}
        advanceUntilIdle()
        assertTrue(vm.estaLogueado)
        assertEquals(email, vm.emailAdmin)
        coEvery { admin.listarAdmins("Bearer jwt") } returns Response.success(listOf(cuenta))
        coEvery { admin.crearAdmin("Bearer jwt", AdminRequest(email, password)) } returns Response.success(MensajeResponse("Agregado"))
        vm.crearAdmin(email, password) {}
        advanceUntilIdle()
        assertEquals("Agregado", vm.mensajeExito)
        assertEquals(listOf(cuenta), vm.admins)
        coEvery { admin.actualizarAdmin("Bearer jwt", 5, AdminUpdateRequest(email)) } returns Response.success(cuenta)
        vm.actualizarAdmin(5, email, "") {}
        advanceUntilIdle()
        assertTrue(vm.mensajeExito.contains("actualizado"))
        coEvery { admin.eliminarAdmin("Bearer jwt", 5) } returns Response.success(null)
        vm.eliminarAdmin(5) {}
        advanceUntilIdle()
        assertTrue(vm.mensajeExito.contains("eliminado"))
        vm.cerrarSesion()
        assertTrue(vm.admins.isEmpty())
        assertFalse(vm.estaLogueado)
    }

    @Test fun `registro verifica DNS y distingue conflicto de fallas de conexion`() = runTest {
        val dns = mockk<GoogleDnsApi>()
        every { RetrofitClient.googleDnsService } returns dns
        val vm = AuthViewModel(emailValido)
        vm.registrar("correo-invalido", password, password) { fail() }
        assertNotNull(vm.errorEmail)
        vm.registrar(email, password, "diferente") { fail() }
        assertNotNull(vm.errorConfirmarPassword)
        coEvery { dns.resolverMx("example.com", "MX") } returns Response.success(GoogleDnsResponse(Status = 3))
        vm.registrar(email, password, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.errorEmail!!.contains("dominio"))
        coEvery { dns.resolverMx("example.com", "MX") } returns Response.success(GoogleDnsResponse(Status = 0))
        val request = Usuario(email, password)
        coEvery { api.registrarUsuario(request) } returns Response.error(409, "".toResponseBody())
        vm.registrar(email, password, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("registrado"))
        coEvery { api.registrarUsuario(request) } throws IOException()
        vm.registrar(email, password, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        coEvery { api.registrarUsuario(request) } returns Response.success("".toResponseBody())
        var creado = false
        vm.registrar(" $email ", password, password) { creado = true }
        advanceUntilIdle()
        assertTrue(creado)
        assertFalse(vm.cargando)
    }

    @Test fun `administracion comunica errores de permisos conflicto y red`() = runTest {
        val vm = AdminViewModel(emailValido)
        vm.login("invalido", password) { fail() }
        assertTrue(vm.mensajeError.contains("correo válido"))
        coEvery { admin.loginAdmin(any()) } returns Response.error(500, "".toResponseBody())
        vm.login(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("500"))
        coEvery { admin.loginAdmin(any()) } throws IOException()
        vm.login(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))

        coEvery { admin.loginAdmin(any()) } returns Response.success(AdminLoginResponse(token = "jwt", email = email))
        vm.login(email, password) {}
        advanceUntilIdle()
        coEvery { admin.listarAdmins(any()) } returns Response.error(401, "".toResponseBody())
        vm.cargarAdmins()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("expiró"))
        coEvery { admin.listarAdmins(any()) } returns Response.error(500, "".toResponseBody())
        vm.cargarAdmins()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("500"))
        coEvery { admin.listarAdmins(any()) } throws IOException()
        vm.cargarAdmins()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        coEvery { admin.listarAdmins(any()) } returns Response.success(emptyList())

        for ((codigo, mensaje) in listOf(409 to "registrado", 403 to "permisos", 500 to "500")) {
            coEvery { admin.crearAdmin(any(), any()) } returns Response.error(codigo, "".toResponseBody())
            vm.crearAdmin(email, password) { fail() }
            advanceUntilIdle()
            assertTrue(vm.mensajeError.contains(mensaje))
        }
        coEvery { admin.crearAdmin(any(), any()) } throws IOException()
        vm.crearAdmin(email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        for ((codigo, mensaje) in listOf(409 to "registrado", 404 to "no existe", 500 to "500")) {
            coEvery { admin.actualizarAdmin(any(), any(), any()) } returns Response.error(codigo, "".toResponseBody())
            vm.actualizarAdmin(1, email, password) { fail() }
            advanceUntilIdle()
            assertTrue(vm.mensajeError.contains(mensaje))
        }
        coEvery { admin.actualizarAdmin(any(), any(), any()) } throws IOException()
        vm.actualizarAdmin(1, email, password) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        for ((codigo, mensaje) in listOf(404 to "no existe", 401 to "permisos", 500 to "500")) {
            coEvery { admin.eliminarAdmin(any(), any()) } returns Response.error(codigo, "".toResponseBody())
            vm.eliminarAdmin(1) { fail() }
            advanceUntilIdle()
            assertTrue(vm.mensajeError.contains(mensaje))
        }
        coEvery { admin.eliminarAdmin(any(), any()) } throws IOException()
        vm.eliminarAdmin(1) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        assertFalse(vm.cargando)
    }
}
