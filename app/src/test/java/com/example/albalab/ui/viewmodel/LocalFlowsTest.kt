package com.example.albalab.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.albalab.core.camera.CamaraUriFactory
import com.example.albalab.data.local.*
import com.example.albalab.data.remote.AlbalabApi
import com.example.albalab.data.remote.RetrofitClient
import com.example.albalab.data.remote.dto.HistorialCompraRequest
import com.example.albalab.data.remote.dto.HistorialCompraResponse
import com.example.albalab.data.repository.DonacionRepository
import com.example.albalab.model.ContenidoDefaults
import com.example.albalab.model.ProductoModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class LocalFlowsTest {
    @get:Rule val temp = TemporaryFolder()
    private val dao = mockk<AlbaLabDao>()
    private val api = mockk<AlbalabApi>()
    private val app = mockk<Application>()

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkObject(AlbaLabDatabase.Companion, RetrofitClient)
        val db = mockk<AlbaLabDatabase>()
        every { AlbaLabDatabase.obtenerDatabase(app) } returns db
        every { db.albaLabDao() } returns dao
        every { RetrofitClient.apiService } returns api
    }

    @After fun tearDown() {
        unmockkObject(AlbaLabDatabase.Companion, RetrofitClient)
        Dispatchers.resetMain()
    }

    @Test fun `contacto comprueba errores y guarda datos validos en Room`() = runTest {
        every { dao.obtenerContactos() } returns flowOf(emptyList())
        coEvery { dao.insertarContacto(any()) } just Runs
        val vm = FormularioViewModel(app)
        vm.guardar { fail() }
        assertNotNull(vm.errores.value.nombre)
        assertNotNull(vm.errores.value.motivo)
        assertNotNull(vm.errores.value.cantidadParticipantes)
        assertNotNull(vm.errores.value.aceptaTerminos)
        assertNotNull(vm.errores.value.fecha)
        assertNotNull(vm.errores.value.lugar)
        vm.actualizarNombre("Al")
        vm.actualizarMotivo("abc")
        vm.actualizarCantidadParticipantes("0")
        assertFalse(vm.validarFormulario())
        assertTrue(vm.errores.value.nombre!!.contains("3 caracteres"))
        assertTrue(vm.errores.value.motivo!!.contains("5 caracteres"))
        assertTrue(vm.errores.value.cantidadParticipantes!!.contains("mayor"))
        vm.actualizarCantidadParticipantes("abc")
        assertEquals(0, vm.formulario.value.cantidadParticipantes)
        vm.actualizarCantidadParticipantes("")
        assertNull(vm.formulario.value.cantidadParticipantes)
        vm.actualizarNombre("Alba")
        vm.actualizarMotivo("Coordinar visita")
        vm.actualizarCantidadParticipantes("12")
        vm.actualizarAceptaTerminos(true)
        vm.actualizarSolicitaSeguimiento(true)
        vm.actualizarFecha(123L)
        vm.actualizarLugar("Santiago")
        var guardado = false
        vm.guardar { guardado = true }
        advanceUntilIdle()
        assertTrue(guardado)
        assertEquals(FormularioErrores(), vm.errores.value)
        assertTrue(vm.formulario.value.nombre.isEmpty())
        coVerify(exactly = 1) {
            dao.insertarContacto(match {
                it.nombre == "Alba" && it.motivo == "Coordinar visita" &&
                    it.cantidadParticipantes == 12 && it.aceptaTerminos && it.solicitaSeguimiento &&
                    it.fecha == 123L && it.lugar == "Santiago"
            })
        }
    }

    @Test fun `compra guarda total y cantidades y usa Room cuando falla el historial remoto`() = runTest {
        val email = "persona@example.com"
        val art = ProductoModel(nombre = "Libro", precio = 2500)
        val local = CompraEntity(usuarioEmail = email, total = 5000, productos = "Libro x2")
        every { dao.obtenerComprasPorUsuario(email) } returns flowOf(listOf(local))
        coEvery { dao.insertarCompra(any()) } returns 1L
        coEvery { api.guardarCompraHistorial("Bearer jwt", HistorialCompraRequest("Libro x2", 5000)) } throws java.io.IOException()
        coEvery { api.obtenerComprasHistorial("Bearer jwt") } throws java.io.IOException()
        val vm = CompraViewModel(app)
        vm.guardarCompra("", "jwt", listOf(art))
        vm.guardarCompra(email, "jwt", listOf(art, art))
        advanceUntilIdle()
        assertEquals(listOf(local), vm.compras.value)
        coVerify(exactly = 1) { dao.insertarCompra(match { it.productos == "Libro x2" && it.total == 5000 }) }
        coVerify(exactly = 1) { api.guardarCompraHistorial("Bearer jwt", HistorialCompraRequest("Libro x2", 5000)) }
        coEvery { api.obtenerComprasHistorial("Bearer jwt") } returns Response.success(
            listOf(HistorialCompraResponse(7L, "", 123L, 9000, "Cuaderno"))
        )
        vm.cargarCompras(email, "jwt")
        advanceUntilIdle()
        val remota = vm.compras.value.single()
        assertEquals(email, remota.usuarioEmail)
        assertEquals(9000, remota.total)
        vm.cargarCompras("")
        assertTrue(vm.compras.value.isEmpty())
    }

    @Test fun `donacion anonima oculta nombre y foto y vincula al colaborador insertado`() = runTest {
        every { dao.obtenerColaboradores() } returns flowOf(emptyList())
        every { dao.obtenerDonaciones() } returns flowOf(emptyList())
        every { dao.obtenerColaboradoresConDonaciones() } returns flowOf(emptyList())
        coEvery { dao.insertarColaborador(any()) } returns 9L
        coEvery { dao.insertarDonacion(any()) } just Runs
        val repo = DonacionRepository(dao)
        repo.guardarDonacion("Ana", "foto", true, 3000, 123L)
        repo.guardarDonacion("Ana", "foto", false, 4000, 124L)
        coVerify {
            dao.insertarColaborador(match { it.nombre == "Anónimo" && it.fotoUri == null && it.esAnonimo })
            dao.insertarColaborador(match { it.nombre == "Ana" && it.fotoUri == "foto" && !it.esAnonimo })
            dao.insertarDonacion(match { it.colaboradorId == 9 && it.monto == 3000 && it.fecha == 123L })
        }
    }

    @Test fun `preferencias conservan tema y contenido y permiten restaurar los textos`() {
        val temaPrefs = mockk<SharedPreferences>()
        val temaEditor = mockk<SharedPreferences.Editor>()
        every { app.getSharedPreferences("albalab_preferencias", Context.MODE_PRIVATE) } returns temaPrefs
        every { temaPrefs.getBoolean("modo_oscuro", false) } returnsMany listOf(false, true)
        every { temaPrefs.edit() } returns temaEditor
        every { temaEditor.putBoolean("modo_oscuro", true) } returns temaEditor
        every { temaEditor.apply() } just Runs
        val tema = ThemeViewModel(app)
        assertFalse(tema.modoOscuro)
        tema.actualizarModoOscuro(true)
        verify { temaEditor.putBoolean("modo_oscuro", true); temaEditor.apply() }
        assertTrue(ThemeViewModel(app).modoOscuro)
        val contenidoPrefs = mockk<SharedPreferences>()
        val contenidoEditor = mockk<SharedPreferences.Editor>()
        every { app.applicationContext } returns app
        every { app.getSharedPreferences("albalab_contenido", Context.MODE_PRIVATE) } returns contenidoPrefs
        every { contenidoPrefs.getString(any(), any()) } answers { secondArg() }
        every { contenidoPrefs.edit() } returns contenidoEditor
        every { contenidoEditor.putString(any(), any()) } returns contenidoEditor
        every { contenidoEditor.clear() } returns contenidoEditor
        every { contenidoEditor.apply() } just Runs
        val vm = ContenidoViewModel(app)
        val nuevo = ContenidoDefaults.items.map { it.copy(titulo = "Editado") }
        vm.guardar(nuevo)
        assertEquals(nuevo, ContenidoViewModel(app).contenidos.value)
        nuevo.forEach { item -> verify { contenidoEditor.putString("${item.clave}_titulo", "Editado") } }
        vm.restaurar()
        assertEquals(ContenidoDefaults.items, vm.contenidos.value)
        verify { contenidoEditor.clear() }
    }

    @Test fun `camara crea un archivo temporal y lo comparte con la autoridad de la app`() {
        val uri = mockk<Uri>()
        val context = mockk<Context>()
        every { context.cacheDir } returns temp.root
        every { context.packageName } returns "com.example.albalab"
        mockkStatic(FileProvider::class)
        try {
            val archivo = slot<File>()
            every { FileProvider.getUriForFile(context, "com.example.albalab.fileprovider", capture(archivo)) } returns uri
            assertEquals(uri, CamaraUriFactory.crearUri(context))
            assertTrue(archivo.captured.isFile)
            assertEquals("camera", archivo.captured.parentFile!!.name)
            assertEquals("jpg", archivo.captured.extension)
            assertEquals(uri, CamaraUriFactory.crearUri(context))
            verify(exactly = 2) { FileProvider.getUriForFile(context, "com.example.albalab.fileprovider", any()) }
        } finally {
            unmockkStatic(FileProvider::class)
        }
    }

    @Test fun `camara explica el fallo si la carpeta de cache no permite crear el directorio`() {
        val context = mockk<Context>()
        every { context.cacheDir } returns temp.newFile("cache-bloqueado")
        val error = assertThrows(IllegalStateException::class.java) { CamaraUriFactory.crearUri(context) }
        assertTrue(error.message!!.contains("directorio"))
    }
}
