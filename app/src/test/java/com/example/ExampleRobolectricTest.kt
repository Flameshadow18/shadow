package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BibleReadingDao
import com.example.data.local.BibleReadingSeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase
  private lateinit var dao: BibleReadingDao

  @Before
  fun createDb() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.bibleReadingDao()
  }

  @After
  fun closeDb() {
    db.close()
  }

  @Test
  fun testAppNameString() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Culte et Étude", appName)
  }

  @Test
  fun testRoomDatabaseSeedAndToggleCompleted() = runBlocking {
    // 1. Base vide au début
    assertEquals(0, dao.getReadingCount())

    // 2. Insertion des 364 lectures bibliques de la brochure
    dao.insertAll(BibleReadingSeedData.initialReadings)
    assertEquals(364, dao.getReadingCount())

    // 3. Vérification de la première lecture (Genèse 1-3)
    val readings = dao.getAllReadings().first()
    assertEquals(364, readings.size)
    val first = readings[0]
    assertEquals(1, first.id)
    assertEquals("Genèse", first.book)
    assertEquals("1-3", first.chapters)
    assertFalse(first.isCompleted)

    // 4. Marquer la lecture comme complétée dans Room
    val now = System.currentTimeMillis()
    dao.setCompleted(first.id, true, now)

    // 5. Vérifier la mise à jour réactive
    val updatedFirst = dao.getReadingById(first.id).first()
    assertTrue(updatedFirst?.isCompleted == true)
    assertEquals(now, updatedFirst?.completedAt)

    val completedCount = dao.getCompletedCount().first()
    assertEquals(1, completedCount)

    // 6. Décocher la lecture
    dao.setCompleted(first.id, false, null)
    val resetFirst = dao.getReadingById(first.id).first()
    assertFalse(resetFirst?.isCompleted == true)
    assertEquals(0, dao.getCompletedCount().first())
  }

  @Test
  fun testBibleReminderManagerSchedulingAndCancel() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val reminderManager = com.example.reminder.BibleReminderManager(context)

    // Par défaut : non activé
    assertFalse(reminderManager.isReminderEnabled())

    // Activer à 08h30
    reminderManager.scheduleDailyReminder(8, 30)
    assertTrue(reminderManager.isReminderEnabled())
    assertEquals(8, reminderManager.getReminderHour())
    assertEquals(30, reminderManager.getReminderMinute())

    // Désactiver le rappel
    reminderManager.cancelDailyReminder()
    assertFalse(reminderManager.isReminderEnabled())
  }
}
