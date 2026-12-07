package com.example.myapplication.feature.masterdata.data

import com.example.myapplication.core.network.MainRetrofit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MasterDataModule {

    @Provides
    @Singleton
    fun provideMasterApi(
        @MainRetrofit retrofit: Retrofit
    ): MasterApi = retrofit.create(MasterApi::class.java)
}