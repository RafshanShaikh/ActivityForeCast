package com.example.activityforecast.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

// Qualifier annotation used to inject the IO coroutine dispatcher across layers.
// Makes background work easy to override with TestDispatchers during unit tests.
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

// Provides standard Kotlin CoroutineDispatchers through Hilt dependency injection.
// Keeps dispatcher selection out of business logic classes for clean unit testing.
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
