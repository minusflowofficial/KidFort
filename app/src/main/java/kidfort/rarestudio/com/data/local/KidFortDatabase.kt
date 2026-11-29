package kidfort.rarestudio.com.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChildDao {
    @Query("SELECT * FROM children")
    fun observeChildren(): Flow<List<ChildProfile>>

    @Query("SELECT * FROM children WHERE id = :id")
    suspend fun getChild(id: String): ChildProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(child: ChildProfile)

    @Update
    suspend fun update(child: ChildProfile)
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM daily_usage WHERE childId = :childId AND date = :date")
    suspend fun usageForDay(childId: String, date: String): List<DailyUsage>

    @Query("SELECT * FROM daily_usage WHERE childId = :childId ORDER BY date DESC LIMIT 100")
    suspend fun recentUsage(childId: String): List<DailyUsage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<DailyUsage>)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerts ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAlerts(): Flow<List<AlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: AlertEntity)

    @Query("UPDATE alerts SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)
}

@Dao
interface ZoneDao {
    @Query("SELECT * FROM safe_zones WHERE childId = :childId")
    fun observeZones(childId: String): Flow<List<SafeZone>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(zone: SafeZone)

    @Query("DELETE FROM safe_zones WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules WHERE childId = :childId")
    fun observeRules(childId: String): Flow<List<AppRule>>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName")
    suspend fun getRule(packageName: String): AppRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AppRule)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)
}

@Dao
interface PairingDao {
    @Query("SELECT * FROM pairing_codes WHERE code = :code")
    suspend fun getCode(code: String): PairingCode?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(code: PairingCode)

    @Update
    suspend fun update(code: PairingCode)
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM location_history WHERE childId = :childId ORDER BY timestampMillis ASC")
    suspend fun historyForChild(childId: String): List<LocationPoint>

    @Query("SELECT * FROM location_history WHERE childId = :childId AND date = :date ORDER BY timestampMillis ASC")
    suspend fun historyForDay(childId: String, date: String): List<LocationPoint>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(point: LocationPoint)
}

@Dao
interface InstallRequestDao {
    @Query("SELECT * FROM install_requests WHERE childId = :childId ORDER BY timestampMillis DESC")
    fun observeRequests(childId: String): Flow<List<InstallRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: InstallRequest)

    @Query("UPDATE install_requests SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE synced = 0 ORDER BY createdMillis ASC")
    suspend fun pending(): List<SyncQueueItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyncQueueItem)

    @Query("UPDATE sync_queue SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}

@Database(
    entities = [ChildProfile::class, DailyUsage::class, AlertEntity::class, SafeZone::class, AppRule::class, PairingCode::class, LocationPoint::class, InstallRequest::class, SyncQueueItem::class],
    version = 2,
    exportSchema = false
)
abstract class KidFortDatabase : RoomDatabase() {
    abstract fun childDao(): ChildDao
    abstract fun usageDao(): UsageDao
    abstract fun alertDao(): AlertDao
    abstract fun zoneDao(): ZoneDao
    abstract fun appRuleDao(): AppRuleDao
    abstract fun pairingDao(): PairingDao
    abstract fun locationDao(): LocationDao
    abstract fun installRequestDao(): InstallRequestDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile private var instance: KidFortDatabase? = null
        fun get(context: Context): KidFortDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KidFortDatabase::class.java, "kidfort.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
