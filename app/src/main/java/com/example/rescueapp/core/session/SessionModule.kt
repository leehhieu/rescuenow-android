package com.example.rescueapp.core.session

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {

    @Binds
    abstract fun bindSessionStorage(impl: DataStoreSessionStorage): SessionStorage

    @Binds
    abstract fun bindSelectedLocationStore(impl: DataStoreSelectedLocationStore): SelectedLocationStore
}
