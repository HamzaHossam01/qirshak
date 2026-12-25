package com.qirshak.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * «تراجع» بعد حذف حركة: الحركة بترجع بنفس رقمها وكل بياناتها، مش حركة جديدة برقم جديد،
 * عشان مكانها في القايمة والملخصات يفضل زي ما هو.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class UndoDeleteTest {

    private val context: Application
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `a deleted transaction comes back with the same id and the same fields`() = runBlocking {
        val db = QirshakDatabase.create(context)
        try {
            QirshakDatabase.seedDefaults(db)
            val dao = db.transactionDao()
            val id = dao.insert(
                TransactionEntity(
                    amount = 12_550L,
                    categoryId = 1L,
                    merchant = "CARREFOUR",
                    note = "اختبار التراجع",
                    timestamp = 1_765_000_000_000L,
                ),
            )
            val saved = dao.getById(id)
            assertNotNull("الحركة اتسجلت", saved)

            dao.delete(saved!!)
            assertNull("اتمسحت فعلًا", dao.getById(id))

            // ده بالظبط اللي زرار «تراجع» بيعمله.
            dao.insert(saved)

            val back = dao.getById(id)
            assertNotNull("رجعت", back)
            assertEquals("نفس الرقم", id, back!!.id)
            assertEquals("نفس المبلغ", 12_550L, back.amount)
            assertEquals("نفس المتجر", "CARREFOUR", back.merchant)
            assertEquals("نفس الملاحظة", "اختبار التراجع", back.note)
            assertEquals("نفس الوقت", 1_765_000_000_000L, back.timestamp)
        } finally {
            db.close()
        }
    }
}
