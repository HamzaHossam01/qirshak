package com.qirshak.app.data.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * بيتحكم في إمتى المزامنة تشتغل:
 * - مرة واحدة أول ما التطبيق يفتح (بعد الساين إن).
 * - وبعد أي تغيير في البيانات، بس بعد ما التغييرات تهدى شوية (debounce)،
 *   عشان ما نرفعش مع كل ضغطة زرار.
 * وبيمنع إن مزامنة تبدأ وهي شغالة (mutex).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class DriveSyncRunner(
    private val manager: DriveSyncManager,
    private val scope: CoroutineScope,
    private val debounceMillis: Long = 4_000L,
) {
    private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val gate = Mutex()
    private var started = false

    /** يتنادى مرة واحدة من التطبيق. */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            changes.debounce(debounceMillis).collect {
                runQuietly()
            }
        }
    }

    /** أي تغيير مهم في البيانات بينادي هنا. */
    fun notifyLocalChange() {
        changes.tryEmit(Unit)
    }

    /** مزامنة فورية، بتُرجع النتيجة (بتستخدم عند أول فتح وعند ما المستخدم يفعّل الخيار). */
    suspend fun syncNow(): SyncOutcome = gate.withLock { manager.sync() }

    private suspend fun runQuietly() {
        gate.withLock { manager.sync() }
    }
}
