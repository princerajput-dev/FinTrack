package com.example.fintrack.di

import com.example.fintrack.data.backup.BackupService
import com.example.fintrack.data.backup.FinTrackBackupManager
import com.example.fintrack.data.repository.ExpenseRepository
import com.example.fintrack.data.repository.ExpenseRepositoryImpl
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
    abstract fun bindExpenseRepository(
        expenseRepositoryImpl: ExpenseRepositoryImpl
    ): ExpenseRepository

    @Binds
    @Singleton
    abstract fun bindBackupService(
        backupManager: FinTrackBackupManager
    ): BackupService
}
