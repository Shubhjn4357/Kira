package com.emptysol.kira.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LocalVaultEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KiraDatabase : RoomDatabase() {
    abstract fun vaultDao(): LocalVaultDao

    companion object {
        @Volatile
        private var instance: KiraDatabase? = null

        fun getInstance(context: Context): KiraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KiraDatabase::class.java,
                    "kira_offline_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
