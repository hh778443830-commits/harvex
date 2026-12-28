package com.harvex.app

import android.content.Context
import androidx.room.*
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "organization")
data class Organization(
    @PrimaryKey val id: Int = 1,
    val name: String, val activity: String, val currency: String,
    val owner: String, val phone: String, val logoPath: String?,
    val taxPercent: Double, val discountPercent: Double,
)

@Entity(tableName = "accounts", indices = [Index(value = ["code"], unique = true)])
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String, val name: String, val type: AccountType,
)

@Dao
interface HarvexDao {
    @Query("SELECT * FROM organization WHERE id = 1") fun organization(): Flow<Organization?>
    @Upsert suspend fun save(org: Organization)
    @Query("SELECT * FROM accounts ORDER BY code") fun accounts(): Flow<List<Account>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun add(account: Account): Long
}

@Database(entities = [Organization::class, Account::class], version = 1, exportSchema = false)
abstract class HarvexDb : RoomDatabase() {
    abstract fun dao(): HarvexDao

    suspend fun setup(org: Organization) = withTransaction {
        dao().save(org)
        DEFAULT_ACCOUNTS.forEach { (c, n, t) -> dao().add(Account(code = c, name = n, type = t)) }
    }

    companion object {
        @Volatile private var instance: HarvexDb? = null
        fun get(c: Context): HarvexDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(c.applicationContext, HarvexDb::class.java, "harvex.db")
                .build().also { instance = it }
        }
    }
}
