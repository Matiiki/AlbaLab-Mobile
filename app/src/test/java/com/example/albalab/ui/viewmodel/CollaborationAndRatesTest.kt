package com.example.albalab.ui.viewmodel

import com.example.albalab.data.remote.AlbalabApi
import com.example.albalab.data.remote.ExchangeRateApi
import com.example.albalab.data.remote.GoogleDnsApi
import com.example.albalab.data.remote.RetrofitClient
import com.example.albalab.data.remote.dto.*
import com.example.albalab.data.repository.MonedaRepository
import com.example.albalab.data.repository.ValidacionRepository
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
class CollaborationAndRatesTest {
    private val api = mockk<AlbalabApi>()
    private val rates = mockk<ExchangeRateApi>()
    private val dns = mockk<GoogleDnsApi>()

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkObject(RetrofitClient)
        every { RetrofitClient.apiService } returns api
        every { RetrofitClient.exchangeRateService } returns rates
        every { RetrofitClient.googleDnsService } returns dns
    }

    @After fun tearDown() {
        unmockkObject(RetrofitClient)
        Dispatchers.resetMain()
    }

    @Test fun `donaciones privadas suman los aportes y se limpian ante una sesion vencida`() = runTest {
        val vm = FormularioViewModel2()
        val items = listOf(ColaboradorResponse(montoDonacion = 3000), ColaboradorResponse(montoDonacion = 7000))
        coEvery { api.obtenerMisColaboraciones("Bearer jwt") } returns Response.success(items)
        vm.cargarMisColaboraciones("jwt")
        advanceUntilIdle()
        assertEquals(items, vm.misColaboraciones.value)
        assertEquals(10000, vm.resumenDonaciones.value.total)
        assertEquals(2, vm.resumenDonaciones.value.cantidad)
        coEvery { api.obtenerMisColaboraciones(any()) } returns Response.error(403, """{"detail":"Acceso rechazado"}""".toResponseBody())
        vm.cargarMisColaboraciones("jwt")
        advanceUntilIdle()
        assertEquals("Acceso rechazado", vm.errorMis.value)
        coEvery { api.obtenerMisColaboraciones(any()) } throws IOException()
        vm.cargarMisColaboraciones("jwt")
        advanceUntilIdle()
        assertTrue(vm.errorMis.value.contains("conexión"))
        coEvery { api.obtenerMisColaboraciones(any()) } returns Response.error(401, "".toResponseBody())
        vm.cargarMisColaboraciones("jwt")
        advanceUntilIdle()
        assertTrue(vm.sesionExpirada)
        assertTrue(vm.misColaboraciones.value.isEmpty())
        vm.cargarMisColaboraciones("")
        assertFalse(vm.sesionExpirada)
    }

    @Test fun `lista publica muestra los resultados y conserva mensajes del backend`() = runTest {
        val vm = FormularioViewModel2()
        val items = listOf(ColaboradorPublico(nombre = "Alba"))
        coEvery { api.obtenerColaboradoresPublicos() } returns Response.success(items)
        vm.cargarColaboradoresPublicos()
        advanceUntilIdle()
        assertEquals(items, vm.colaboradoresPublicos.value)
        coEvery { api.obtenerColaboradoresPublicos() } returns Response.error(500, """{"detail":"Temporal"}""".toResponseBody())
        vm.cargarColaboradoresPublicos()
        advanceUntilIdle()
        assertEquals("Temporal", vm.errorPublicos.value)
        coEvery { api.obtenerColaboradoresPublicos() } throws IOException()
        vm.cargarColaboradoresPublicos()
        advanceUntilIdle()
        assertTrue(vm.errorPublicos.value.contains("conexión"))
    }

    @Test fun `tipos de cambio se guardan por moneda y comunican fallas`() = runTest {
        val repo = MonedaRepository()
        val clp = mapOf("USD" to 0.001)
        coEvery { rates.obtenerTasas("CLP") } returns Response.success(ExchangeRateResponse(rates = clp))
        assertEquals(clp, repo.obtenerTasas().getOrThrow())
        assertEquals(clp, repo.obtenerTasas().getOrThrow())
        coVerify(exactly = 1) { rates.obtenerTasas("CLP") }
        coEvery { rates.obtenerTasas("USD") } returns Response.error(503, "".toResponseBody())
        assertTrue(repo.obtenerTasas("USD").exceptionOrNull()!!.message!!.contains("503"))
        coEvery { rates.obtenerTasas("USD") } throws IOException("Sin red")
        assertEquals("Sin red", repo.obtenerTasas("USD").exceptionOrNull()!!.message)
    }

    @Test fun `validacion de correo distingue dominios inexistentes de caidas de DNS`() = runTest {
        val repo = ValidacionRepository()
        assertFalse(repo.validarEmail("sin-dominio").getOrThrow())
        coEvery { dns.resolverMx("example.com", "MX") } returns Response.success(GoogleDnsResponse(Status = 0))
        assertTrue(repo.validarEmail("persona@example.com").getOrThrow())
        coEvery { dns.resolverMx("example.com", "MX") } returns Response.success(GoogleDnsResponse(Status = 3))
        assertFalse(repo.validarEmail("persona@example.com").getOrThrow())
        coEvery { dns.resolverMx("example.com", "MX") } returns Response.error(503, "".toResponseBody())
        assertTrue(repo.validarEmail("persona@example.com").getOrThrow())
        coEvery { dns.resolverMx("example.com", "MX") } throws IOException()
        assertTrue(repo.validarEmail("persona@example.com").getOrThrow())
        assertTrue(repo.validarTelefono("12345678").getOrThrow())
    }
}
