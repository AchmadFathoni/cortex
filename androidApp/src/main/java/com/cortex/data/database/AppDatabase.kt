package com.cortex.data.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection

@Database(
    entities = [CounterEntity::class],
    version = AppDatabase.SCHEMA_VERSION,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao

    companion object {
        const val DB_NAME = "cortex_database"
        const val SCHEMA_VERSION = 2

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare("ALTER TABLE counter ADD COLUMN targetDays INTEGER").step()
            }
        }
    }
}
