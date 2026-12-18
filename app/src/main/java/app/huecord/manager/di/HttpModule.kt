package app.huecord.manager.di

import app.huecord.manager.network.service.HttpService
import app.huecord.manager.network.service.RestService
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.Dns
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import java.net.Inet6Address
import java.net.InetAddress

val httpModule = module {

    fun provideJson() = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun provideHttpClient(json: Json) = HttpClient(OkHttp) {
        engine {
            config {
                dns(Ipv4First)
                retryOnConnectionFailure(true)
            }
        }

        install(ContentNegotiation) {
            json(json)
        }

        install(HttpTimeout) {
            socketTimeoutMillis = 15000
            connectTimeoutMillis = 10000
        }
    }

    singleOf(::provideJson)
    singleOf(::provideHttpClient)
    singleOf(::HttpService)
    singleOf(::RestService)
}

private const val MAX_ADDRESSES = 2

private object Ipv4First : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        Dns.SYSTEM.lookup(hostname).sortedBy { it is Inet6Address }.take(MAX_ADDRESSES)
}
