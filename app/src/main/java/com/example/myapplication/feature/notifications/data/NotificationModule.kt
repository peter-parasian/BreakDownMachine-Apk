package com.example.myapplication.feature.notifications.data

import com.example.myapplication.core.network.MainRetrofit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NotificationModule {

    @Provides
    @Singleton
    fun provideNotificationApi(
        @MainRetrofit retrofit: Retrofit
    ): NotificationApi = retrofit.create(NotificationApi::class.java)
}