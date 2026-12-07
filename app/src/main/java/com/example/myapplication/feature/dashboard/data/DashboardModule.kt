package com.example.myapplication.feature.dashboard.data

import com.example.myapplication.core.network.MainRetrofit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DashboardModule {

    @Provides
    @Singleton
    fun provideDashboardApi(
        @MainRetrofit retrofit: Retrofit
    ): DashboardApi = retrofit.create(DashboardApi::class.java)
}