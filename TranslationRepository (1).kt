package com.pyqbymanvi.app.data.repo

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.pyqbymanvi.app.data.local.AppDatabase
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.local.TranslationCacheEntity
import com.pyqbymanvi.app.data.util.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedQuestionText(
    val questionTextEn: String,
    val optAEn: String,
    val optBEn: String,
    val optCEn: String,
    val optDEn: String,
    val explanationEn: String,
    val isAutoTranslated: Boolean,
    val isLoading: Boolean = false,
    val offlineUnavailable: Boolean = false
)

/**
 * Provides fast Hindi -> English translation using CSV English columns first,
 * falling back to batched online cloud translation cached permanently by source-text hash.
 */
class TranslationRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val cacheDao = db.translationCacheDao()
    private val memoryCache = ConcurrentHashMap<String, String>()

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Checks whether a question already has English in CSV or local cache without making a network call.
     */
    suspend fun getCachedEnglish(question: QuestionEntity): ResolvedQuestionText? = withContext(Dispatchers.IO) {
        val hasCsvEn = question.questionEn.isNotBlank() &&
            question.optionAEn.isNotBlank() &&
            question.optionBEn.isNotBlank() &&
            question.optionCEn.isNotBlank() &&
            question.optionDEn.isNotBlank()

        if (hasCsvEn) {
            return@withContext ResolvedQuestionText(
                questionTextEn = question.questionEn,
                optAEn = question.optionAEn,
                optBEn = question.optionBEn,
                optCEn = question.optionCEn,
                optDEn = question.optionDEn,
                explanationEn = "",
                isAutoTranslated = false
            )
        }

        val keys = listOf(
            HashUtils.translationKey(question.question),
            HashUtils.translationKey(question.optionA),
            HashUtils.translationKey(question.optionB),
            HashUtils.translationKey(question.optionC),
            HashUtils.translationKey(question.optionD)
        )

        val missingFromMem = keys.filter { !memoryCache.containsKey(it) }.distinct()
        if (missingFromMem.isNotEmpty()) {
            cacheDao.getByHashesChunk(missingFromMem).forEach {
                memoryCache[it.sourceHash] = it.translatedText
            }
        }

        val qEn = question.questionEn.ifBlank { memoryCache[keys[0]].orEmpty() }
        val aEn = question.optionAEn.ifBlank { memoryCache[keys[1]].orEmpty() }
        val bEn = question.optionBEn.ifBlank { memoryCache[keys[2]].orEmpty() }
        val cEn = question.optionCEn.ifBlank { memoryCache[keys[3]].orEmpty() }
        val dEn = question.optionDEn.ifBlank { memoryCache[keys[4]].orEmpty() }

        if (qEn.isNotBlank() && aEn.isNotBlank() && bEn.isNotBlank() && cEn.isNotBlank() && dEn.isNotBlank()) {
            val expEn = if (question.explanation.isNotBlank()) {
                val eKey = HashUtils.translationKey(question.explanation)
                memoryCache[eKey] ?: cacheDao.get(eKey)?.translatedText?.also {
                    memoryCache[eKey] = it
                }.orEmpty()
            } else ""
            ResolvedQuestionText(
                questionTextEn = qEn,
                optAEn = aEn,
                optBEn = bEn,
                optCEn = cEn,
                optDEn = dEn,
                explanationEn = expEn,
                isAutoTranslated = true
            )
        } else {
            null
        }
    }

    /**
     * Translates a single question (and its options + optional explanation) in a batched call,
     * with retries and local SQLite caching.
     */
    suspend fun ensureTranslated(
        question: QuestionEntity,
        includeExplanation: Boolean = false
    ): ResolvedQuestionText = withContext(Dispatchers.IO) {
        getCachedEnglish(question)?.let { cached ->
            if (!includeExplanation || question.explanation.isBlank() || cached.explanationEn.isNotBlank()) {
                return@withContext cached
            }
        }

        if (!isOnline()) {
            return@withContext ResolvedQuestionText(
                questionTextEn = question.questionEn,
                optAEn = question.optionAEn,
                optBEn = question.optionBEn,
                optCEn = question.optionCEn,
                optDEn = question.optionDEn,
                explanationEn = "",
                isAutoTranslated = false,
                offlineUnavailable = true
            )
        }

        val itemsToTranslate = LinkedHashMap<String, String>() // hash -> sourceText
        fun queue(text: String) {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return
            val key = HashUtils.translationKey(trimmed)
            if (!memoryCache.containsKey(key)) {
                itemsToTranslate[key] = trimmed
            }
        }

        if (question.questionEn.isBlank()) queue(question.question)
        if (question.optionAEn.isBlank()) queue(question.optionA)
        if (question.optionBEn.isBlank()) queue(question.optionB)
        if (question.optionCEn.isBlank()) queue(question.optionC)
        if (question.optionDEn.isBlank()) queue(question.optionD)
        if (includeExplanation && question.explanation.isNotBlank()) queue(question.explanation)

        if (itemsToTranslate.isNotEmpty()) {
            // Hydrate from DB first
            val dbHits = cacheDao.getByHashesChunk(itemsToTranslate.keys.toList())
            for (hit in dbHits) {
                memoryCache[hit.sourceHash] = hit.translatedText
                itemsToTranslate.remove(hit.sourceHash)
            }
        }

        if (itemsToTranslate.isNotEmpty()) {
            val translated = translateBatchWithRetry(itemsToTranslate.values.toList())
            val keys = itemsToTranslate.keys.toList()
            val toPersist = ArrayList<TranslationCacheEntity>()
            val now = System.currentTimeMillis()
            for (i in keys.indices) {
                val res = translated.getOrNull(i)?.trim().orEmpty()
                if (res.isNotEmpty()) {
                    memoryCache[keys[i]] = res
                    toPersist.add(TranslationCacheEntity(keys[i], res, now))
                }
            }
            if (toPersist.isNotEmpty()) {
                cacheDao.upsertAll(toPersist)
            }
        }

        fun resolve(enCol: String, hiCol: String): String {
            if (enCol.isNotBlank()) return enCol
            val key = HashUtils.translationKey(hiCol)
            return memoryCache[key].orEmpty()
        }

        val qEn = resolve(question.questionEn, question.question)
        val aEn = resolve(question.optionAEn, question.optionA)
        val bEn = resolve(question.optionBEn, question.optionB)
        val cEn = resolve(question.optionCEn, question.optionC)
        val dEn = resolve(question.optionDEn, question.optionD)
        val expEn = if (question.explanation.isNotBlank()) {
            memoryCache[HashUtils.translationKey(question.explanation)].orEmpty()
        } else ""

        val complete = qEn.isNotBlank() && aEn.isNotBlank() && bEn.isNotBlank() && cEn.isNotBlank() && dEn.isNotBlank()
        ResolvedQuestionText(
            questionTextEn = qEn,
            optAEn = aEn,
            optBEn = bEn,
            optCEn = cEn,
            optDEn = dEn,
            explanationEn = expEn,
            isAutoTranslated = question.questionEn.isBlank() && complete,
            offlineUnavailable = !complete
        )
    }

    /**
     * Translates a list of Hindi strings using a delimiter in one request,
     * falling back to individual calls if the delimiter splits unexpectedly.
     */
    private suspend fun translateBatchWithRetry(texts: List<String>): List<String> {
        if (texts.isEmpty()) return emptyList()
        if (texts.size == 1) return listOf(translateSingleWithRetry(texts[0]))

        val separator = "\n[[[PYQM_SEP]]]\n"
        val combined = texts.joinToString(separator)
        if (combined.length <= 3500) {
            val result = translateSingleWithRetry(combined)
            if (result.isNotBlank()) {
                val parts = result.split(Regex("\\s*\\[\\[\\[\\s*PYQM_SEP\\s*\\]\\]\\]\\s*"))
                if (parts.size == texts.size && parts.all { it.isNotBlank() }) {
                    return parts.map { it.trim() }
                }
            }
        }

        // Safe individual fallback
        return texts.map { translateSingleWithRetry(it) }
    }

    private suspend fun translateSingleWithRetry(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        // Skip already-English ASCII text
        val hasDevanagari = trimmed.any { it in '\u0900'..'\u097F' }
        if (!hasDevanagari) return trimmed

        var attempt = 0
        var backoffMs = 450L
        while (attempt < 3) {
            attempt++
            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val endpoint =
                    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=hi&tl=en&dt=t&q=$encoded"
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "Mozilla/5.0")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.code == 429 || response.code >= 500) {
                        if (attempt < 3) {
                            delay(backoffMs)
                            backoffMs *= 2
                            return@use
                        }
                        return ""
                    }
                    if (!response.isSuccessful) return ""
                    val body = response.body?.string().orEmpty()
                    val parsed = parseGoogleTranslateResponse(body)
                    if (parsed.isNotBlank()) return parsed
                }
            } catch (_: Exception) {
                if (attempt < 3) {
                    delay(backoffMs)
                    backoffMs *= 2
                }
            }
        }
        return ""
    }

    companion object {
        fun parseGoogleTranslateResponse(jsonBody: String): String {
            return runCatching {
                val root = JSONArray(jsonBody)
                val sentences = root.getJSONArray(0)
                val sb = StringBuilder()
                for (i in 0 until sentences.length()) {
                    val segment = sentences.optJSONArray(i) ?: continue
                    val piece = segment.optString(0, "")
                    sb.append(piece)
                }
                sb.toString().trim()
            }.getOrDefault("")
        }
    }
}
