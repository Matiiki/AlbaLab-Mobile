package com.example.albalab.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class RetrofitClientTest {
    @Test
    fun `las APIs se crean como proxies reutilizables por interfaz`() {
        val servicios = listOf(
            { RetrofitClient.apiService }, { RetrofitClient.adminApiService },
            { RetrofitClient.productApiService }, { RetrofitClient.exchangeRateService },
            { RetrofitClient.abstractEmailService }, { RetrofitClient.numVerifyService },
            { RetrofitClient.cloudinaryService }, { RetrofitClient.uguuService },
            { RetrofitClient.googleDnsService }
        )
        val clientes = servicios.map { obtener ->
            obtener().also { cliente ->
                assertTrue(Proxy.isProxyClass(cliente.javaClass))
                assertSame(cliente, obtener())
            }
        }
        assertEquals(servicios.size, clientes.map { it.javaClass }.distinct().size)
    }

    @Test
    fun `usuario y webpay usan el gateway 9090`() {
        assertEquals(
            "http://192.168.1.100:9090/",
            RetrofitClient.BASE_URL
        )
    }

    @Test
    fun `el panel admin usa el puerto 9092`() {
        assertEquals(
            "http://192.168.1.100:9092/",
            RetrofitClient.ADMIN_BASE_URL
        )
    }

    @Test
    fun `la url de retorno de webpay apunta al gateway`() {
        assertEquals(
            "http://192.168.1.100:9090/api/webpay/retorno",
            RetrofitClient.WEBPAY_RETURN_URL
        )
    }
}
