package com.example.myapplication.core.network

import com.example.myapplication.BuildConfig
import com.example.myapplication.core.network.api.AuthApi
import com.example.myapplication.core.network.api.AuthRefreshApi
import com.example.myapplication.core.network.api.DashboardApi
import com.example.myapplication.core.network.api.MasterApi
import com.example.myapplication.core.network.api.NotificationApi
import com.example.myapplication.core.network.api.UserApi
import com.example.myapplication.core.network.api.WorkflowApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RefreshOkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class MainOkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RefreshRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class MainRetrofit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideConverterFactory(json: Json): Converter.Factory =
        json.asConverterFactory("application/json".toMediaType())

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

    @Provides
    @Singleton
    fun provideIpv4FirstDns(): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            return Dns.SYSTEM.lookup(hostname).sortedBy { if (it is Inet4Address) 0 else 1 }
        }
    }

    @Provides
    @Singleton
    fun provideLocalBypassProxySelector(): ProxySelector = object : ProxySelector() {
        private val defaultSelector = getDefault()

        override fun select(uri: URI?): List<Proxy> {
            val host = uri?.host?.lowercase().orEmpty()
            if (isLocalOrPrivateHost(host)) {
                return listOf(Proxy.NO_PROXY)
            }
            return defaultSelector?.select(uri) ?: listOf(Proxy.NO_PROXY)
        }

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
            defaultSelector?.connectFailed(uri, sa, ioe)
        }

        private fun isLocalOrPrivateHost(host: String): Boolean {
            if (host.isEmpty()) return false
            if (host == "localhost" || host == "127.0.0.1" || host == "::1" ||
                host == "10.0.2.2" || host == "10.0.3.2"
            ) {
                return true
            }
            if (host.startsWith("10.") || host.startsWith("192.168.")) return true
            if (host.startsWith("172.")) {
                val secondOctet = host.substringAfter("172.").substringBefore('.').toIntOrNull()
                if (secondOctet != null && secondOctet in 16..31) return true
            }
            return false
        }
    }

    @Provides
    @Singleton
    @RefreshOkHttpClient
    fun provideRefreshOkHttpClient(
        dns: Dns,
        proxySelector: ProxySelector,
        dynamicBaseUrlInterceptor: DynamicBaseUrlInterceptor,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .dns(dns)
        .proxySelector(proxySelector)
        .connectionPool(ConnectionPool(5, 30, TimeUnit.SECONDS))
        .retryOnConnectionFailure(true)
        .addInterceptor(dynamicBaseUrlInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @RefreshRetrofit
    fun provideRefreshRetrofit(
        @RefreshOkHttpClient refreshClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): Retrofit = Retrofit.Builder()
        .baseUrl("http://127.0.0.1/")
        .client(refreshClient)
        .addConverterFactory(converterFactory)
        .build()

    @Provides
    @Singleton
    fun provideAuthRefreshApi(
        @RefreshRetrofit refreshRetrofit: Retrofit
    ): AuthRefreshApi = refreshRetrofit.create(AuthRefreshApi::class.java)

    @Provides
    @Singleton
    @MainOkHttpClient
    fun provideMainOkHttpClient(
        dns: Dns,
        proxySelector: ProxySelector,
        dynamicBaseUrlInterceptor: DynamicBaseUrlInterceptor,
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .dns(dns)
        .proxySelector(proxySelector)
        .connectionPool(ConnectionPool(5, 30, TimeUnit.SECONDS))
        .retryOnConnectionFailure(true)
        .addInterceptor(dynamicBaseUrlInterceptor)
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @MainRetrofit
    fun provideMainRetrofit(
        @MainOkHttpClient mainClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): Retrofit = Retrofit.Builder()
        .baseUrl("http://127.0.0.1/")
        .client(mainClient)
        .addConverterFactory(converterFactory)
        .build()

    @Provides
    @Singleton
    fun provideAuthApi(@MainRetrofit retrofit: Retrofit): AuthApi =
        retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideDashboardApi(@MainRetrofit retrofit: Retrofit): DashboardApi =
        retrofit.create(DashboardApi::class.java)

    @Provides
    @Singleton
    fun provideMasterApi(@MainRetrofit retrofit: Retrofit): MasterApi =
        retrofit.create(MasterApi::class.java)

    @Provides
    @Singleton
    fun provideUserApi(@MainRetrofit retrofit: Retrofit): UserApi =
        retrofit.create(UserApi::class.java)

    @Provides
    @Singleton
    fun provideWorkflowApi(@MainRetrofit retrofit: Retrofit): WorkflowApi =
        retrofit.create(WorkflowApi::class.java)

    @Provides
    @Singleton
    fun provideNotificationApi(@MainRetrofit retrofit: Retrofit): NotificationApi =
        retrofit.create(NotificationApi::class.java)
}