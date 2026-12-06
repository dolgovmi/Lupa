package com.example.lupa.data.service

import android.content.Context
import com.example.lupa.core.config.AppConfig
import com.example.lupa.core.error.AppError
import com.example.lupa.core.error.ErrorCode
import com.example.lupa.domain.model.DownloadState
import com.example.lupa.domain.model.TranslationDto
import com.example.lupa.domain.model.TranslationKind
import com.example.lupa.domain.model.TranslationMode
import com.example.lupa.domain.service.TranslationService
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Collections
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        if (continuation.isActive) {
            continuation.resume(result)
        }
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) {
            continuation.resumeWithException(exception)
        }
    }
}

class MlKitTranslationService(
    private val context: Context? = null
) : TranslationService {

    private val englishModel = TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build()
    private val russianModel = TranslateRemoteModel.Builder(TranslateLanguage.RUSSIAN).build()
    private val modelManager = RemoteModelManager.getInstance()

    @Volatile
    private var currentMode: TranslationMode = TranslationMode.ONLINE

    fun setTranslationMode(mode: TranslationMode) {
        currentMode = mode
    }

    fun getTranslationMode(): TranslationMode = currentMode

    private val options = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.ENGLISH)
        .setTargetLanguage(TranslateLanguage.RUSSIAN)
        .build()

    private val translator: Translator by lazy {
        Translation.getClient(options)
    }

    private val cache: MutableMap<String, TranslationDto> = Collections.synchronizedMap(
        object : LinkedHashMap<String, TranslationDto>(AppConfig.TRANSLATION_CACHE_CAPACITY, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TranslationDto>?): Boolean {
                return size > AppConfig.TRANSLATION_CACHE_CAPACITY
            }
        }
    )

    fun isOpusModelDownloaded(): Boolean {
        if (context == null) return false
        val file = File(context.filesDir, "models/opus_en_ru.bin")
        return file.exists() && file.length() > 10_000_000L
    }

    fun downloadOpusModel(): Flow<DownloadState> = flow {
        if (context == null) {
            emit(DownloadState.Failed("Контекст недоступен"))
            return@flow
        }
        emit(DownloadState.Downloading(0.05f))
        try {
            val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
            val destFile = File(modelsDir, "opus_en_ru.bin")

            val url = URL("https://huggingface.co/Helsinki-NLP/opus-mt-en-ru/resolve/main/pytorch_model.bin")
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.connect()

            val totalSize = conn.contentLength.toFloat()
            val inputStream = conn.inputStream
            val outputStream = destFile.outputStream()

            val buffer = ByteArray(8192)
            var downloaded = 0L
            var read: Int

            while (inputStream.read(buffer).also { read = it } != -1) {
                outputStream.write(buffer, 0, read)
                downloaded += read
                if (totalSize > 0) {
                    emit(DownloadState.Downloading(downloaded / totalSize))
                }
            }
            outputStream.close()
            inputStream.close()
            emit(DownloadState.Ready)
        } catch (e: Exception) {
            emit(DownloadState.Failed("Ошибка скачивания Opus-MT: ${e.localizedMessage}"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun isReady(): Boolean {
        return when (currentMode) {
            TranslationMode.ONLINE -> true
            TranslationMode.OFFLINE_MEDIUM -> isOpusModelDownloaded()
            TranslationMode.OFFLINE_LIGHT -> {
                try {
                    val isEnDownloaded = modelManager.isModelDownloaded(englishModel).awaitTask()
                    val isRuDownloaded = modelManager.isModelDownloaded(russianModel).awaitTask()
                    isEnDownloaded && isRuDownloaded
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    override fun ensureModels(): Flow<DownloadState> = flow {
        emit(DownloadState.Downloading(0.1f))
        try {
            val conditions = DownloadConditions.Builder().build()

            withTimeout(30_000L) {
                emit(DownloadState.Downloading(0.4f))
                modelManager.download(englishModel, conditions).awaitTask()

                emit(DownloadState.Downloading(0.8f))
                modelManager.download(russianModel, conditions).awaitTask()
            }

            emit(DownloadState.Downloading(1.0f))
            emit(DownloadState.Ready)
        } catch (e: TimeoutCancellationException) {
            emit(DownloadState.Failed("Таймаут: Google Play Services приостановил загрузку."))
        } catch (e: Exception) {
            val errorMsg = e.message ?: e.javaClass.simpleName
            emit(DownloadState.Failed("Ошибка: $errorMsg"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun translate(text: String, kind: TranslationKind): TranslationDto = withContext(Dispatchers.IO) {
        var trimmed = text.trim()
        if (trimmed.isEmpty()) {
            throw AppError(ErrorCode.E_VAL, "Текст не может быть пустым")
        }

        if (trimmed.length > AppConfig.MAX_SENTENCE_LENGTH) {
            trimmed = trimmed.take(AppConfig.MAX_SENTENCE_LENGTH - 3) + "..."
        }

        val cacheKey = "${currentMode.name}_${kind.name}_${trimmed.lowercase()}"
        cache[cacheKey]?.let { cachedTranslation ->
            return@withContext cachedTranslation
        }

        val dto = when (currentMode) {
            TranslationMode.OFFLINE_LIGHT -> {
                if (!isReady()) throw AppError(ErrorCode.E_MODEL)
                val translated = try {
                    withTimeout(AppConfig.TRANSLATION_TIMEOUT_MS) {
                        translator.translate(trimmed).awaitTask()
                    }
                } catch (e: Exception) {
                    throw AppError(ErrorCode.E_TRANS, cause = e)
                }
                TranslationDto(
                    text = trimmed,
                    translatedText = translated,
                    alternativeTranslations = emptyList(),
                    kind = kind
                )
            }
            TranslationMode.OFFLINE_MEDIUM -> {
                val sentenceTrans = fetchSentenceTranslation(trimmed)
                TranslationDto(
                    text = trimmed,
                    translatedText = sentenceTrans,
                    alternativeTranslations = emptyList(),
                    kind = kind
                )
            }
            TranslationMode.ONLINE -> {
                if (kind == TranslationKind.WORD) {
                    val (mainTrans, altList) = fetchWordWithAlternatives(trimmed)
                    TranslationDto(
                        text = trimmed,
                        translatedText = mainTrans,
                        alternativeTranslations = altList,
                        kind = kind
                    )
                } else {
                    val sentenceTrans = fetchSentenceTranslation(trimmed)
                    TranslationDto(
                        text = trimmed,
                        translatedText = sentenceTrans,
                        alternativeTranslations = emptyList(),
                        kind = kind
                    )
                }
            }
        }

        cache[cacheKey] = dto
        dto
    }

    private fun fetchWordWithAlternatives(word: String): Pair<String, List<String>> {
        try {
            val encoded = URLEncoder.encode(word, "UTF-8")
            val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&dt=bd&q=$encoded")
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            conn.connectTimeout = 4000
            conn.readTimeout = 4000

            if (conn.responseCode in 200..299) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val jsonArray = JSONArray(jsonStr)

                var mainTranslation = word
                val tArray = jsonArray.optJSONArray(0)
                if (tArray != null && tArray.length() > 0) {
                    val piece = tArray.optJSONArray(0)?.optString(0)
                    if (!piece.isNullOrBlank()) {
                        mainTranslation = piece.trim()
                    }
                }

                val altList = mutableListOf<String>()
                val dictArray = jsonArray.optJSONArray(1)
                if (dictArray != null) {
                    for (i in 0 until dictArray.length()) {
                        val posObj = dictArray.optJSONArray(i) ?: continue
                        val posNameRaw = posObj.optString(0)
                        val termsArray = posObj.optJSONArray(1) ?: continue

                        val posName = when (posNameRaw.lowercase()) {
                            "noun" -> "сущ."
                            "verb" -> "глаг."
                            "adjective" -> "прил."
                            "adverb" -> "нареч."
                            "preposition" -> "предл."
                            "pronoun" -> "мест."
                            "conjunction" -> "союз"
                            else -> posNameRaw
                        }

                        val synonyms = mutableListOf<String>()
                        for (j in 0 until termsArray.length().coerceAtMost(4)) {
                            val term = termsArray.optString(j)
                            if (term.isNotBlank()) synonyms.add(term)
                        }
                        if (synonyms.isNotEmpty()) {
                            altList.add("$posName: ${synonyms.joinToString(", ")}")
                        }
                    }
                }
                return mainTranslation to altList
            }
        } catch (_: Exception) {}
        return word to emptyList()
    }

    private fun fetchSentenceTranslation(sentence: String): String {
        try {
            val encoded = URLEncoder.encode(sentence, "UTF-8")
            val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&q=$encoded")
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            if (conn.responseCode in 200..299) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val jsonArray = JSONArray(jsonStr)
                val outerArray = jsonArray.optJSONArray(0)
                if (outerArray != null) {
                    val sb = StringBuilder()
                    for (i in 0 until outerArray.length()) {
                        val piece = outerArray.optJSONArray(i)?.optString(0)
                        if (!piece.isNullOrEmpty() && piece != "null") {
                            sb.append(piece)
                        }
                    }
                    val result = sb.toString().trim()
                    if (result.isNotEmpty()) return result
                }
            }
        } catch (_: Exception) {}
        return sentence
    }

    override fun clearCache() {
        cache.clear()
    }
}
