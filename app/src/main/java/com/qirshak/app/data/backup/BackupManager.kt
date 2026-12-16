package com.qirshak.app.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.time.LocalDateTime
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val backupVersion: Int = CURRENT_BACKUP_VERSION,
    val formatVersion: Int = 0,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val createdAt: Long = 0L,
    val exportedAt: Long = System.currentTimeMillis(),
    val transactionsCount: Int = 0,
    val accountsCount: Int = 0,
    val transactions: List<BackupTransactionDto> = emptyList(),
    val categories: List<BackupCategoryDto> = emptyList(),
    val accounts: List<BackupAccountDto> = emptyList(),
    val budgets: List<BackupBudgetDto> = emptyList(),
    val installments: List<BackupInstallmentDto> = emptyList(),
    val installmentPayments: List<BackupInstallmentPaymentDto> = emptyList(),
    val merchantRules: List<BackupMerchantRuleDto> = emptyList(),
    val categoryRules: List<BackupCategoryRuleDto> = emptyList(),
    val goldHoldings: List<BackupGoldHoldingDto> = emptyList(),
    val smsPatterns: List<BackupSmsPatternDto> = emptyList(),
    val savingsGoals: List<BackupSavingsGoalDto> = emptyList(),
    val preferences: Map<String, String> = emptyMap(),
) {
    companion object {
        const val CURRENT_BACKUP_VERSION = 3
        const val CURRENT_SCHEMA_VERSION = 10
    }
}

@JsonClass(generateAdapter = true)
data class BackupTransactionDto(
    val id: Long,
    val amount: Long,
    val currency: String,
    val type: String,
    val categoryId: Long,
    val merchant: String,
    val note: String,
    val timestamp: Long,
    val source: String,
    val rawText: String?,
    val smsHash: String?,
    val confidence: Float,
    val needsReview: Boolean,
    val accountId: Long,
    val receiptImagePath: String?,
)

@JsonClass(generateAdapter = true)
data class BackupCategoryDto(
    val id: Long,
    val name: String,
    val icon: String,
    val colorHex: String,
    val isDefault: Boolean,
    val parentId: Long?,
    val type: String,
)

@JsonClass(generateAdapter = true)
data class BackupAccountDto(
    val id: Long,
    val name: String,
    val last4: String?,
    val currency: String,
)

@JsonClass(generateAdapter = true)
data class BackupBudgetDto(
    val id: Long,
    val categoryId: Long?,
    val monthlyLimit: Long,
    val currency: String,
    val rolloverEnabled: Boolean,
)

@JsonClass(generateAdapter = true)
data class BackupInstallmentDto(
    val id: Long,
    val title: String,
    val totalAmount: Long,
    val monthlyAmount: Long,
    val startDate: Long,
    val dayOfMonth: Int,
    val monthsCount: Int,
    val paidCount: Int,
    val categoryId: Long,
    val remindDaysBefore: Int,
)

@JsonClass(generateAdapter = true)
data class BackupInstallmentPaymentDto(
    val id: Long,
    val installmentId: Long,
    val dueDate: Long,
    val paidDate: Long?,
    val transactionId: Long?,
)

@JsonClass(generateAdapter = true)
data class BackupMerchantRuleDto(
    val id: Long,
    val pattern: String,
    val categoryId: Long,
    val source: String,
    val hits: Int,
    val isRegex: Boolean,
)

@JsonClass(generateAdapter = true)
data class BackupCategoryRuleDto(
    val id: Long = 0L,
    val pattern: String,
    val matchType: String = "CONTAINS",
    val categoryId: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val hitCount: Int = 1,
)

@JsonClass(generateAdapter = true)
data class BackupGoldHoldingDto(
    val id: Long,
    val karat: Int,
    val grams: Double,
    val buyPricePerGram: Double,
    val buyDate: Long,
    val note: String,
)

@JsonClass(generateAdapter = true)
data class BackupSmsPatternDto(
    val id: Long,
    val senderId: String,
    val regex: String,
    val fieldsMapping: String,
    val enabled: Boolean,
)

