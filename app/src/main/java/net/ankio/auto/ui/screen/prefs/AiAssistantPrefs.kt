/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *   limitations under the License.
 */

package net.ankio.auto.ui.screen.prefs

import net.ankio.auto.R
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.DefaultData

/** AI 助理设置 */
object AiAssistantPrefs {


    /** 提示词 key → 默认值（为空时回退默认） */
    val promptDefaults = mapOf(
        "aiBillRecognitionPrompt" to DefaultData.AI_BILL_RECOGNITION_PROMPT,
        "aiAssetMappingPrompt" to DefaultData.AI_ASSET_MAPPING_PROMPT,
        "aiCategoryRecognitionPrompt" to DefaultData.AI_CATEGORY_RECOGNITION_PROMPT,
        "aiSummaryPrompt" to DefaultData.AI_SUMMARY_PROMPT,
    )

    fun store(): PrefStore = TablePrefStore(
        bools = mapOf(
            "featureAiAvailable" to ({ PrefManager.featureAiAvailable } to { v: Boolean -> PrefManager.featureAiAvailable = v }),
            "aiBillRecognition" to ({ PrefManager.aiBillRecognition } to { v: Boolean -> PrefManager.aiBillRecognition = v }),
            "aiVisionRecognition" to ({ PrefManager.aiVisionRecognition } to { v: Boolean -> PrefManager.aiVisionRecognition = v }),
            "aiCategoryRecognition" to ({ PrefManager.aiCategoryRecognition } to { v: Boolean -> PrefManager.aiCategoryRecognition = v }),
            "aiAssetMapping" to ({ PrefManager.aiAssetMapping } to { v: Boolean -> PrefManager.aiAssetMapping = v }),
            "aiMonthlySummary" to ({ PrefManager.aiMonthlySummary } to { v: Boolean -> PrefManager.aiMonthlySummary = v }),
        ),
        strs = mapOf(
            "aiBillRecognitionPrompt" to ({ PrefManager.aiBillRecognitionPrompt } to { v: String -> PrefManager.aiBillRecognitionPrompt = v }),
            "aiAssetMappingPrompt" to ({ PrefManager.aiAssetMappingPrompt } to { v: String -> PrefManager.aiAssetMappingPrompt = v }),
            "aiCategoryRecognitionPrompt" to ({ PrefManager.aiCategoryRecognitionPrompt } to { v: String -> PrefManager.aiCategoryRecognitionPrompt = v }),
            "aiSummaryPrompt" to ({ PrefManager.aiSummaryPrompt } to { v: String -> PrefManager.aiSummaryPrompt = v }),
        ),
    )

    fun controller(store: PrefStore, openAiConfig: () -> Unit, defaults: Map<String, String> = promptDefaults): PrefsController {
        val available = { store.bool("featureAiAvailable") }
        fun feature(key: String, icon: Int, title: Int, summary: Int) =
            SwitchPref(key, icon, title, summary, { store.bool(key) }, { store.setBool(key, it) }, enabled = available)
        fun prompt(key: String, title: Int) = TextPref(
            key, R.drawable.icon_edit, title,
            summary = { previewText(store.str(key).ifBlank { defaults.getValue(key) }) },
            get = { store.str(key).ifBlank { defaults.getValue(key) } },
            set = { store.setStr(key, it.ifBlank { defaults.getValue(key) }); true },
            multiLine = true,
            enabled = available,
        )
        return PrefsController(listOf(
            PrefSection(R.string.setting_ai_config, listOf(
                ClickPref("aiConfig", R.drawable.ic_ai, R.string.setting_ai_config,
                    { it.getString(R.string.setting_ai_config_summary) }, openAiConfig),
            )),
            PrefSection(R.string.setting_ai, listOf(
                SwitchPref("featureAiAvailable", R.drawable.ic_ai, R.string.setting_ai_feature_available,
                    R.string.setting_ai_feature_available_summary, available, { store.setBool("featureAiAvailable", it) }),
                feature("aiBillRecognition", R.drawable.ic_ai, R.string.setting_ai_bill_recognition, R.string.setting_ai_bill_recognition_summary),
                feature("aiVisionRecognition", R.drawable.ic_ai, R.string.setting_ai_vision_recognition, R.string.setting_ai_vision_recognition_summary),
                feature("aiCategoryRecognition", R.drawable.setting2_icon_category, R.string.setting_ai_category_recognition, R.string.setting_ai_category_recognition_summary),
                feature("aiAssetMapping", R.drawable.setting_icon_ai_map, R.string.setting_ai_asset_mapping, R.string.setting_ai_asset_mapping_summary),
                feature("aiMonthlySummary", R.drawable.ic_ai, R.string.setting_ai_monthly_summary, R.string.setting_ai_monthly_summary_summary),
            )),
            PrefSection(R.string.setting_category_prompt_management, listOf(
                prompt("aiBillRecognitionPrompt", R.string.setting_ai_bill_recognition_prompt),
                prompt("aiAssetMappingPrompt", R.string.setting_ai_asset_mapping_prompt),
                prompt("aiCategoryRecognitionPrompt", R.string.setting_ai_category_recognition_prompt),
                prompt("aiSummaryPrompt", R.string.setting_ai_summary_prompt),
            )),
        ))
    }
}
