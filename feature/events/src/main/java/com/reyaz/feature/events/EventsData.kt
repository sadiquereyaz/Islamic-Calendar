package com.reyaz.feature.events

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

/** A Gregorian date. [month] is 1 for January. */
data class EventDate(val year: Int, val month: Int, val day: Int)

/** Something the user added to a day, with an optional reminder at [hour]:[minute]. */
@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val remind: Boolean
) {
    val date: EventDate get() = EventDate(year, month, day)

    /** When it happens, in the phone's current time zone. */
    fun timeMillis(): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, hour, minute)
    }.timeInMillis
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE year = :year AND month = :month AND day = :day ORDER BY hour, minute, id")
    fun observeDay(year: Int, month: Int, day: Int): Flow<List<Event>>

    @Query("SELECT DISTINCT year, month, day FROM events")
    fun observeDates(): Flow<List<EventDateRow>>

    @Query("SELECT * FROM events WHERE remind = 1")
    suspend fun withReminders(): List<Event>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun byId(id: Long): Event?

    @Upsert
    suspend fun upsert(event: Event): Long

    @Delete
    suspend fun delete(event: Event)
}

data class EventDateRow(val year: Int, val month: Int, val day: Int)

@Database(entities = [Event::class], version = 1, exportSchema = false)
abstract class EventsDatabase : RoomDatabase() {
    abstract val eventDao: EventDao

    companion object {
        @Volatile
        private var instance: EventsDatabase? = null

        /** One database for the app and its alarm receivers. */
        fun get(context: Context): EventsDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, EventsDatabase::class.java, "events.db")
                .build()
                .also { instance = it }
        }
    }
}
