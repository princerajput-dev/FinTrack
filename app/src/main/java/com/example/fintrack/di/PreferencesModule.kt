package com.example.fintrack.di

import com.example.fintrack.data.preferences.AppPreferences
import com.example.fintrack.data.preferences.FinTrackPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {
    @Binds
    @Singleton
    abstract fun bindFinTrackPreferences(appPreferences: AppPreferences): FinTrackPreferences
}
