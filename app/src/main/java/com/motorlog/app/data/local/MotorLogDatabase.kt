package com.motorlog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.motorlog.app.data.local.dao.FacturaDao
import com.motorlog.app.data.local.dao.ServicioDao
import com.motorlog.app.data.local.dao.VehiculoDao
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.ServicioEntity
import com.motorlog.app.data.local.entity.VehiculoEntity

@Database(
    entities = [
        VehiculoEntity::class,
        FacturaEntity::class,
        ServicioEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MotorLogDatabase : RoomDatabase() {

    abstract fun vehiculoDao(): VehiculoDao
    abstract fun facturaDao(): FacturaDao
    abstract fun servicioDao(): ServicioDao

    companion object {
        @Volatile
        private var INSTANCE: MotorLogDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehiculos ADD COLUMN fechaProximaItv TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE facturas ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'EUR'")
                db.execSQL("UPDATE facturas SET currencyCode = moneda WHERE moneda IS NOT NULL AND length(moneda) > 0")
            }
        }

        fun getDatabase(context: Context): MotorLogDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MotorLogDatabase::class.java,
                    "motorlog_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
