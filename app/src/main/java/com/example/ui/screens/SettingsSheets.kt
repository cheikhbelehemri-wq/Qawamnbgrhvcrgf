package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ai.ApiKeyTestResult
import com.example.data.local.ByoApiProvider
import com.example.data.local.UserSettingsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedSettingsSheet(
    settings: UserSettingsState,
    testResult: ApiKeyTestResult,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleGoogleFit: (Boolean) -> Unit,
    onJumpTo3dTwin: () -> Unit,
    onOpen3dNotesAndGlossary: () -> Unit,
    onSaveApiConfig: (ByoApiProvider, String, String) -> Unit,
    onTestApiKey: (ByoApiProvider, String, String) -> Unit,
    onClearApiKey: () -> Unit
) {
    var provider by remember(settings.provider) { mutableStateOf(settings.provider) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var customModel by remember(settings.customModel) { mutableStateOf(settings.customModel) }
    var revealKey by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "إعدادات قوام 3D" else "Qawam 3D Settings",
                style = MaterialTheme.typography.headlineSmall
            )

            // 1. Dark / Light Mode & Language
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = if (isArabic) "تبديل الوضع: مظلم / منير" else "Theme Mode: Dark / Light",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (settings.darkTheme) {
                                        if (isArabic) "الوضع الحالي: مظلم (مناسب لإضاءة النادي)" else "Current: Dark (Gym-friendly)"
                                    } else {
                                        if (isArabic) "الوضع الحالي: منير" else "Current: Light"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.darkTheme,
                            onCheckedChange = onSetDarkTheme,
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = if (isArabic) "لغة الواجهة: العربية" else "Interface Language: English",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("toggle_language_button")
                        ) {
                            Text(if (isArabic) "English" else "العربية")
                        }
                    }
                }
            }

            // 2. Google Fit Integration
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                tint = if (settings.googleFitConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(
                                    text = if (isArabic) "ربط Google Fit" else "Google Fit Sync",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (settings.googleFitConnected) {
                                        if (isArabic) "الحالة: متصل محلياً (جاهز للمزامنة)" else "Status: Connected (Local Sandbox)"
                                    } else {
                                        if (isArabic) "الحالة: غير متصل" else "Status: Disconnected"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (settings.googleFitConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.googleFitConnected,
                            onCheckedChange = onToggleGoogleFit,
                            modifier = Modifier.testTag("settings_google_fit_switch")
                        )
                    }
                    Text(
                        text = if (isArabic) {
                            "ملاحظة: يتم حفظ جلساتك محلياً بأمان. تتطلب المزامنة السحابية الفعلية عبر OAuth / Health Connect تفعيل خدمات Google Play وإذن الصحة على الجهاز الفعلي؛ في بيئة المعاينة يعمل الربط كمحاكاة آمنة لحالة الاتصال."
                        } else {
                            "Note: Sessions stay safely stored locally. Live Google Fit / Health Connect OAuth sync requires Google Play Services and user consent on a physical device; in sandbox previews this acts as a safe connection placeholder."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. 3D Body Twin Quick Controls & Glossary
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "تعديل المجسم ثلاثي الأبعاد والمصطلحات" else "3D Twin & Terminology",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onJumpTo3dTwin()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_jump_3d_button")
                        ) {
                            Icon(Icons.Filled.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "تعديل المجسم 3D" else "Adjust 3D Twin")
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpen3dNotesAndGlossary()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "القاموس والملفات" else "Glossary & GLB")
                        }
                    }
                }
            }

            // 4. BYO-API Key Section
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isArabic) "مفتاح API لمصمم الخطط الذكي" else "BYO-API Key Configuration",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) {
                                    "تحذير الخصوصية: يُخزَّن المفتاح محلياً على جهازك فقط في مساحة التطبيق الآمنة ولا يُرفع لأي خادم وسيط."
                                } else {
                                    "Privacy warning: Key is stored locally on-device only and sent directly to your provider endpoint."
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ByoApiProvider.entries.forEach { p ->
                            FilterChip(
                                selected = provider == p,
                                onClick = { provider = p },
                                label = { Text(if (isArabic) p.labelAr else p.labelEn) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text(if (isArabic) "مفتاح API" else "API Key") },
                        singleLine = true,
                        visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { revealKey = !revealKey }) {
                                Icon(
                                    if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (isArabic) "إظهار/إخفاء المفتاح" else "Toggle visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("byo_api_key_input")
                    )

                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { customModel = it },
                        label = { Text(if (isArabic) "النموذج (اختياري)" else "Model Override (optional)") },
                        placeholder = { Text(provider.defaultModel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (testResult) {
                        is ApiKeyTestResult.Testing -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(if (isArabic) "جاري اختبار الاتصال..." else "Testing connection...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is ApiKeyTestResult.Valid -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isArabic) testResult.messageAr else testResult.messageEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        is ApiKeyTestResult.Invalid -> {
                            Text(
                                text = if (isArabic) testResult.messageAr else testResult.messageEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        ApiKeyTestResult.Idle -> Unit
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onTestApiKey(provider, apiKey, customModel) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isArabic) "اختبار الاتصال" else "Test Connection")
                        }
                        Button(
                            onClick = {
                                onSaveApiConfig(provider, apiKey, customModel)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_api_key_button")
                        ) {
                            Text(if (isArabic) "حفظ المفتاح" else "Save Key")
                        }
                    }

                    if (apiKey.isNotBlank() || settings.apiKey.isNotBlank()) {
                        TextButton(
                            onClick = {
                                apiKey = ""
                                onClearApiKey()
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "مسح المفتاح" else "Clear Key", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeDArchitectureNotesSheet(
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isArabic) "بنية المجسم 3D وقاموس المصطلحات" else "3D Twin Architecture & Athletic Glossary",
                style = MaterialTheme.typography.titleLarge
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "1. المحرك الهيكلي المدمج وفتحة GLB" else "1. Built-in Articulated Rig & GLB Asset Slot",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) {
                            "يعتمد التطبيق على هيكل مفصلي مترابط (حوض ← عمود فقري ← أكتاف ← أطراف بتتبع عكسي ثنائي العظام) مع نظام إحداثيات موحد لمقعد التمرين والأرض، إضافةً إلى فتحة جاهزة لتحميل ملفات GLB/GLTF مع الرجوع السلس للمجسم المدمج."
                        } else {
                            "Uses a hierarchical articulated mannequin rig with 2-bone IK limbs, unified bench/floor coordinate space, camera presets (3/4, Side, Top), and a clean GLB/GLTF loader slot with automatic procedural fallback."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "2. قاموس المصطلحات الرياضية العربية المعتمدة" else "2. Idiomatic Arabic Athletic Glossary",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val glossary = listOf(
                        "الأثقال اليدوية" to "Free Weights / Dumbbells",
                        "الكرة الحديدية" to "Kettlebell",
                        "البار الأولمبي" to "Olympic Barbell",
                        "مقعد التمرين" to "Training Bench",
                        "عارضة العقلة" to "Pull-Up Bar",
                        "أجهزة الكوابل" to "Cable Station",
                        "القرفصاء" to "Squat",
                        "الرفعة المميتة" to "Deadlift",
                        "تمرين الطعن" to "Lunge",
                        "الثبات الأفقي" to "Plank",
                        "تضخيم العضلات" to "Muscle Hypertrophy",
                        "بناء القوة العضلية" to "Neuromuscular Strength"
                    )
                    glossary.forEach { (ar, en) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ar, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(en, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(if (isArabic) "فهمت" else "Got it")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
