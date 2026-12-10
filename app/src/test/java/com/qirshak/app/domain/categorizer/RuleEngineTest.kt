package com.qirshak.app.domain.categorizer

import android.app.Application
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RuleEngineTest {

    @Test
    fun `normalizeArabic strips tashkeel and unifies alif, yaa, and taa marbuta`() {
        val raw = "مَطْعَمُ أَصْحَابِ القَهْوَةِ الكُبْرَى إِبْرَاهِيم"
        val normalized = RuleEngine.normalizeArabic(raw)
        assertEquals("مطعم اصحاب القهوه الكبري ابراهيم", normalized)
    }

    @Test
    fun `matchCategory prefers longest matching pattern regardless of insertion order`() {
        val rules = listOf(
            CategoryRuleEntity(id = 1, pattern = "كافيه", categoryId = 1L),
            CategoryRuleEntity(id = 2, pattern = "كافيه المعادي", categoryId = 10L),
        )
        assertEquals(10L, RuleEngine.matchCategory("شراء من كافيه المعادي فرع ٢", rules))
        assertEquals(1L, RuleEngine.matchCategory("كافيه التحرير", rules))
        assertNull(RuleEngine.matchCategory("صيدلية النور", rules))
    }

    @Test
    fun `resolveCategory queries CategoryRuleDao snapshot with Arabic normalization`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.categoryRuleDao().insert(
                CategoryRuleEntity(pattern = "أسواق المحروسة", categoryId = 2L)
            )
            // Matches despite different Alif/Taa Marbuta forms
            val resolved = RuleEngine.resolveCategory("اسواق المحروسه فرع النيل", db.categoryRuleDao())
            assertEquals(2L, resolved)
        } finally {
            db.close()
        }
    }

    @Test
    fun `MIGRATION_2_3 creates category_rules table and migrates merchant_rules without losing data`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("migration_2_3_test.db")
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `merchant_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pattern` TEXT NOT NULL, `isRegex` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, `source` TEXT NOT NULL, `hits` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO `merchant_rules` (`pattern`, `isRegex`, `categoryId`, `source`, `hits`) VALUES ('تاجر اختبار', 0, 5, 'USER', 3)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val sdb = helper.writableDatabase
            QirshakDatabase.MIGRATION_2_3.migrate(sdb)
            sdb.query("SELECT pattern, matchType, categoryId, hitCount FROM category_rules").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("تاجر اختبار", cursor.getString(0))
                assertEquals("CONTAINS", cursor.getString(1))
                assertEquals(5L, cursor.getLong(2))
                assertEquals(3, cursor.getInt(3))
            }
        } finally {
            helper.close()
            context.deleteDatabase("migration_2_3_test.db")
        }
    }
}
