package com.example.albalab.data.remote

import com.example.albalab.data.remote.dto.ColaboradorPublico
import com.example.albalab.data.remote.dto.ColaboradorRequest
import com.example.albalab.data.remote.dto.ColaboradorResponse
import com.example.albalab.data.remote.dto.ConfirmarPagoRequest
import com.example.albalab.data.remote.dto.EmailNotificacionRequest
import com.example.albalab.data.remote.dto.HistorialCompraRequest
import com.example.albalab.data.remote.dto.HistorialCompraResponse
import com.example.albalab.data.remote.dto.LoginResponse
import com.example.albalab.data.remote.dto.PagoWebpayResponse
import com.example.albalab.model.Usuario
import com.example.albalab.data.remote.dto.WebpayRequest
import com.example.albalab.data.remote.dto.WebpayResponse
import com.example.albalab.data.remote.dto.ActualizarPerfilRequest
import com.example.albalab.data.remote.dto.CambiarRolRequest
import com.example.albalab.data.remote.dto.ConfirmarRecuperacionRequest
import com.example.albalab.data.remote.dto.CuentaResponse
import com.example.albalab.data.remote.dto.SolicitarRecuperacionRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AlbalabApi {
    // Cambiamos Response<String> por Response<ResponseBody>
    @POST("api/auth/registro")
    suspend fun registrarUsuario(@Body usuario: Usuario): Response<ResponseBody>

    @POST("api/auth/login")
    suspend fun loginUsuario(@Body usuario: Usuario): Response<LoginResponse>

    @POST("api/auth/recuperacion")
    suspend fun solicitarRecuperacion(@Body request: SolicitarRecuperacionRequest): Response<Void>

    @POST("api/auth/recuperacion/confirmar")
    suspend fun confirmarRecuperacion(@Body request: ConfirmarRecuperacionRequest): Response<Void>

    @GET("api/usuarios/me")
    suspend fun obtenerPerfil(@Header("Authorization") authorization: String): Response<CuentaResponse>

    @PUT("api/usuarios/me")
    suspend fun actualizarPerfil(
        @Header("Authorization") authorization: String,
        @Body request: ActualizarPerfilRequest
    ): Response<CuentaResponse>

    @GET("api/usuarios")
    suspend fun listarCuentas(@Header("Authorization") authorization: String): Response<List<CuentaResponse>>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long,
        @Body request: CambiarRolRequest
    ): Response<CuentaResponse>

    @GET("api/colaboradores/mios")
    suspend fun obtenerMisColaboraciones(
        @Header("Authorization") authorization: String
    ): Response<List<ColaboradorResponse>>

    @GET("api/colaboradores/publicos")
    suspend fun obtenerColaboradoresPublicos(): Response<List<ColaboradorPublico>>

    @POST("api/colaboradores")
    suspend fun crearColaboracion(
        @Header("Authorization") authorization: String,
        @Body request: ColaboradorRequest
    ): Response<ColaboradorResponse>

    @POST("api/webpay/crear")
    suspend fun crearTransaccionWebpay(
        @Header("Authorization") authorization: String,
        @Body request: WebpayRequest
    ): Response<WebpayResponse>

    @POST("api/webpay/confirmar")
    suspend fun confirmarTransaccionWebpay(
        @Header("Authorization") authorization: String,
        @Body request: ConfirmarPagoRequest
    ): Response<PagoWebpayResponse>

    @POST("api/usuarios/notificaciones/email")
    suspend fun enviarEmailNotificacion(
        @Header("Authorization") authorization: String,
        @Body request: EmailNotificacionRequest
    ): Response<ResponseBody>

    @POST("api/historial/compras")
    suspend fun guardarCompraHistorial(
        @Header("Authorization") authorization: String,
        @Body request: HistorialCompraRequest
    ): Response<HistorialCompraResponse>

    @GET("api/historial/compras")
    suspend fun obtenerComprasHistorial(
        @Header("Authorization") authorization: String
    ): Response<List<HistorialCompraResponse>>
}
