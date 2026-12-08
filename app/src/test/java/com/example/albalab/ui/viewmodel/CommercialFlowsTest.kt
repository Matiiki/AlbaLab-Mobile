package com.example.albalab.ui.viewmodel

import com.example.albalab.data.remote.AlbalabApi
import com.example.albalab.data.remote.ProductApi
import com.example.albalab.data.remote.RetrofitClient
import com.example.albalab.data.remote.UguuApi
import com.example.albalab.data.remote.dto.*
import com.example.albalab.model.ProductoModel
import com.example.albalab.model.ProductoRequest
import io.mockk.*
import java.io.File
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
class CommercialFlowsTest {
    private val api = mockk<AlbalabApi>()
    private val products = mockk<ProductApi>()
    private val upload = mockk<UguuApi>()

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkObject(RetrofitClient)
        every { RetrofitClient.apiService } returns api
        every { RetrofitClient.productApiService } returns products
        every { RetrofitClient.uguuService } returns upload
    }

    @After fun tearDown() {
        unmockkObject(RetrofitClient)
        Dispatchers.resetMain()
    }

    private fun <T> error(status: Int): Response<T> = Response.error(status, "".toResponseBody())

    @Test fun `catalogo carga productos y comunica permisos y fallas de red`() = runTest {
        val vm = ProductoViewModel()
        val item = ProductoModel(7, "Libro", 3000)
        coEvery { products.listarProductos(null) } returns Response.success(listOf(item))
        vm.cargarProductos()
        advanceUntilIdle()
        assertEquals(listOf(item), vm.productos)
        coEvery { products.listarProductos(null) } returns error(403)
        vm.cargarProductos()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("catálogo"))
        coEvery { products.listarProductos(null) } returns error(500)
        vm.cargarProductos()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("500"))
        coEvery { products.listarProductos(null) } throws IOException()
        vm.cargarProductos()
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        assertFalse(vm.cargando)
    }

    @Test fun `administracion de productos crea actualiza elimina y refleja errores`() = runTest {
        val vm = AdminProductoViewModel()
        val request = ProductoRequest("Libro", 3000)
        val item = ProductoModel(7, "Libro", 3000)
        coEvery { products.listarProductos("Bearer jwt") } returns Response.success(listOf(item))
        coEvery { products.crearProducto("Bearer jwt", request) } returns Response.success(item)
        coEvery { products.actualizarProducto("Bearer jwt", 7, request) } returns Response.success(item)
        coEvery { products.eliminarProducto("Bearer jwt", 7) } returns Response.success(Unit)
        var confirmaciones = 0
        vm.crearProducto("jwt", request) { confirmaciones++ }
        advanceUntilIdle()
        assertTrue(vm.mensajeExito.contains("creado"))
        assertEquals(listOf(item), vm.productos)
        vm.actualizarProducto("jwt", 7, request) { confirmaciones++ }
        advanceUntilIdle()
        assertTrue(vm.mensajeExito.contains("actualizado"))
        vm.eliminarProducto("jwt", 7) { confirmaciones++ }
        advanceUntilIdle()
        assertTrue(vm.mensajeExito.contains("eliminado"))
        assertEquals(3, confirmaciones)
        for ((status, detalle) in listOf(400 to "datos", 403 to "permisos", 404 to "existe", 409 to "ese nombre", 500 to "500")) {
            coEvery { products.actualizarProducto(any(), any(), any()) } returns error(status)
            vm.actualizarProducto("jwt", 7, request) { fail() }
            advanceUntilIdle()
            assertTrue("HTTP $status: ${vm.mensajeError}", vm.mensajeError.contains(detalle))
        }
        coEvery { products.listarProductos(any()) } throws IOException()
        vm.cargarProductos("jwt")
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        coEvery { products.crearProducto(any(), any()) } throws IOException()
        vm.crearProducto("jwt", request) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("guardar"))
        coEvery { products.eliminarProducto(any(), any()) } returns error(404)
        vm.eliminarProducto("jwt", 7) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("no existe"))
        coEvery { products.eliminarProducto(any(), any()) } throws IOException()
        vm.eliminarProducto("jwt", 7) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("conexión"))
        vm.limpiarProductos()
        assertTrue(vm.productos.isEmpty())
    }

    @Test fun `subida publica url solo cuando el proveedor confirma y rechaza errores`() = runTest {
        val vm = AdminProductoViewModel()
        val foto = File("foto-de-prueba.jpg")
        coEvery { upload.subirArchivo(any()) } returns Response.success(
            UguuUploadResponse(success = true, files = listOf(UguuFile(url = "https://example.invalid/foto.jpg")))
        )
        var url: String? = null
        vm.subirImagenProducto(foto) { url = it }
        advanceUntilIdle()
        assertEquals("https://example.invalid/foto.jpg", url)
        coEvery { upload.subirArchivo(any()) } returns error(503)
        vm.subirImagenProducto(foto) { fail() }
        advanceUntilIdle()
        assertTrue(vm.mensajeError.contains("503"))
        coEvery { upload.subirArchivo(any()) } throws IOException("Sin red")
        vm.subirImagenProducto(foto) { fail() }
        advanceUntilIdle()
        assertEquals("Sin red", vm.mensajeError)
    }

    @Test fun `webpay aprobado registra colaboracion una vez y reintenta sin cobrar`() = runTest {
        val vm = WebpayViewModel()
        val donacion = ColaboradorRequest("Ana", montoDonacion = 3000, esAnonimo = false, webpayOrden = "DON-1")
        coEvery { api.crearTransaccionWebpay("Bearer jwt", any()) } returns Response.success(
            WebpayResponse(ordenCompra = "DON-1", token = "pago", url = "https://example.invalid/pago")
        )
        coEvery { api.confirmarTransaccionWebpay("Bearer jwt", ConfirmarPagoRequest("pago")) } returns
            Response.success(PagoWebpayResponse(estado = "APROBADA"))
        coEvery { api.crearColaboracion("Bearer jwt", donacion) } throws IOException()
        vm.iniciarPago(1, 3000.0, "jwt", "DON-1", donacion)
        advanceUntilIdle()
        assertEquals("pago", vm.webpayToken)
        vm.confirmarPago("jwt")
        advanceUntilIdle()
        assertTrue(vm.pagoAprobado)
        assertFalse(vm.pagoTerminado)
        assertTrue(vm.errorColaboracion!!.contains("no se volverá a cobrar"))
        coEvery { api.crearColaboracion("Bearer jwt", donacion) } returns error(503)
        vm.reintentarProceso()
        advanceUntilIdle()
        assertNotNull(vm.errorColaboracion)
        coEvery { api.crearColaboracion("Bearer jwt", donacion) } returns Response.success(ColaboradorResponse())
        vm.reintentarProceso()
        advanceUntilIdle()
        assertTrue(vm.pagoTerminado)
        assertNull(vm.errorColaboracion)
        vm.reintentarProceso()
        coVerify(exactly = 1) { api.crearTransaccionWebpay(any(), any()) }
        coVerify(exactly = 1) { api.confirmarTransaccionWebpay(any(), any()) }
        coVerify(exactly = 3) { api.crearColaboracion(any(), any()) }
    }

    @Test fun `webpay distingue rechazo falla temporal y sesion vencida`() = runTest {
        val vm = WebpayViewModel()
        coEvery { api.crearTransaccionWebpay(any(), any()) } returns error(401)
        vm.iniciarPago(1, 3000.0, "jwt")
        advanceUntilIdle()
        assertTrue(vm.sesionExpirada)
        coEvery { api.crearTransaccionWebpay(any(), any()) } returns error(500)
        vm.iniciarPago(2, 3000.0, "jwt")
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("crear"))
        coEvery { api.crearTransaccionWebpay(any(), any()) } throws IOException()
        vm.reintentarProceso()
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("conectar"))
        coEvery { api.crearTransaccionWebpay(any(), any()) } returns Response.success(WebpayResponse())
        vm.reintentarProceso()
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("sin URL"))
        coEvery { api.crearTransaccionWebpay(any(), any()) } returns
            Response.success(WebpayResponse(token = "pago", url = "https://example.invalid/pago"))
        vm.reintentarProceso()
        advanceUntilIdle()
        coEvery { api.confirmarTransaccionWebpay(any(), any()) } throws IOException()
        vm.confirmarPago("jwt")
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("conexión"))
        coEvery { api.confirmarTransaccionWebpay(any(), any()) } returns error(503)
        vm.reintentarProceso()
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("confirmar el pago:"))
        coEvery { api.confirmarTransaccionWebpay(any(), any()) } returns
            Response.success(PagoWebpayResponse(estado = "RECHAZADA"))
        vm.reintentarProceso()
        advanceUntilIdle()
        assertTrue(vm.mensajeError!!.contains("RECHAZADA"))
        assertFalse(vm.pagoTerminado)
        vm.reintentarProceso()
        advanceUntilIdle()
        assertEquals("pago", vm.webpayToken)
        coEvery { api.confirmarTransaccionWebpay(any(), any()) } returns
            Response.success(PagoWebpayResponse(estado = "APROBADA"))
        vm.confirmarPago("jwt")
        advanceUntilIdle()
        assertTrue(vm.pagoTerminado)
        coVerify(exactly = 0) { api.crearColaboracion(any(), any()) }
    }
}
