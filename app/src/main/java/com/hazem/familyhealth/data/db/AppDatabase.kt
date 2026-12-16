package com.hazem.familyhealth.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hazem.familyhealth.data.directory.DirectoryContact
import com.hazem.familyhealth.data.directory.DirectoryDao
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.FamilyMemberDao
import com.hazem.familyhealth.data.family.ProfileField
import com.hazem.familyhealth.data.family.ProfileFieldDao
import com.hazem.familyhealth.data.records.Attachment
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryDao
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.data.records.RecordDao
import org.json.JSONArray
import org.json.JSONObject

@Database(
    entities = [FamilyMember::class, Category::class, CategoryField::class, MedicalRecord::class, Attachment::class, DirectoryContact::class, ProfileField::class],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun categoryDao(): CategoryDao
    abstract fun recordDao(): RecordDao
    abstract fun directoryDao(): DirectoryDao
    abstract fun profileFieldDao(): ProfileFieldDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "familyhealth.db")
                // Version 1 only ever existed on development builds (members only, no records).
                // From version 2 on, every schema change gets a real migration.
                .fallbackToDestructiveMigrationFrom(true, 1)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .build()

        /** v3: contacts added to the medical directory by hand. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `directory_contacts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`specialty` TEXT, " +
                        "`phones` TEXT NOT NULL, " +
                        "`whatsapps` TEXT NOT NULL, " +
                        "`notes` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
            }
        }

        /** v4: the user's own profile fields, and their values on each member. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `family_members` ADD COLUMN `extraValues` TEXT NOT NULL DEFAULT '{}'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profile_fields` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`key` TEXT NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL)",
                )
            }
        }
    }
}

class Converters {
    @TypeConverter
    fun fromStringList(list: List<String>): String = JSONArray(list).toString()

    @TypeConverter
    fun toStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        val array = JSONArray(json)
        return List(array.length()) { array.getString(it) }
    }

    @TypeConverter
    fun fromStringMap(map: Map<String, String>): String = JSONObject(map).toString()

    @TypeConverter
    fun toStringMap(json: String): Map<String, String> {
        if (json.isBlank()) return emptyMap()
        val obj = JSONObject(json)
        return obj.keys().asSequence().associateWith { obj.optString(it) }
    }
}
