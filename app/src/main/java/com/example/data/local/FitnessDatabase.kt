package com.example.data.local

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

@Entity(tableName = "body_profile")
data class BodyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val heightCm: Float = 176f,
    val weightKg: Float = 75f,
    val muscleFactor: Float = 0.65f,
    val fatFactor: Float = 0.30f,
    val activeModeIsHome: Boolean = false,
    val activeGymId: String = "gym_commercial"
)

@Entity(tableName = "gym_profiles")
data class GymProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isHome: Boolean,
    val equipmentCsv: String
)

@Entity(tableName = "saved_plans")
data class SavedPlanEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAr: String,
    val goalId: String,
    val splitName: String,
    val durationMinutes: Int,
    val isHomeFriendly: Boolean,
    val isAiGenerated: Boolean,
    val daysJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_history")
data class WorkoutHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planTitle: String,
    val dayTitle: String,
    val completedAtMillis: Long,
    val durationSeconds: Int,
    val totalVolumeKg: Float,
    val completedSets: Int,
    val prsAchieved: Int
)

@Entity(tableName = "exercise_prs")
data class ExercisePrEntity(
    @PrimaryKey val exerciseId: String,
    val bestWeightKg: Float,
    val bestVolumeKg: Float,
    val lastVolumeKg: Float
)

@Dao
interface FitnessDao {
    @Query("SELECT * FROM body_profile WHERE id = 1")
    fun observeBodyProfile(): Flow<BodyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBodyProfile(profile: BodyProfileEntity)

    @Query("SELECT * FROM gym_profiles ORDER BY isHome DESC, name ASC")
    fun observeGymProfiles(): Flow<List<GymProfileEntity>>

    @Query("SELECT COUNT(*) FROM gym_profiles")
    suspend fun getGymCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGymProfile(profile: GymProfileEntity)

    @Query("DELETE FROM gym_profiles WHERE id = :id")
    suspend fun deleteGymProfile(id: String)

    @Query("SELECT * FROM saved_plans ORDER BY createdAt DESC")
    fun observeSavedPlans(): Flow<List<SavedPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlan(plan: SavedPlanEntity)

    @Query("DELETE FROM saved_plans WHERE id = :id")
    suspend fun deleteSavedPlan(id: String)

    @Query("SELECT * FROM workout_history ORDER BY completedAtMillis DESC LIMIT 25")
    fun observeWorkoutHistory(): Flow<List<WorkoutHistoryEntity>>

    @Insert
    suspend fun insertWorkoutHistory(record: WorkoutHistoryEntity)

    @Query("SELECT * FROM exercise_prs")
    fun observeExercisePrs(): Flow<List<ExercisePrEntity>>

    @Query("SELECT * FROM exercise_prs WHERE exerciseId = :exerciseId")
    suspend fun getExercisePr(exerciseId: String): ExercisePrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercisePr(pr: ExercisePrEntity)
}

@Database(
    entities = [
        BodyProfileEntity::class,
        GymProfileEntity::class,
        SavedPlanEntity::class,
        WorkoutHistoryEntity::class,
        ExercisePrEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao

    companion object {
        @Volatile
        private var INSTANCE: FitnessDatabase? = null

        fun getInstance(context: Context): FitnessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitnessDatabase::class.java,
                    "qawam_3d_fitness.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
