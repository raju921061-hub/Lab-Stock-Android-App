package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.InventoryDao
import com.example.data.dao.LogDao
import com.example.data.dao.StudentDao
import com.example.data.entities.InventoryEntity
import com.example.data.entities.LogEntity
import com.example.data.entities.StudentEntity
import com.example.security.SecurityUtils
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
  entities = [StudentEntity::class, InventoryEntity::class, LogEntity::class],
  version = 4,
  exportSchema = false,
)
abstract class LabStockDatabase : RoomDatabase() {
  abstract fun studentDao(): StudentDao

  abstract fun inventoryDao(): InventoryDao

  abstract fun logDao(): LogDao

  companion object {
    const val DATABASE_NAME = "labstock.db"

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE inventory ADD COLUMN referenceImagePath TEXT")
          db.execSQL("ALTER TABLE logs ADD COLUMN issueCode TEXT")
          db.execSQL("ALTER TABLE logs ADD COLUMN returnPhotoPath TEXT")
          db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_logs_issueCode ON logs(issueCode)")
        }
      }

    val MIGRATION_2_3: Migration =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE logs ADD COLUMN zoneId TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE logs ADD COLUMN offsetSeconds INTEGER NOT NULL DEFAULT 0")
          // One-time cleanup of preloaded demo records from earlier app versions.
          // Runs only once during v2 -> v3 upgrade; never clears teacher-entered data on launch.
          db.execSQL("DELETE FROM logs")
          db.execSQL("DELETE FROM inventory")
          db.execSQL("DELETE FROM students")
        }
      }

    val MIGRATION_3_4: Migration =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("CREATE INDEX IF NOT EXISTS index_students_trade ON students(trade)")
          db.execSQL("CREATE INDEX IF NOT EXISTS index_students_branch ON students(branch)")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_inventory_availableQuantity ON inventory(availableQuantity)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_logs_relatedIssueLogId_eventType ON logs(relatedIssueLogId, eventType)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_logs_eventType_studentId ON logs(eventType, studentId)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_logs_eventType_componentId ON logs(eventType, componentId)"
          )
        }
      }

    @Volatile
    private var INSTANCE: LabStockDatabase? = null

    fun getInstance(context: Context): LabStockDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: run {
              val appContext = context.applicationContext
              val builder =
                Room.databaseBuilder(
                  appContext,
                  LabStockDatabase::class.java,
                  DATABASE_NAME,
                )
                  .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                  .addCallback(
                    object : Callback() {
                      override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.setForeignKeyConstraintsEnabled(true)
                      }
                    }
                  )

              if (SecurityUtils.isSqlCipherNativeAvailable()) {
                val passphrase = SecurityUtils.getOrCreateDatabasePassphrase(appContext)
                val dbFile = appContext.getDatabasePath(DATABASE_NAME)
                SecurityUtils.migratePlaintextDatabaseIfNeeded(dbFile, passphrase)
                builder.openHelperFactory(SupportOpenHelperFactory(passphrase))
              }

              builder.build().also { INSTANCE = it }
            }
        }
    }
  }
}
