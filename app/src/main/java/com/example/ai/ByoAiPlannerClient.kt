package com.example.ai

import com.example.catalog.ExerciseCatalog
import com.example.data.local.ByoApiProvider
import com.example.model.Equipment
import com.example.model.MuscleGroup
import com.example.model.PlanDay
import com.example.model.PlanExerciseEntry
import com.example.model.PlanGoal
import com.example.model.PlanSplit
import com.example.model.UserCapacityProfile
import com.example.model.WorkoutPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class ValidatorStatus(val code: String, val labelEn: String, val labelAr: String) {
    IDLE("IDLE", "Idle", "في الانتظار"),
    PASSED("PASSED", "PASSED — Strict Schema Valid", "ناجح — متطابق تماماً مع المخطط والكتالوج"),
    REPAIRED("REPAIRED", "REPAIRED — Auto-Swapped Equipment/IDs", "مُصحَّح تلقائياً — تم تبديل التمارين المتعارضة"),
    FAILED_SAFE_FALLBACK("FAILED_SAFE_FALLBACK", "FAILED_SAFE_FALLBACK — Local Recovery Plan", "تعافٍ آمن — تفعيل الخطة المعايرة محلياً")
}

data class AiPipelineTrace(
    val outgoingPayloadPreview: String = "",
    val rawResponseLog: String = "",
    val validatorStatus: ValidatorStatus = ValidatorStatus.IDLE,
    val validatorSummaryEn: String = "",
    val validatorSummaryAr: String = ""
)

sealed class AiPlanResult {
    data class Success(
        val plan: WorkoutPlan,
        val sanitizedReplacements: Int,
        val droppedInvalidItems: Int,
        val trace: AiPipelineTrace = AiPipelineTrace()
    ) : AiPlanResult()

    data class Error(
        val messageEn: String,
        val messageAr: String,
        val trace: AiPipelineTrace = AiPipelineTrace()
    ) : AiPlanResult()
}

sealed class ApiKeyTestResult {
    data object Idle : ApiKeyTestResult()
    data object Testing : ApiKeyTestResult()
    data class Valid(val messageEn: String, val messageAr: String) : ApiKeyTestResult()
    data class Invalid(val messageEn: String, val messageAr: String) : ApiKeyTestResult()
}

class ByoAiPlannerClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testApiKey(
        provider: ByoApiProvider,
        apiKey: String,
        model: String
    ): ApiKeyTestResult = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext ApiKeyTestResult.Invalid(
                "Please enter an API key first.",
                "يرجى إدخال مفتاح API أولاً."
            )
        }
        try {
            val request = when (provider) {
                ByoApiProvider.GEMINI -> {
                    val bodyJson = JSONObject().apply {
                        put("contents", JSONArray().apply {
                            put(JSONObject().apply {
                                put("parts", JSONArray().apply {
                                    put(JSONObject().put("text", "Reply with OK"))
                                })
                            })
                        })
                    }
                    Request.Builder()
                        .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$trimmedKey")
                        .post(bodyJson.toString().toRequestBody(jsonMediaType))
                        .build()
                }
                ByoApiProvider.OPENAI -> {
                    val bodyJson = JSONObject().apply {
                        put("model", model)
                        put("max_tokens", 10)
                        put("messages", JSONArray().apply {
                            put(JSONObject().put("role", "user").put("content", "Reply OK"))
                        })
                    }
                    Request.Builder()
                        .url("https://api.openai.com/v1/chat/completions")
                        .addHeader("Authorization", "Bearer $trimmedKey")
                        .post(bodyJson.toString().toRequestBody(jsonMediaType))
                        .build()
                }
            }

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    ApiKeyTestResult.Valid(
                        "Connection verified ($model).",
                        "تم التحقق من الاتصال بنجاح ($model)."
                    )
                } else {
                    val code = response.code
                    ApiKeyTestResult.Invalid(
                        "API rejected key (HTTP $code).",
                        "رفض الخادم المفتاح (رمز HTTP $code)."
                    )
                }
            }
        } catch (e: Exception) {
            ApiKeyTestResult.Invalid(
                "Network error: ${e.localizedMessage ?: "Unknown"}",
                "خطأ في الاتصال: ${e.localizedMessage ?: "غير معروف"}"
            )
        }
    }

    fun buildPromptBundle(
        goal: PlanGoal,
        daysPerWeek: Int,
        focusMuscles: Set<MuscleGroup>,
        availableEquipment: Set<Equipment>,
        isHomeMode: Boolean,
        capacity: UserCapacityProfile
    ): Pair<String, String> {
        val gear = availableEquipment + Equipment.BODYWEIGHT
        val equipmentWhitelist = gear.joinToString(", ") { it.id }
        val catalogIndex = ExerciseCatalog.compactIndexForAi(gear)
        val focusList = if (focusMuscles.isEmpty()) "balanced full body" else focusMuscles.joinToString(", ") { it.id }
        val limitsNote = capacity.sorenessOrLimits.trim().ifBlank { "None reported" }

        val systemPrompt = """
            You are an evidence-based strength and conditioning specialist following ACSM and NSCA programming standards.
            When web search or grounding is available in your runtime, consult official exercise-science references; otherwise apply strictly verified biomechanical principles.
            
            STRICT RULES:
            1. Output ONLY valid JSON matching the exact schema below. No markdown fences, no commentary.
            2. LANGUAGE LOCK: Write `title_ar` and every `days[].title_ar` in natural, idiomatic athletic Arabic (e.g., "الأثقال اليدوية", "مقعد التمرين", "القوة العضلية" — NEVER literal transliterations like "دمبل" or "كيتل بل").
            3. CATALOG LOCK: Every `id` MUST exist verbatim in the PROVIDED CATALOG INDEX below. Never invent exercise IDs.
            4. EQUIPMENT LOCK: Every chosen exercise MUST match the USER EQUIPMENT WHITELIST.
            5. CAPACITY CALIBRATION: Adjust weekly volume, rep ranges, and exercise selection to match the athlete's baseline capacity and avoid aggravating any reported soreness/joint limits.
            6. Create exactly $daysPerWeek training days with 4-5 exercises per day.
            
            USER EQUIPMENT WHITELIST: $equipmentWhitelist
            
            CATALOG INDEX (id | name | target_muscle | equipment_required):
            $catalogIndex
            
            REQUIRED JSON SCHEMA:
            {
              "title_en": "string",
              "title_ar": "string (idiomatic athletic Arabic)",
              "duration_minutes": 45,
              "days": [
                {
                  "day_number": 1,
                  "title_en": "string",
                  "title_ar": "string (idiomatic athletic Arabic)",
                  "exercises": [
                    { "id": "catalog_id", "sets": 3, "reps": "8-12", "rest_seconds": 90 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Goal: ${goal.labelEn} (${goal.labelAr})
            Training Days/Week: $daysPerWeek
            Environment: ${if (isHomeMode) "Home" else "Gym"}
            Focus Muscles: $focusList
            Athlete Capacity Baseline:
            - Max Push-Ups: ${capacity.maxPushUps} reps
            - Bench Press Max: ${capacity.maxBenchKg.toInt()} kg
            - Squat Max: ${capacity.maxSquatKg.toInt()} kg
            - Row Max: ${capacity.maxRowKg.toInt()} kg
            - Soreness / Joint Limits: $limitsNote
        """.trimIndent()

        return systemPrompt to userPrompt
    }

    suspend fun generatePlan(
        provider: ByoApiProvider,
        apiKey: String,
        model: String,
        goal: PlanGoal,
        daysPerWeek: Int,
        focusMuscles: Set<MuscleGroup>,
        availableEquipment: Set<Equipment>,
        isHomeMode: Boolean,
        capacity: UserCapacityProfile = UserCapacityProfile()
    ): AiPlanResult = withContext(Dispatchers.IO) {
        val (systemPrompt, userPrompt) = buildPromptBundle(
            goal = goal,
            daysPerWeek = daysPerWeek,
            focusMuscles = focusMuscles,
            availableEquipment = availableEquipment,
            isHomeMode = isHomeMode,
            capacity = capacity
        )
        val payloadPreview = "PROVIDER: ${provider.id} | MODEL: $model\nLANGUAGE_LOCK: idiomatic_athletic_arabic + canonical_exercise_ids\n\n[USER_CAPACITY_PAYLOAD]\n$userPrompt\n\n[SYSTEM_PROMPT_EXCERPT]\n${systemPrompt.take(720)}..."

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext AiPlanResult.Error(
                messageEn = "No API key configured. Open Settings to add your key, or build a calibrated local plan.",
                messageAr = "لم يتم إدخال مفتاح API بعد. افتح الإعدادات لإضافته، أو أنشئ خطة معايرة محلياً فوراً.",
                trace = AiPipelineTrace(
                    outgoingPayloadPreview = payloadPreview,
                    rawResponseLog = "// Aborted: missing local API key",
                    validatorStatus = ValidatorStatus.IDLE,
                    validatorSummaryEn = "Awaiting API key or local fallback.",
                    validatorSummaryAr = "بانتظار مفتاح API أو استخدام المعايرة المحلية."
                )
            )
        }

        try {
            val rawResponseText = when (provider) {
                ByoApiProvider.GEMINI -> callGemini(trimmedKey, model, systemPrompt, userPrompt)
                ByoApiProvider.OPENAI -> callOpenAi(trimmedKey, model, systemPrompt, userPrompt)
            }
            when (val parsed = parseAndValidatePlan(rawResponseText, goal, daysPerWeek, availableEquipment, isHomeMode)) {
                is AiPlanResult.Success -> {
                    parsed.copy(
                        trace = parsed.trace.copy(
                            outgoingPayloadPreview = payloadPreview,
                            rawResponseLog = rawResponseText
                        )
                    )
                }
                is AiPlanResult.Error -> {
                    // Safe fallback recovery so live workouts never crash on malformed AI output
                    val safePlan = generateEquipmentSmartPlan(
                        goal = goal,
                        daysPerWeek = daysPerWeek,
                        focusMuscles = focusMuscles,
                        availableEquipment = availableEquipment,
                        isHomeMode = isHomeMode,
                        capacity = capacity
                    )
                    AiPlanResult.Success(
                        plan = safePlan,
                        sanitizedReplacements = 0,
                        droppedInvalidItems = 0,
                        trace = AiPipelineTrace(
                            outgoingPayloadPreview = payloadPreview,
                            rawResponseLog = rawResponseText,
                            validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                            validatorSummaryEn = "AI output failed JSON/ID validation (${parsed.messageEn}); activated safe calibrated fallback plan.",
                            validatorSummaryAr = "فشل تحقق بنية الاستجابة (${parsed.messageAr})؛ تم تفعيل خطة تعافٍ آمنة ومعايرة تلقائياً."
                        )
                    )
                }
            }
        } catch (e: Exception) {
            val errMsg = e.localizedMessage ?: "Connection error"
            AiPlanResult.Error(
                messageEn = "AI request failed: $errMsg",
                messageAr = "تعذر إتمام الطلب: $errMsg",
                trace = AiPipelineTrace(
                    outgoingPayloadPreview = payloadPreview,
                    rawResponseLog = "// Exception: $errMsg",
                    validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                    validatorSummaryEn = "Request failed ($errMsg). Use Local Calibrated Builder for zero-error fallback.",
                    validatorSummaryAr = "تعذر الاتصال ($errMsg). يمكنك استخدام البناء المحلي الآمن دون انقطاع."
                )
            )
        }
    }

    private fun callGemini(apiKey: String, model: String, systemPrompt: String, userPrompt: String): String {
        val bodyJson = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.35)
                put("responseMimeType", "application/json")
            })
        }
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val root = JSONObject(raw)
            val candidates = root.getJSONArray("candidates")
            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            return parts.getJSONObject(0).getString("text")
        }
    }

    private fun callOpenAi(apiKey: String, model: String, systemPrompt: String, userPrompt: String): String {
        val bodyJson = JSONObject().apply {
            put("model", model)
            put("temperature", 0.35)
            put("response_format", JSONObject().put("type", "json_object"))
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", userPrompt))
            })
        }
        val req = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val root = JSONObject(raw)
            return root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    fun parseAndValidatePlan(
        rawText: String,
        goal: PlanGoal,
        requestedDays: Int,
        availableEquipment: Set<Equipment>,
        isHomeMode: Boolean
    ): AiPlanResult {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx == -1 || endIdx <= startIdx) {
            return AiPlanResult.Error(
                messageEn = "Invalid AI output: response did not contain valid JSON.",
                messageAr = "استجابة غير صالحة: لم يحتوِ الرد على صيغة JSON صحيحة.",
                trace = AiPipelineTrace(
                    rawResponseLog = rawText,
                    validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                    validatorSummaryEn = "Missing JSON object delimiters.",
                    validatorSummaryAr = "لم يتم العثور على بنية JSON صالحة في الرد."
                )
            )
        }

        return try {
            val json = JSONObject(cleaned.substring(startIdx, endIdx + 1))
            val daysArray = json.optJSONArray("days")
            if (daysArray == null || daysArray.length() == 0) {
                return AiPlanResult.Error(
                    messageEn = "Invalid AI plan: no training days returned.",
                    messageAr = "خطة غير صالحة: لم يتم إرجاع أيام تدريب.",
                    trace = AiPipelineTrace(
                        rawResponseLog = rawText,
                        validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                        validatorSummaryEn = "Days array is empty.",
                        validatorSummaryAr = "مصفوفة أيام التدريب فارغة."
                    )
                )
            }

            val gear = availableEquipment + Equipment.BODYWEIGHT
            var replacedCount = 0
            var droppedCount = 0
            val validatedDays = mutableListOf<PlanDay>()

            for (i in 0 until daysArray.length()) {
                val dObj = daysArray.getJSONObject(i)
                val exArr = dObj.optJSONArray("exercises") ?: JSONArray()
                val validEntries = mutableListOf<PlanExerciseEntry>()
                val seenInDay = mutableSetOf<String>()

                for (j in 0 until exArr.length()) {
                    val eObj = exArr.getJSONObject(j)
                    val rawId = eObj.optString("id", "").trim()
                    val catalogDef = ExerciseCatalog.getById(rawId)

                    val resolved = when {
                        catalogDef != null && catalogDef.equipmentRequired in gear -> catalogDef
                        catalogDef != null -> {
                            replacedCount++
                            ExerciseCatalog.findBestSwap(rawId, gear)
                        }
                        else -> {
                            droppedCount++
                            null
                        }
                    }

                    if (resolved != null && seenInDay.add(resolved.id)) {
                        validEntries.add(
                            PlanExerciseEntry(
                                exerciseId = resolved.id,
                                sets = eObj.optInt("sets", resolved.defaultSets).coerceIn(1, 6),
                                targetReps = eObj.optString("reps", resolved.defaultReps).ifBlank { resolved.defaultReps },
                                restSeconds = eObj.optInt("rest_seconds", resolved.defaultRestSec).coerceIn(30, 240)
                            )
                        )
                    }
                }

                if (validEntries.isNotEmpty()) {
                    validatedDays.add(
                        PlanDay(
                            dayNumber = dObj.optInt("day_number", i + 1),
                            titleEn = dObj.optString("title_en", "Day ${i + 1}").ifBlank { "Day ${i + 1}" },
                            titleAr = dObj.optString("title_ar", "اليوم ${i + 1}").ifBlank { "اليوم ${i + 1}" },
                            exercises = validEntries
                        )
                    )
                }
            }

            if (validatedDays.isEmpty()) {
                return AiPlanResult.Error(
                    messageEn = "All returned exercise IDs failed catalog validation.",
                    messageAr = "فشلت مطابقة التمارين المُرجعة مع الكتالوج المعتمد.",
                    trace = AiPipelineTrace(
                        rawResponseLog = rawText,
                        validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                        validatorSummaryEn = "0 valid catalog IDs resolved.",
                        validatorSummaryAr = "لم تتم مطابقة أي معرف تمرين من الكتالوج."
                    )
                )
            }

            val split = when {
                isHomeMode -> PlanSplit.HOME_EXPRESS
                requestedDays >= 5 -> PlanSplit.PUSH_PULL_LEGS
                requestedDays == 4 -> PlanSplit.UPPER_LOWER
                else -> PlanSplit.FULL_BODY
            }

            val plan = WorkoutPlan(
                id = "ai_${UUID.randomUUID().toString().take(8)}",
                titleEn = json.optString("title_en", "Custom ${goal.labelEn}").ifBlank { "Custom ${goal.labelEn}" },
                titleAr = json.optString("title_ar", "خطة مخصصة — ${goal.labelAr}").ifBlank { "خطة مخصصة — ${goal.labelAr}" },
                goal = goal,
                split = split,
                durationMinutes = json.optInt("duration_minutes", 45).coerceIn(20, 90),
                isHomeFriendly = isHomeMode,
                isAiGenerated = true,
                days = validatedDays
            )
            val status = if (replacedCount > 0 || droppedCount > 0) ValidatorStatus.REPAIRED else ValidatorStatus.PASSED
            AiPlanResult.Success(
                plan = plan,
                sanitizedReplacements = replacedCount,
                droppedInvalidItems = droppedCount,
                trace = AiPipelineTrace(
                    rawResponseLog = rawText,
                    validatorStatus = status,
                    validatorSummaryEn = "${validatedDays.size} days validated • $replacedCount gear swaps • $droppedCount invalid IDs dropped.",
                    validatorSummaryAr = "تم التحقق من ${validatedDays.size} أيام • $replacedCount تبديلات للمعدات • $droppedCount معرفات غير معتمدة حُذفت."
                )
            )
        } catch (e: Exception) {
            AiPlanResult.Error(
                messageEn = "Schema parse failure: ${e.localizedMessage ?: "Invalid JSON"}",
                messageAr = "فشل التحقق من بنية الخطة: ${e.localizedMessage ?: "JSON غير صالح"}",
                trace = AiPipelineTrace(
                    rawResponseLog = rawText,
                    validatorStatus = ValidatorStatus.FAILED_SAFE_FALLBACK,
                    validatorSummaryEn = e.localizedMessage ?: "JSON parse error",
                    validatorSummaryAr = e.localizedMessage ?: "خطأ في قراءة JSON"
                )
            )
        }
    }

    fun generateEquipmentSmartPlan(
        goal: PlanGoal,
        daysPerWeek: Int,
        focusMuscles: Set<MuscleGroup>,
        availableEquipment: Set<Equipment>,
        isHomeMode: Boolean,
        capacity: UserCapacityProfile = UserCapacityProfile()
    ): WorkoutPlan {
        val gear = availableEquipment + Equipment.BODYWEIGHT
        val limitsLower = capacity.sorenessOrLimits.lowercase()
        val avoidKnee = listOf("ركب", "knee", "مفصل الركبة").any { it in limitsLower }
        val avoidBack = listOf("أسفل الظهر", "ظهر", "back", "lumbar").any { it in limitsLower }
        val avoidShoulder = listOf("كتف", "shoulder").any { it in limitsLower }

        val eligible = ExerciseCatalog.all.filter { ex ->
            ex.equipmentRequired in gear &&
                !(avoidKnee && ex.id in setOf("ex_barbell_squat", "ex_dumbbell_lunge", "ex_goblet_squat")) &&
                !(avoidBack && ex.id in setOf("ex_barbell_deadlift", "ex_barbell_row")) &&
                !(avoidShoulder && ex.id in setOf("ex_overhead_press", "ex_tricep_dip"))
        }.ifEmpty {
            ExerciseCatalog.all.filter { it.equipmentRequired in gear }
        }

        val focusPool = if (focusMuscles.isEmpty()) MuscleGroup.entries.toSet() else focusMuscles

        val defaultReps = when (goal) {
            PlanGoal.STRENGTH -> if (capacity.maxPushUps < 10) "6-8" else "4-6"
            PlanGoal.HYPERTROPHY -> "8-12"
            PlanGoal.CONDITIONING -> "14-16"
        }
        val defaultRest = when (goal) {
            PlanGoal.STRENGTH -> 120
            PlanGoal.HYPERTROPHY -> 75
            PlanGoal.CONDITIONING -> 45
        }
        val baseSets = when {
            capacity.maxPushUps < 8 -> 3
            goal == PlanGoal.STRENGTH -> 4
            else -> 3
        }

        val days = (1..daysPerWeek.coerceIn(2, 6)).map { dayIdx ->
            val picked = mutableListOf<PlanExerciseEntry>()
            val musclesCycle = when {
                daysPerWeek >= 3 && dayIdx % 3 == 1 -> listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS, MuscleGroup.ARMS, MuscleGroup.CORE)
                daysPerWeek >= 3 && dayIdx % 3 == 2 -> listOf(MuscleGroup.BACK, MuscleGroup.ARMS, MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.CORE)
                daysPerWeek >= 3 -> listOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.CORE, MuscleGroup.SHOULDERS)
                else -> focusPool.toList() + MuscleGroup.entries
            }

            for (m in musclesCycle) {
                if (picked.size >= 5) break
                val candidates = eligible.filter { it.targetMuscle == m && picked.none { p -> p.exerciseId == it.id } }
                val match = candidates.getOrNull((dayIdx - 1) % candidates.size.coerceAtLeast(1))
                if (match != null) {
                    picked.add(
                        PlanExerciseEntry(
                            exerciseId = match.id,
                            sets = if (match.targetMuscle in focusPool) (baseSets + 1).coerceAtMost(5) else baseSets,
                            targetReps = if (match.id == "ex_plank") "45s" else defaultReps,
                            restSeconds = defaultRest
                        )
                    )
                }
            }
            for (ex in eligible) {
                if (picked.size >= 4) break
                if (picked.none { it.exerciseId == ex.id }) {
                    picked.add(PlanExerciseEntry(ex.id, baseSets, defaultReps, defaultRest))
                }
            }

            val dayTitleEn = when {
                daysPerWeek >= 3 && dayIdx % 3 == 1 -> "Day $dayIdx — Push & Core"
                daysPerWeek >= 3 && dayIdx % 3 == 2 -> "Day $dayIdx — Pull & Posterior"
                daysPerWeek >= 3 -> "Day $dayIdx — Legs & Power"
                else -> "Day $dayIdx — Full Body"
            }
            val dayTitleAr = when {
                daysPerWeek >= 3 && dayIdx % 3 == 1 -> "اليوم $dayIdx — الدفع والجذع"
                daysPerWeek >= 3 && dayIdx % 3 == 2 -> "اليوم $dayIdx — السحب والظهر"
                daysPerWeek >= 3 -> "اليوم $dayIdx — الأرجل والثبات"
                else -> "اليوم $dayIdx — الجسم بالكامل"
            }

            PlanDay(dayIdx, dayTitleEn, dayTitleAr, picked)
        }

        return WorkoutPlan(
            id = "smart_${UUID.randomUUID().toString().take(8)}",
            titleEn = "${goal.labelEn} • ${if (isHomeMode) "Home" else "Gym"} ${daysPerWeek}D",
            titleAr = "${goal.labelAr} • ${if (isHomeMode) "منزلي" else "نادي"} ($daysPerWeek أيام)",
            goal = goal,
            split = if (isHomeMode) PlanSplit.HOME_EXPRESS else PlanSplit.FULL_BODY,
            durationMinutes = if (goal == PlanGoal.CONDITIONING) 30 else 45,
            isHomeFriendly = isHomeMode,
            isAiGenerated = false,
            days = days
        )
    }
}
