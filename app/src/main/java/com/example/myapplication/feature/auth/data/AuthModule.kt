package com.example.myapplication.feature.auth.data

import com.example.myapplication.core.network.MainRetrofit
import com.example.myapplication.core.network.RefreshRetrofit
import com.example.myapplication.core.network.TokenRefresher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideAuthRefreshApi(
        @RefreshRetrofit refreshRetrofit: Retrofit
    ): AuthRefreshApi = refreshRetrofit.create(AuthRefreshApi::class.java)

    @Provides
    @Singleton
    fun provideTokenRefresher(
        authRefreshApi: AuthRefreshApi
    ): TokenRefresher = TokenRefresher { request ->
        authRefreshApi.refreshTokenBlocking(request)
    }

    @Provides
    @Singleton
    fun provideAuthApi(
        @MainRetrofit retrofit: Retrofit
    ): AuthApi = retrofit.create(AuthApi::class.java)
}