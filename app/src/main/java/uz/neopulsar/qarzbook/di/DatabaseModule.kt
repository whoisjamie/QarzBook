package uz.neopulsar.qarzbook.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.db.dao.ActivityEventDao
import uz.neopulsar.qarzbook.data.db.dao.DebtDao
import uz.neopulsar.qarzbook.data.db.dao.PersonDao
import uz.neopulsar.qarzbook.data.db.dao.RepaymentDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): QarzBookDatabase =
        Room.databaseBuilder(
            context,
            QarzBookDatabase::class.java,
            QarzBookDatabase.NAME,
        ).build()

    @Provides
    fun providePersonDao(database: QarzBookDatabase): PersonDao = database.personDao()

    @Provides
    fun provideDebtDao(database: QarzBookDatabase): DebtDao = database.debtDao()

    @Provides
    fun provideRepaymentDao(database: QarzBookDatabase): RepaymentDao = database.repaymentDao()

    @Provides
    fun provideActivityEventDao(database: QarzBookDatabase): ActivityEventDao =
        database.activityEventDao()
}
