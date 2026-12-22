package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "product_templates")
data class ProductTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val priceMinor: Long,
    val categoryKey: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "receipt_history")
data class ReceiptHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val storeName: String,
    val itemsJson: String,
    val totalMinor: Long,
    val previousBalanceMinor: Long,
    val newBalanceMinor: Long,
    val cardholderName: String
)

@Dao
interface TopTapDao {
    @Query("SELECT * FROM product_templates ORDER BY updatedAtMillis DESC")
    fun observeProductTemplates(): Flow<List<ProductTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProductTemplate(entity: ProductTemplateEntity)

    @Query("DELETE FROM product_templates WHERE id = :id")
    suspend fun deleteProductTemplate(id: String)

    @Query("SELECT * FROM receipt_history ORDER BY timestampMillis DESC LIMIT 100")
    fun observeReceipts(): Flow<List<ReceiptHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(entity: ReceiptHistoryEntity): Long

    @Query("DELETE FROM receipt_history")
    suspend fun clearReceipts()
}

@Database(
    entities = [ProductTemplateEntity::class, ReceiptHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun topTapDao(): TopTapDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "toptapshop.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