@JsonClass(generateAdapter = true)
data class BackupSavingsGoalDto(
    val id: Long,
    val title: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long,
    val deadlineMillis: Long?,
    val createdAt: Long,
    val monthlyContributionMinor: Long = 0L,
    val isPrimary: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupSummary(
    val transactionsCount: Int,
    val accountsCount: Int = 0,
    val rulesCount: Int,
    val budgetsCount: Int,
    val installmentsCount: Int,
    val savingsGoalsCount: Int,
    val exportedAt: Long,
    val createdAt: Long = exportedAt,
    val backupVersion: Int,
    val formatVersion: Int = backupVersion,
    val schemaVersion: Int = BackupPayload.CURRENT_SCHEMA_VERSION,
)

enum class RestoreMode {
    MERGE,
    REPLACE,
}

sealed class BackupPreviewResult {
    data class Success(val summary: BackupSummary, val payload: BackupPayload) : BackupPreviewResult()
    data class Failure(val message: String) : BackupPreviewResult()
}

sealed class RestoreResult {
    data class Success(val transactionsCount: Int) : RestoreResult()
    data class Failure(val message: String) : RestoreResult()
}

class BackupManager(
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
    private val context: Context? = null,
) {
    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(BackupPayload::class.java)

    private fun locString(resId: Int, fallback: String, vararg args: Any): String {
        val ctx = context?.let { LocaleController.localizedContext(it) } ?: return fallback
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    companion object {
        private val MAGIC_QIRSHAK = "QIRSHAK_ENC\u0001".toByteArray(Charsets.US_ASCII) // 12 bytes
        private val MAGIC_DEVICE = "QIRSHAK_DK\u0001".toByteArray(Charsets.US_ASCII)  // 12 bytes
        /**
         * النسخة اللي بتروح درايف ونسخة الموبايل بتتقفل بالمفتاح ده.
         *
         * المفتاح جوه التطبيق نفسه (مش على الجهاز، ومش مع المستخدم)، عشان نفس الملف يفتح على
         * أي موبايل بعد تسجيل الدخول بحساب جوجل صاحبه. اللي يشوف الملف على درايف ما يشوفش
         * غير بايتات. الحد الصادق: اللي يفكّ الـAPK ويستخرج المفتاح يقدر يفتح الملف — دي حماية
         * من نظرة عابرة ومن حد شايف الملف، مش حماية من حد عنده النسخة ومتخصص.
         */
        private const val APP_KEY_B64 = "p/8KW7bYcdvNFZ2mJSzmA+HiFkZpI8k/BxAMuMd8PYI="
        private val MAGIC_APPKEY = "QIRSHAK_AK\u0001".toByteArray(Charsets.US_ASCII)
        const val DEVICE_KEY_ALIAS = "qirshak-backup-device-key"
        private val MAGIC_LEGACY = "MSRF".toByteArray(Charsets.US_ASCII)               // 4 bytes
        const val PBKDF2_ITERATIONS = 200_000
        const val LEGACY_PBKDF2_ITERATIONS = 65_536
        const val SALT_LENGTH = 16
        const val IV_LENGTH = 12
        const val GCM_TAG_LENGTH = 128

        /** النسخة دي متقفولة بمفتاح التطبيق؟ (اللي بترفع على درايف والنسخة المحلية) */
        fun isAppKeyProtected(bytes: ByteArray): Boolean =
            bytes.size > MAGIC_APPKEY.size &&
                bytes.copyOfRange(0, MAGIC_APPKEY.size).contentEquals(MAGIC_APPKEY)

        /** النسخة دي مقفولة بكلمة سر؟ (الملفات القديمة اللي بمفتاح الجهاز مش داخلة هنا) */
        fun isPasswordProtected(bytes: ByteArray): Boolean =
            bytes.size > MAGIC_QIRSHAK.size &&
                bytes.copyOfRange(0, MAGIC_QIRSHAK.size).contentEquals(MAGIC_QIRSHAK)

        /** Hard ceiling for a backup file or for the JSON inside it (64 MiB). */
        const val MAX_BACKUP_BYTES = 64L * 1024 * 1024
        const val AUTO_BACKUP_KEEP_COUNT = 8

        fun generateBackupFileName(now: LocalDateTime = LocalDateTime.now()): String {
            return String.format(
                Locale.US,
                "qirshak-%04d-%02d-%02d-%02d%02d.qirshak",
                now.year,
                now.monthValue,
                now.dayOfMonth,
                now.hour,
                now.minute,
            )
        }

        fun <T> selectFilesToPruneKeepLatest(
            items: List<T>,
            keepCount: Int = AUTO_BACKUP_KEEP_COUNT,
            nameOf: (T) -> String,
            timestampOf: (T) -> Long,
        ): List<T> {
            val safeKeep = keepCount.coerceAtLeast(1)
            val backupFiles = items.filter { item ->
                val name = nameOf(item).lowercase(Locale.US)
                name.endsWith(".qirshak") || name.startsWith("qirshak_auto_")
            }
            if (backupFiles.size <= safeKeep) return emptyList()
            return backupFiles
                .sortedWith(
                    compareByDescending<T> { timestampOf(it) }
                        .thenByDescending { nameOf(it) },
                )
                .drop(safeKeep)
        }
    }

    /**
     * هل الموبايل ده لسه مفيهوش بيانات؟ العرض «لقيت نسخة على درايف» بيظهر في الحالة دي بس،
     * عشان ما نعرضش على حد عنده شغل إنه يستبدله.
     */
    suspend fun localDataIsEmpty(): Boolean = runCatching {
        // الحسابات والفئات الافتراضية بتتزرع أول تشغيل، فمش دليل إن الجهاز فيه بيانات.
        // الحركات هي الدليل.
        db.transactionDao().getAllSnapshot().isEmpty()
    }.getOrDefault(false)

    /**
     * نسخة محلية على الموبايل، متقفولة بنفس مفتاح التطبيق: بياناتك في مكانين، والملف على
     * الموبايل ما يتقراش كـJSON ولا كـSQLite. آخر ٣ نسخ بس بتتحفظ.
     */
    suspend fun writeLocalCopy(): java.io.File? = runCatching {
        val dir = java.io.File(context!!.filesDir, "backups").apply { mkdirs() }
        val file = java.io.File(dir, "qirshak-local.qirshak")
        java.io.FileOutputStream(file).use { out -> exportBackup(out) }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach { it.delete() }
        file.takeIf { it.length() > 0L }
    }.getOrNull()

    suspend fun exportBackup(output: OutputStream, password: String? = null, useDeviceKey: Boolean = false) {
        if (password != null) {
            require(password.length >= 8) {
                locString(R.string.backup_err_password_len, "كلمة السر يجب ألا تقل عن ٨ خانات.")
            }
        }

        val txEntities = db.transactionDao().getAllSnapshot()
        val accEntities = db.accountDao().getAllSnapshot()
        val nowMillis = System.currentTimeMillis()
        val payload = BackupPayload(
            backupVersion = BackupPayload.CURRENT_BACKUP_VERSION,
            formatVersion = BackupPayload.CURRENT_BACKUP_VERSION,
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            createdAt = nowMillis,
            exportedAt = nowMillis,
            transactionsCount = txEntities.size,
            accountsCount = accEntities.size,
            transactions = txEntities.map {
                BackupTransactionDto(
                    it.id, it.amount, it.currency, it.type.name, it.categoryId, it.merchant,
                    it.note, it.timestamp, it.source.name, it.rawText, it.smsHash,
                    it.confidence, it.needsReview, it.accountId, it.receiptImagePath
                )
            },
            categories = db.categoryDao().getAllSnapshot().map {
                BackupCategoryDto(it.id, it.name, it.icon, it.colorHex, it.isDefault, it.parentId, it.type.name)
            },
            accounts = accEntities.map {
                BackupAccountDto(it.id, it.name, it.last4, it.currency)
            },
            budgets = db.budgetDao().getAllSnapshot().map {
                BackupBudgetDto(it.id, it.categoryId, it.monthlyLimit, it.currency, it.rolloverEnabled)
            },
            installments = db.installmentDao().getAllSnapshot().map {
                BackupInstallmentDto(
                    it.id, it.title, it.totalAmount, it.monthlyAmount, it.startDate,
                    it.dayOfMonth, it.monthsCount, it.paidCount, it.categoryId, it.remindDaysBefore
                )
            },
            installmentPayments = db.installmentDao().getAllPaymentsSnapshot().map {
                BackupInstallmentPaymentDto(it.id, it.installmentId, it.dueDate, it.paidDate, it.transactionId)
            },
            merchantRules = db.merchantRuleDao().getAllSnapshot().map {
                BackupMerchantRuleDto(it.id, it.pattern, it.categoryId, it.source.name, it.hits, it.isRegex)
            },
            categoryRules = db.categoryRuleDao().getAllSnapshot().map {
                BackupCategoryRuleDto(it.id, it.pattern, it.matchType, it.categoryId, it.createdAt, it.hitCount)
            },
            goldHoldings = db.goldDao().getHoldingsSnapshot().map {
                BackupGoldHoldingDto(it.id, it.karat, it.grams, it.buyPricePerGram, it.buyDate, it.note)
            },
            smsPatterns = db.smsPatternDao().getAllSnapshot().map {
                BackupSmsPatternDto(it.id, it.senderId, it.regex, it.fieldsMapping, it.enabled)
            },
            savingsGoals = db.savingsGoalDao().getAllSnapshot().map {
                BackupSavingsGoalDto(
                    it.id,
                    it.title,
                    it.targetAmountMinor,
                    it.savedAmountMinor,
                    it.deadlineMillis,
                    it.createdAt,
                    it.monthlyContributionMinor,
                    it.isPrimary,
                )
            },
            preferences = prefsRepo.exportToMap(),
        )

        val jsonBytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
        val zipBytes = compressToZip(jsonBytes)
        val outBytes = when {
            !password.isNullOrBlank() -> encrypt(zipBytes, password)
            useDeviceKey -> encryptWithDeviceKey(zipBytes)
            // النسخة التلقائية (درايف + نسخة الموبايل): مفتاح التطبيق، مش مفتاح الجهاز
            else -> encryptWithAppKey(zipBytes)
        }

        output.write(outBytes)
        output.flush()
    }

    fun previewBackup(input: InputStream, password: String?): BackupPreviewResult {
        val rawBytes = runCatching { readBounded(input, MAX_BACKUP_BYTES) }.getOrNull()
            ?: return BackupPreviewResult.Failure(
                locString(R.string.backup_err_read, "تعذر قراءة ملف النسخة الاحتياطية.")
            )

        if (rawBytes.isEmpty()) {
            return BackupPreviewResult.Failure(
                locString(R.string.backup_err_empty, "ملف النسخة الاحتياطية فارغ.")
            )
        }

        val zipBytes = when {
            startsWithMagic(rawBytes, MAGIC_QIRSHAK) -> {
                if (password.isNullOrBlank()) {
                    return BackupPreviewResult.Failure(
                        locString(R.string.backup_err_password_required, "هذه النسخة مشفرة بكلمة سر. أدخل كلمة السر لفتحها.")
                    )
                }
                runCatching {
                    decryptQirshak(rawBytes, password)
                }.getOrElse {
                    return BackupPreviewResult.Failure(
                        locString(R.string.backup_err_wrong_password_or_corrupt, "كلمة السر غير صحيحة أو ملف النسخة الاحتياطية تالف.")
                    )
                }
            }
            startsWithMagic(rawBytes, MAGIC_LEGACY) -> {
                if (password.isNullOrBlank()) {
                    return BackupPreviewResult.Failure(
                        locString(R.string.backup_err_password_required, "هذه النسخة مشفرة بكلمة سر. أدخل كلمة السر لفتحها.")
                    )
                }
                runCatching {
                    decryptLegacy(rawBytes, password)
                }.getOrElse {
                    return BackupPreviewResult.Failure(
                        locString(R.string.backup_err_wrong_password_or_corrupt, "كلمة السر غير صحيحة أو ملف النسخة الاحتياطية تالف.")
                    )
                }
            }
            startsWithMagic(rawBytes, MAGIC_APPKEY) -> {
                runCatching { decryptWithAppKey(rawBytes) }.getOrElse {
                    return BackupPreviewResult.Failure(
                        locString(
                            R.string.backup_err_incompatible,
                            "تعذر قراءة النسخة. جرّب نسخة تانية.",
                        )
                    )
                }
            }
            startsWithMagic(rawBytes, MAGIC_DEVICE) -> {
                runCatching { decryptWithDeviceKey(rawBytes) }.getOrElse {
                    return BackupPreviewResult.Failure(
                        locString(
                            R.string.backup_err_device_key,
                            "النسخة دي متشفّرة بمفتاح الجهاز اللي اتعملت عليه. مش بتتفتح على جهاز تاني — لو محتاج نسخة تتنقل، اعمل نسخة بكلمة سر.",
                        )
                    )
                }
            }
            isZipBytes(rawBytes) -> rawBytes
            else -> return BackupPreviewResult.Failure(
                locString(R.string.backup_err_not_qirshak, "الملف ليس نسخة احتياطية صالحة لقرشك (.qirshak).")
            )
        }

        val jsonString = extractBackupJson(zipBytes)
            ?: return BackupPreviewResult.Failure(
                locString(R.string.backup_err_no_valid_data, "ملف النسخة الاحتياطية لا يحتوي على بيانات صالحة.")
            )

        val payload = runCatching { adapter.fromJson(jsonString) }.getOrNull()
            ?: return BackupPreviewResult.Failure(
                locString(R.string.backup_err_incompatible, "تعذر قراءة بيانات النسخة الاحتياطية (تنسيق غير متوافق).")
            )

        if (payload.backupVersion > BackupPayload.CURRENT_BACKUP_VERSION || payload.backupVersion < 1) {
            return BackupPreviewResult.Failure(
                locString(
                    R.string.backup_err_version_unsupported,
                    "إصدار النسخة الاحتياطية (${payload.backupVersion}) غير مدعوم في هذا الإصدار من التطبيق.",
                    payload.backupVersion,
                )
            )
        }

        val createdAtMillis = if (payload.createdAt > 0L) payload.createdAt else payload.exportedAt
        val summary = BackupSummary(
            transactionsCount = payload.transactions.size,
            accountsCount = payload.accounts.size,
            rulesCount = payload.categoryRules.size + payload.merchantRules.size,
            budgetsCount = payload.budgets.size,
            installmentsCount = payload.installments.size,
            savingsGoalsCount = payload.savingsGoals.size,
            exportedAt = payload.exportedAt,
            createdAt = createdAtMillis,
            backupVersion = payload.backupVersion,
            formatVersion = payload.formatVersion.takeIf { it > 0 } ?: payload.backupVersion,
            schemaVersion = payload.schemaVersion.takeIf { it > 0 } ?: BackupPayload.CURRENT_SCHEMA_VERSION,
        )

        return BackupPreviewResult.Success(summary, payload)
    }

    suspend fun restorePayload(payload: BackupPayload, mode: RestoreMode = RestoreMode.MERGE): RestoreResult {
        return runCatching {
            db.withTransaction {
                if (mode == RestoreMode.REPLACE) {
                    performReplaceRestore(payload)
                } else {
                    performMergeRestore(payload)
                }
            }
            prefsRepo.importFromMap(payload.preferences)
            RestoreResult.Success(payload.transactions.size)
        }.getOrElse { error ->
            val fallbackUnknown = locString(R.string.unknown, "فشل غير معروف")
            val msg = locString(
                R.string.backup_err_restore_failed,
                "حدث خطأ أثناء الاستعادة: ${error.localizedMessage ?: fallbackUnknown}",
                error.localizedMessage ?: fallbackUnknown,
            )
            RestoreResult.Failure(msg)
        }
    }

    suspend fun restoreBackup(input: InputStream, password: String?, mode: RestoreMode = RestoreMode.MERGE): RestoreResult {
        return when (val preview = previewBackup(input, password)) {
            is BackupPreviewResult.Success -> restorePayload(preview.payload, mode)
            is BackupPreviewResult.Failure -> RestoreResult.Failure(preview.message)
        }
    }

    private suspend fun performReplaceRestore(payload: BackupPayload) {
        db.transactionDao().deleteAll()
        db.budgetDao().deleteAll()
        db.installmentDao().deleteAllPayments()
        db.installmentDao().deleteAllInstallments()
        db.categoryRuleDao().deleteAll()
        db.merchantRuleDao().deleteAll()
        db.goldDao().deleteAllHoldings()
        db.savingsGoalDao().deleteAll()
        db.accountDao().deleteAll()
        db.categoryDao().deleteAll()

        db.categoryDao().insertAll(
            payload.categories.map {
                CategoryEntity(
                    id = it.id,
                    name = it.name,
                    icon = it.icon,
                    colorHex = it.colorHex,
                    isDefault = it.isDefault,
                    parentId = it.parentId,
                    type = runCatching { TransactionType.valueOf(it.type) }.getOrDefault(TransactionType.EXPENSE),
                )
            }
        )
        db.accountDao().insertAll(
            payload.accounts.map { AccountEntity(it.id, it.name, it.last4, it.currency) }
        )
        db.transactionDao().insertAll(
            payload.transactions.map {
                TransactionEntity(
                    id = it.id,
                    amount = it.amount,
                    currency = it.currency,
                    type = runCatching { TransactionType.valueOf(it.type) }.getOrDefault(TransactionType.EXPENSE),
                    categoryId = it.categoryId,
                    merchant = it.merchant,
                    note = it.note,
                    timestamp = it.timestamp,
                    source = runCatching { TransactionSource.valueOf(it.source) }.getOrDefault(TransactionSource.MANUAL),
                    rawText = it.rawText,
                    smsHash = it.smsHash,
                    confidence = it.confidence,
                    needsReview = it.needsReview,
                    accountId = it.accountId,
                    receiptImagePath = it.receiptImagePath,
                )
            }
        )
        payload.budgets.forEach {
            db.budgetDao().insert(BudgetEntity(it.id, it.categoryId, it.monthlyLimit, it.currency, it.rolloverEnabled))
        }
        payload.installments.forEach {
            db.installmentDao().insertInstallment(
                InstallmentEntity(
                    it.id, it.title, it.totalAmount, it.monthlyAmount, it.startDate,
                    it.dayOfMonth, it.monthsCount, it.paidCount, it.categoryId, it.remindDaysBefore
                )
            )
        }
        db.installmentDao().insertPayments(
            payload.installmentPayments.map {
                InstallmentPaymentEntity(it.id, it.installmentId, it.dueDate, it.paidDate, it.transactionId)
            }
        )
        payload.categoryRules.forEach {
            db.categoryRuleDao().insert(
                CategoryRuleEntity(
                    id = it.id,
                    pattern = it.pattern,
                    matchType = it.matchType,
                    categoryId = it.categoryId,
                    createdAt = it.createdAt,
                    hitCount = it.hitCount,
                )
            )
        }
        payload.merchantRules.forEach {
            db.merchantRuleDao().insert(
                MerchantRuleEntity(
                    id = it.id,
                    pattern = it.pattern,
                    categoryId = it.categoryId,
                    source = runCatching { RuleSource.valueOf(it.source) }.getOrDefault(RuleSource.USER),
                    hits = it.hits,
                    isRegex = it.isRegex,
                )
            )
        }
        payload.goldHoldings.forEach {
            db.goldDao().insertHolding(
                GoldHoldingEntity(it.id, it.karat, it.grams, it.buyPricePerGram, it.buyDate, it.note)
            )
        }
        db.smsPatternDao().insertAll(
            payload.smsPatterns.map {
                SmsPatternEntity(it.id, it.senderId, it.regex, it.fieldsMapping, it.enabled)
            }
        )
        payload.savingsGoals.forEach {
            db.savingsGoalDao().insert(
                SavingsGoalEntity(
                    id = it.id,
                    title = it.title,
                    targetAmountMinor = it.targetAmountMinor,
                    savedAmountMinor = it.savedAmountMinor,
                    deadlineMillis = it.deadlineMillis,
                    createdAt = it.createdAt,
                    monthlyContributionMinor = it.monthlyContributionMinor,
                    isPrimary = it.isPrimary,
                )
            )
        }
    }

    private suspend fun performMergeRestore(payload: BackupPayload) {
        val existingCategories = db.categoryDao().getAllSnapshot()
        val catMap = mutableMapOf<Long, Long>()
        for (c in payload.categories) {
            val matched = existingCategories.firstOrNull {
                it.name.trim().equals(c.name.trim(), ignoreCase = true) &&
                    it.type.name == c.type
            }
            if (matched != null) {
                catMap[c.id] = matched.id
            } else {
                val newId = db.categoryDao().insert(
                    CategoryEntity(
                        name = c.name,
                        icon = c.icon,
                        colorHex = c.colorHex,
                        isDefault = c.isDefault,
                        parentId = c.parentId,
                        type = runCatching { TransactionType.valueOf(c.type) }.getOrDefault(TransactionType.EXPENSE),
                    )
                )
                catMap[c.id] = newId
            }
        }

        val existingAccounts = db.accountDao().getAllSnapshot()
        val accMap = mutableMapOf<Long, Long>()
        for (a in payload.accounts) {
            val matched = existingAccounts.firstOrNull {
                it.name.trim().equals(a.name.trim(), ignoreCase = true)
            }
            if (matched != null) {
                accMap[a.id] = matched.id
            } else {
                val newId = db.accountDao().insert(
                    AccountEntity(name = a.name, last4 = a.last4, currency = a.currency)
                )
                accMap[a.id] = newId
            }
        }

        val existingTxs = db.transactionDao().getAllSnapshot()
        val existingKeys = existingTxs.map { "${it.timestamp}_${it.amount}_${it.merchant.trim().lowercase()}" }.toMutableSet()
        val existingHashes = existingTxs.mapNotNull { it.smsHash }.toMutableSet()

        val nonDuplicateTxs = mutableListOf<TransactionEntity>()
        for (tx in payload.transactions) {
            val key = "${tx.timestamp}_${tx.amount}_${tx.merchant.trim().lowercase()}"
            if (key in existingKeys) continue
            if (tx.smsHash != null && tx.smsHash in existingHashes) continue

            existingKeys.add(key)
            tx.smsHash?.let { existingHashes.add(it) }

            val mappedCatId = catMap[tx.categoryId] ?: tx.categoryId
            val mappedAccId = accMap[tx.accountId] ?: tx.accountId
            nonDuplicateTxs.add(
                TransactionEntity(
                    id = 0L,
                    amount = tx.amount,
                    currency = tx.currency,
                    type = runCatching { TransactionType.valueOf(tx.type) }.getOrDefault(TransactionType.EXPENSE),
                    categoryId = mappedCatId,
                    merchant = tx.merchant,
                    note = tx.note,
                    timestamp = tx.timestamp,
                    source = runCatching { TransactionSource.valueOf(tx.source) }.getOrDefault(TransactionSource.MANUAL),
                    rawText = tx.rawText,
                    smsHash = tx.smsHash,
                    confidence = tx.confidence,
                    needsReview = tx.needsReview,
                    accountId = mappedAccId,
                    receiptImagePath = tx.receiptImagePath,
                )
            )
        }
        if (nonDuplicateTxs.isNotEmpty()) {
            db.transactionDao().insertAll(nonDuplicateTxs)
        }

        val existingCategoryRules = db.categoryRuleDao().getAllSnapshot().map { it.pattern.trim().lowercase() }.toSet()
        for (rule in payload.categoryRules) {
            if (rule.pattern.trim().lowercase() !in existingCategoryRules) {
                val mappedCat = catMap[rule.categoryId] ?: rule.categoryId
                db.categoryRuleDao().insert(
                    CategoryRuleEntity(
                        pattern = rule.pattern,
                        matchType = rule.matchType,
                        categoryId = mappedCat,
                        createdAt = rule.createdAt,
                        hitCount = rule.hitCount,
                    )
                )
            }
        }

        val existingMerchantRules = db.merchantRuleDao().getAllSnapshot().map { it.pattern.trim().lowercase() }.toSet()
        for (rule in payload.merchantRules) {
            if (rule.pattern.trim().lowercase() !in existingMerchantRules) {
                val mappedCat = catMap[rule.categoryId] ?: rule.categoryId
                db.merchantRuleDao().insert(
                    MerchantRuleEntity(
                        pattern = rule.pattern,
                        categoryId = mappedCat,
                        source = runCatching { RuleSource.valueOf(rule.source) }.getOrDefault(RuleSource.USER),
                        hits = rule.hits,
                        isRegex = rule.isRegex,
                    )
                )
            }
        }

        val existingBudgets = db.budgetDao().getAllSnapshot().mapNotNull { it.categoryId }.toSet()
        for (b in payload.budgets) {
            val mappedCat = b.categoryId?.let { catMap[it] ?: it }
            if (mappedCat == null || mappedCat !in existingBudgets) {
                db.budgetDao().insert(
                    BudgetEntity(
                        id = 0L,
                        categoryId = mappedCat,
                        monthlyLimit = b.monthlyLimit,
                        currency = b.currency,
                        rolloverEnabled = b.rolloverEnabled,
                    )
                )
            }
        }

        val existingInstallments = db.installmentDao().getAllSnapshot().map { "${it.title.trim()}_${it.totalAmount}" }.toSet()
        for (inst in payload.installments) {
            val key = "${inst.title.trim()}_${inst.totalAmount}"
            if (key !in existingInstallments) {
                val mappedCat = catMap[inst.categoryId] ?: inst.categoryId
                db.installmentDao().insertInstallment(
                    InstallmentEntity(
                        id = 0L,
                        title = inst.title,
                        totalAmount = inst.totalAmount,
                        monthlyAmount = inst.monthlyAmount,
                        startDate = inst.startDate,
                        dayOfMonth = inst.dayOfMonth,
                        monthsCount = inst.monthsCount,
                        paidCount = inst.paidCount,
                        categoryId = mappedCat,
                        remindDaysBefore = inst.remindDaysBefore,
                    )
                )
            }
        }

        val existingGoals = db.savingsGoalDao().getAllSnapshot().map { it.title.trim().lowercase() }.toSet()
        for (goal in payload.savingsGoals) {
            if (goal.title.trim().lowercase() !in existingGoals) {
                db.savingsGoalDao().insert(
                    SavingsGoalEntity(
                        id = 0L,
                        title = goal.title,
                        targetAmountMinor = goal.targetAmountMinor,
                        savedAmountMinor = goal.savedAmountMinor,
                        deadlineMillis = goal.deadlineMillis,
                        createdAt = goal.createdAt,
                        monthlyContributionMinor = goal.monthlyContributionMinor,
                        isPrimary = goal.isPrimary,
                    )
                )
            }
        }

        val existingHoldings = db.goldDao().getHoldingsSnapshot().map { "${it.buyDate}_${it.grams}_${it.karat}" }.toSet()
        for (h in payload.goldHoldings) {
            val key = "${h.buyDate}_${h.grams}_${h.karat}"
            if (key !in existingHoldings) {
                db.goldDao().insertHolding(
                    GoldHoldingEntity(
                        id = 0L,
                        karat = h.karat,
                        grams = h.grams,
                        buyPricePerGram = h.buyPricePerGram,
                        buyDate = h.buyDate,
                        note = h.note,
                    )
                )
            }
        }
    }

    private fun compressToZip(jsonBytes: ByteArray): ByteArray =
        ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("qirshak_backup.json"))
                zos.write(jsonBytes)
                zos.closeEntry()
            }
            baos.toByteArray()
        }

    private fun extractBackupJson(zipBytes: ByteArray): String? {
        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "qirshak_backup.json" ||
                    entry.name == "masrofi_backup.json" ||
                    entry.name == "backup.json" ||
                    entry.name.endsWith(".json")
                ) {
                    // A crafted archive must not be able to exhaust memory: the entry is read
                    // with a hard ceiling instead of readText().
                    val jsonBytes = readBounded(zis, MAX_BACKUP_BYTES) ?: return null
                    return String(jsonBytes, Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        return null
    }

    /** Reads at most [limit] bytes; returns null when the input is larger than that. */
    private fun readBounded(input: InputStream, limit: Long): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun startsWithMagic(bytes: ByteArray, magic: ByteArray): Boolean {
        if (bytes.size < magic.size) return false
        for (i in magic.indices) {
            if (bytes[i] != magic[i]) return false
        }
        return true
    }

    private fun isZipBytes(bytes: ByteArray): Boolean =
        bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()

    /**
     * The automatic backups never carry a password, so they are encrypted with a key that lives
     * in the Android Keystore: the file is useless if it leaks, and the app opens it silently.
     * The flip side is that such a file only opens on this device; the password export is the
     * portable one.
     */
    /**
     * نفس المفتاح على كل الأجهزة: بيتحسب من ثابت جوه التطبيق، وفيه IV جديد لكل ملف.
     * الشكل: MAGIC + IV(12) + AES-GCM.
     */
    private fun encryptWithAppKey(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, appKey())
        val body = cipher.doFinal(plain)
        val iv = cipher.iv
        val out = ByteArray(MAGIC_APPKEY.size + iv.size + body.size)
        System.arraycopy(MAGIC_APPKEY, 0, out, 0, MAGIC_APPKEY.size)
        System.arraycopy(iv, 0, out, MAGIC_APPKEY.size, iv.size)
        System.arraycopy(body, 0, out, MAGIC_APPKEY.size + iv.size, body.size)
        return out
    }

    private fun decryptWithAppKey(payload: ByteArray): ByteArray {
        val start = MAGIC_APPKEY.size
        val iv = payload.copyOfRange(start, start + IV_LENGTH)
        val body = payload.copyOfRange(start + IV_LENGTH, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, appKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(body)
    }

    private fun appKey(): SecretKeySpec {
        val raw = android.util.Base64.decode(APP_KEY_B64, android.util.Base64.NO_WRAP)
        return SecretKeySpec(raw, "AES")
    }

    private fun encryptWithDeviceKey(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deviceBackupKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain)
        return ByteArrayOutputStream().use { out ->
            out.write(MAGIC_DEVICE)
            out.write(iv.size)
            out.write(iv)
            out.write(cipherText)
            out.toByteArray()
        }
    }

    private fun decryptWithDeviceKey(payload: ByteArray): ByteArray {
        val offset = MAGIC_DEVICE.size
        val ivLength = payload[offset].toInt()
        require(ivLength in 12..16 && payload.size > offset + 1 + ivLength)
        val iv = payload.copyOfRange(offset + 1, offset + 1 + ivLength)
        val cipherText = payload.copyOfRange(offset + 1 + ivLength, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deviceBackupKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(cipherText)
    }

    private fun deviceBackupKey(): javax.crypto.SecretKey {
        val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(DEVICE_KEY_ALIAS, null) as? java.security.KeyStore.SecretKeyEntry)
            ?.let { return it.secretKey }
        val generator = javax.crypto.KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                DEVICE_KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: ByteArray, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH).also { random.nextBytes(it) }
        val key = deriveKey(password, salt, PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val encrypted = cipher.doFinal(plain)

        return ByteArrayOutputStream().apply {
            write(MAGIC_QIRSHAK)
            write(salt)
            write(iv)
            write(encrypted)
        }.toByteArray()
    }

    private fun decryptQirshak(payload: ByteArray, password: String): ByteArray {
        val magicLen = MAGIC_QIRSHAK.size
        val saltStart = magicLen
        val saltEnd = saltStart + SALT_LENGTH
        val ivStart = saltEnd
        val ivEnd = ivStart + IV_LENGTH
        val cipherStart = ivEnd

        val salt = payload.copyOfRange(saltStart, saltEnd)
        val iv = payload.copyOfRange(ivStart, ivEnd)
        val ciphertext = payload.copyOfRange(cipherStart, payload.size)

        val key = deriveKey(password, salt, PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun decryptLegacy(payload: ByteArray, password: String): ByteArray {
        val salt = payload.copyOfRange(4, 20)
        val iv = payload.copyOfRange(20, 32)
        val ciphertext = payload.copyOfRange(32, payload.size)

        val key = deriveKey(password, salt, LEGACY_PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }
}
