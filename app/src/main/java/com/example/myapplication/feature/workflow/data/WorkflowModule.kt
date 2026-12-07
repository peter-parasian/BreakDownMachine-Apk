package com.example.myapplication.feature.workflow.data

import com.example.myapplication.core.network.MainRetrofit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WorkflowModule {

    @Provides
    @Singleton
    fun provideWorkflowApi(
        @MainRetrofit retrofit: Retrofit
    ): WorkflowApi = retrofit.create(WorkflowApi::class.java)
}