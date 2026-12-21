package com.broeski.launcher.di

import com.broeski.launcher.data.repository.AndroidAppRepository
import com.broeski.launcher.data.repository.AppRepository
import com.broeski.launcher.data.repository.DataStoreThemeRepository
import com.broeski.launcher.data.repository.ThemeRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindModule {
    @Binds
    @Singleton
    abstract fun bindAppRepository(impl: AndroidAppRepository): AppRepository

    @Binds
    @Singleton
    abstract fun bindThemeRepository(impl: DataStoreThemeRepository): ThemeRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AppProvideModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
