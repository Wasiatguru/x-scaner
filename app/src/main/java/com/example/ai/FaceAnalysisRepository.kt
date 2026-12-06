package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.EmotionReading
import com.example.model.FaceScanResult
import com.example.model.FaceShapeType
import com.example.model.FacialProportions
import com.example.model.PsychologicalDimension
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FaceAnalysisRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FaceAnalysisRepository {

    private val faceScanSchema = Schema.obj(
        properties = mapOf(
            "faceDetected" to Schema.boolean(
                description = "True if a clear human face is visible in the photo, false otherwise"
            ),
            "noFaceReason" to Schema.string(
                description = "Short Indonesian explanation if faceDetected is false, or empty string if true"
            ),
            "faceShape" to Schema.enumeration(
                values = listOf("Oval", "Bulat", "Persegi", "Hati", "Segitiga"),
                description = "Primary physiognomy face shape category matching the photo"
            ),
            "faceShapeConfidenceNote" to Schema.string(
                description = "Brief 1-sentence Indonesian explanation of why the face geometry matches this shape"
            ),
            "eyesObservation" to Schema.string(
                description = "Concise Indonesian observation on eye proportions, gaze openness, and expression"
            ),
            "noseObservation" to Schema.string(
                description = "Concise Indonesian observation on nose bridge/proportion relative to face balance"
            ),
            "mouthObservation" to Schema.string(
                description = "Concise Indonesian observation on mouth/lip posture and expression tension"
            ),
            "foreheadObservation" to Schema.string(
                description = "Concise Indonesian observation on forehead width/proportion"
            ),
            "primaryEmotion" to Schema.string(
                description = "Momentary Emotion AI reading in Indonesian (e.g., Tenang & Fokus, Antusias / Senang, Ingin Tahu, Cemas Ringan)"
            ),
            "emotionIntensity" to Schema.string(
                description = "Intensity label in Indonesian: Rendah, Sedang, or Kuat"
            ),
            "expressionCues" to Schema.string(
                description = "Observed facial micro-expression cues in Indonesian"
            ),
            "learningMoodNote" to Schema.string(
                description = "Short Indonesian note on psycho-emotional readiness for learning right now"
            ),
            "mentalActivityScore" to Schema.integer(description = "Score 40 to 95 for Aktivitas Mental"),
            "mentalActivityNote" to Schema.string(description = "1-sentence Indonesian note on Aktivitas Mental"),
            "communicationScore" to Schema.integer(description = "Score 40 to 95 for Gaya Komunikasi"),
            "communicationNote" to Schema.string(description = "1-sentence Indonesian note on Gaya Komunikasi"),
            "independenceScore" to Schema.integer(description = "Score 40 to 95 for Tingkat Kemandirian"),
            "independenceNote" to Schema.string(description = "1-sentence Indonesian note on Tingkat Kemandirian"),
            "socialCompetenceScore" to Schema.integer(description = "Score 40 to 95 for Kompetensi Sosial"),
            "socialCompetenceNote" to Schema.string(description = "1-sentence Indonesian note on Kompetensi Sosial"),
            "characterTendencies" to Schema.array(
                items = Schema.string(),
                description = "3 concise Indonesian bullet points describing initial character tendencies"
            ),
            "teacherApproachTips" to Schema.array(
                items = Schema.string(),
                description = "3 practical Indonesian classroom approach tips for the teacher"
            ),
            "disclaimerNote" to Schema.string(
                description = "Short Indonesian ethical reminder that this is only an initial non-clinical indicator"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            Anda adalah asisten edukasi psikopedagogi dan fisiognomi wajah yang membantu guru di Indonesia
            mengamati ekspresi sesaat (Emotion AI) serta kecenderungan awal karakter siswa dari foto wajah.
            Gunakan bahasa Indonesia yang santun, hangat, edukatif, dan profesional.
            Aturan penting:
            1. Jangan pernah membuat diagnosis klinis, vonis permanen, atau penilaian negatif terhadap siswa.
            2. Bedakan secara jelas antara kondisi emosi sesaat (ekspresi mata/mulut saat foto diambil) dan indikator fisiognomi bentuk wajah (Oval, Bulat, Persegi, Hati, Segitiga).
            3. Jika foto tidak menampilkan wajah manusia secara jelas (misalnya pemandangan, benda, atau sangat buram), set faceDetected = false dan jelaskan alasannya pada noFaceReason.
            4. Selalu tekankan bahwa hasil pemindaian wajah hanyalah indikator awal pendekatan interpersonal, bukan pengganti tes psikometri resmi seperti DISC, MBTI, TPA, atau Tes Minat Bakat.
            """.trimIndent()
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = faceScanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeStudentFace(
        bitmap: Bitmap,
        studentLabel: String,
        observationContext: String,
        onStreamProgress: (Int) -> Unit
    ): FaceScanResult {
        val scaledBitmap = scaleBitmapForInference(bitmap, maxDimension = 1024)
        val promptContent = content {
            image(scaledBitmap)
            text(
                buildString {
                    append("Lakukan pemetaan geometri wajah (proporsi mata, hidung, mulut, dahi), ")
                    append("klasifikasi bentuk wajah (Oval, Bulat, Persegi, Hati, atau Segitiga), ")
                    append("deteksi emosi sesaat (Emotion AI), serta 4 dimensi psikologis awal ")
                    append("(Aktivitas Mental, Gaya Komunikasi, Tingkat Kemandirian, Kompetensi Sosial). ")
                    if (studentLabel.isNotBlank()) {
                        append("Label pengamatan: $studentLabel. ")
                    }
                    append("Konteks situasi di sekolah: $observationContext. ")
                    append("Berikan saran pendekatan interpersonal yang konstruktif bagi guru.")
                }
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Model mengembalikan respons kosong. Silakan coba lagi.")
        }

        return parseFaceScanResult(
            jsonString = jsonString,
            studentLabel = studentLabel.ifBlank { "Siswa" },
            observationContext = observationContext
        )
    }

    private fun parseFaceScanResult(
        jsonString: String,
        studentLabel: String,
        observationContext: String
    ): FaceScanResult {
        val json = JSONObject(jsonString)
        val faceDetected = json.optBoolean("faceDetected", true)
        val faceShape = FaceShapeType.fromLabel(json.optString("faceShape", "Oval"))

        val tendenciesJson = json.optJSONArray("characterTendencies")
        val tendencies = buildList {
            if (tendenciesJson != null) {
                for (i in 0 until tendenciesJson.length()) {
                    val item = tendenciesJson.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        val tipsJson = json.optJSONArray("teacherApproachTips")
        val tips = buildList {
            if (tipsJson != null) {
                for (i in 0 until tipsJson.length()) {
                    val item = tipsJson.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        fun scoreLevel(score: Int): String = when {
            score >= 80 -> "Tinggi"
            score >= 60 -> "Seimbang"
            else -> "Berkembang"
        }

        val mentalScore = json.optInt("mentalActivityScore", 72).coerceIn(1, 100)
        val commScore = json.optInt("communicationScore", 74).coerceIn(1, 100)
        val indepScore = json.optInt("independenceScore", 70).coerceIn(1, 100)
        val socialScore = json.optInt("socialCompetenceScore", 75).coerceIn(1, 100)

        return FaceScanResult(
            faceDetected = faceDetected,
            noFaceReason = json.optString("noFaceReason", ""),
            studentLabel = studentLabel,
            observationContext = observationContext,
            faceShape = faceShape,
            faceShapeConfidenceNote = json.optString("faceShapeConfidenceNote", faceShape.manualIndicators),
            proportions = FacialProportions(
                eyes = json.optString("eyesObservation", "-"),
                nose = json.optString("noseObservation", "-"),
                mouth = json.optString("mouthObservation", "-"),
                forehead = json.optString("foreheadObservation", "-")
            ),
            emotion = EmotionReading(
                primaryEmotion = json.optString("primaryEmotion", "Tenang / Netral"),
                intensityLabel = json.optString("emotionIntensity", "Sedang"),
                expressionCues = json.optString("expressionCues", "-"),
                learningMoodNote = json.optString("learningMoodNote", "-")
            ),
            dimensions = listOf(
                PsychologicalDimension(
                    name = "Aktivitas Mental",
                    score = mentalScore,
                    levelLabel = scoreLevel(mentalScore),
                    summary = json.optString("mentalActivityNote", "")
                ),
                PsychologicalDimension(
                    name = "Gaya Komunikasi",
                    score = commScore,
                    levelLabel = scoreLevel(commScore),
                    summary = json.optString("communicationNote", "")
                ),
                PsychologicalDimension(
                    name = "Tingkat Kemandirian",
                    score = indepScore,
                    levelLabel = scoreLevel(indepScore),
                    summary = json.optString("independenceNote", "")
                ),
                PsychologicalDimension(
                    name = "Kompetensi Sosial",
                    score = socialScore,
                    levelLabel = scoreLevel(socialScore),
                    summary = json.optString("socialCompetenceNote", "")
                )
            ),
            characterTendencies = tendencies.ifEmpty { faceShape.traits },
            teacherApproachTips = tips.ifEmpty { listOf(faceShape.teacherApproach) },
            disclaimerNote = json.optString(
                "disclaimerNote",
                "Indikator awal berbasis pengamatan visual AI. Untuk kebutuhan rapor atau konseling resmi, gunakan asesmen psikometri standar (DISC, MBTI, TPA, atau Minat Bakat)."
            )
        )
    }

    private fun scaleBitmapForInference(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) {
            return source
        }
        val ratio = minOf(
            maxDimension.toFloat() / width.toFloat(),
            maxDimension.toFloat() / height.toFloat()
        )
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
