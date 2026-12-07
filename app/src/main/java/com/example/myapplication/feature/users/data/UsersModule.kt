package com.example.myapplication.feature.users.data

import com.example.myapplication.core.network.MainRetrofit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UsersModule {

    @Provides
    @Singleton
    fun provideUserApi(
        @MainRetrofit retrofit: Retrofit
    ): UserApi = retrofit.create(UserApi::class.java)
}