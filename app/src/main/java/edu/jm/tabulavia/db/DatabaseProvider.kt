/**
 * File: DatabaseProvider.kt
 * Description: Singleton provider for the AppDatabase instance, configured to handle 
 * flavor-specific database names and migration strategies.
 */

package edu.jm.tabulavia.db

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import edu.jm.tabulavia.BuildConfig

/**
 * Manages the singleton instance of the Room database.
 */
object DatabaseProvider {
    private val migration20To21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE evidence_scores_new (
                    evidenceId TEXT NOT NULL,
                    studentId TEXT NOT NULL,
                    score REAL,
                    PRIMARY KEY (evidenceId, studentId),
                    FOREIGN KEY (evidenceId) REFERENCES evidences (evidenceId) ON DELETE CASCADE,
                    FOREIGN KEY (studentId) REFERENCES students (studentId) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT INTO evidence_scores_new (evidenceId, studentId, score) " +
                    "SELECT evidenceId, studentId, score FROM evidence_scores"
            )
            db.execSQL("DROP TABLE evidence_scores")
            db.execSQL("ALTER TABLE evidence_scores_new RENAME TO evidence_scores")
            db.execSQL("CREATE INDEX index_evidence_scores_studentId ON evidence_scores (studentId)")
        }
    }

    @Volatile
    private var instance: AppDatabase? = null


    /**
     * Provides access to the AppDatabase instance.
     * * @param context The application context to prevent memory leaks.
     * @return The synchronized singleton instance of AppDatabase.
     */
    fun getDatabase(context: Context): AppDatabase {
        return instance ?: synchronized(this) {
            /* * Initialize the Room database using the flavor-specific name 
             * defined in the build.gradle configuration.
             */
            val builder = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                BuildConfig.DATABASE_NAME
            ).addMigrations(migration20To21)

            /*
             * Apply destructive migration only for the development environment
             * to facilitate rapid schema changes
             */
            if (BuildConfig.FLAVOR == "dev") {
                builder.fallbackToDestructiveMigration()
            }

            val newInstance = builder.build()
            instance = newInstance
            newInstance
        }
    }
}