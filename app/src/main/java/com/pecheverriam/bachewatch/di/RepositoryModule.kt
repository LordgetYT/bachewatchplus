package com.pecheverriam.bachewatch.di

import com.pecheverriam.bachewatch.data.repository.AuthRepositoryImpl
import com.pecheverriam.bachewatch.data.repository.ReportRepositoryImpl
import com.pecheverriam.bachewatch.domain.repository.AuthRepository
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindReportRepository(
        reportRepositoryImpl: ReportRepositoryImpl
    ): ReportRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository
}
