package com.aneez.SketchStudio.core.storage.di

import android.content.Context
import androidx.room.Room
import com.aneez.SketchStudio.core.storage.dao.ProjectDao
import com.aneez.SketchStudio.core.storage.db.SketchStudioDatabase
import com.aneez.SketchStudio.core.storage.repository.ProjectRepository
import com.aneez.SketchStudio.core.storage.repository.ProjectRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for dependency injection of Database and Repository components.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        impl: ProjectRepositoryImpl
    ): ProjectRepository

    companion object {
        
        @Provides
        @Singleton
        fun provideDatabase(
            @ApplicationContext context: Context
        ): SketchStudioDatabase {
            return Room.databaseBuilder(
                context,
                SketchStudioDatabase::class.java,
                "sketch_studio_db"
            ).fallbackToDestructiveMigration()
             .build()
        }

        @Provides
        @Singleton
        fun provideProjectDao(
            db: SketchStudioDatabase
        ): ProjectDao {
            return db.projectDao()
        }
    }
}
