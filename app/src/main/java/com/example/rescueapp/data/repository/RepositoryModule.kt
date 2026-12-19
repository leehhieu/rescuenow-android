package com.example.rescueapp.data.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository

    @Binds
    abstract fun bindRequestRepository(impl: RequestRepositoryImpl): RequestRepository

    @Binds
    abstract fun bindCompanyDirectoryRepository(impl: CompanyDirectoryRepositoryImpl): CompanyDirectoryRepository

    @Binds
    abstract fun bindCompanyRepository(impl: CompanyRepositoryImpl): CompanyRepository

    @Binds
    abstract fun bindAdminRepository(impl: AdminRepositoryImpl): AdminRepository
}
