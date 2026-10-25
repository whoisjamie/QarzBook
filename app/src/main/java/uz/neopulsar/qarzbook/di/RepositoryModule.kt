package uz.neopulsar.qarzbook.di

import android.content.Context
import androidx.work.WorkManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.neopulsar.qarzbook.data.prefs.DataStorePreferencesRepository
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.data.repository.ActivityRepositoryImpl
import uz.neopulsar.qarzbook.data.repository.DebtRepositoryImpl
import uz.neopulsar.qarzbook.data.repository.PersonRepositoryImpl
import uz.neopulsar.qarzbook.domain.repository.ActivityRepository
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * The local clock. Injected instead of calling [java.time.LocalDate.now] directly so date
     * dependent rules (overdue, due soon) can be tested deterministically.
     */
    @Provides
    @Singleton
    fun provideClock(): Clock = object : Clock() {
        override fun getZone(): java.time.ZoneId = java.time.ZoneId.systemDefault()
        override fun withZone(zone: java.time.ZoneId): Clock = Clock.system(zone)
        override fun instant(): java.time.Instant = java.time.Instant.now()
    }

    /**
     * WorkManager is initialized by the application (see [uz.neopulsar.qarzbook.QarzBookApplication]),
     * the instance is only handed out here.
     */
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPersonRepository(impl: PersonRepositoryImpl): PersonRepository

    @Binds
    @Singleton
    abstract fun bindDebtRepository(impl: DebtRepositoryImpl): DebtRepository

    @Binds
    @Singleton
    abstract fun bindActivityRepository(impl: ActivityRepositoryImpl): ActivityRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(
        impl: DataStorePreferencesRepository,
    ): PreferencesRepository
}
