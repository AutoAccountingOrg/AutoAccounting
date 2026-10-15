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

package net.ankio.auto.ui.page

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.gson.Gson
import net.ankio.auto.R
import net.ankio.auto.http.api.CategoryRuleAPI
import net.ankio.auto.http.api.RuleManageAPI
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.screen.rule.CategoryRulesViewModel
import net.ankio.auto.ui.screen.rule.DataRulesViewModel
import net.ankio.auto.ui.screen.rule.RuleManageScreen
import net.ankio.auto.ui.screen.rule.RuleRepository
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.getAppInfoFromPackageName
import org.ezbook.server.db.model.CategoryRuleModel
import org.ezbook.server.db.model.RuleModel

/** 规则管理（数据规则 / 分类规则两个标签）—— nav_graph 宿主 */
class RuleManagePage : ComposePage() {
    private object Repo : RuleRepository {
        override suspend fun rules(app: String, type: String, creator: String, page: Int, limit: Int, search: String) =
            RuleManageAPI.list(app, type, creator, page, limit, search)
        override suspend fun apps() = RuleManageAPI.apps().keySet().mapNotNull { p -> getAppInfoFromPackageName(p)?.let { p to it.name } }
        override suspend fun update(rule: RuleModel) { RuleManageAPI.update(rule) }
        override suspend fun delete(id: Int) { RuleManageAPI.delete(id) }
        override suspend fun categoryRules(page: Int, limit: Int) = CategoryRuleAPI.list(page, limit)
        override suspend fun putCategoryRule(rule: CategoryRuleModel) { CategoryRuleAPI.put(rule) }
        override suspend fun removeCategoryRule(id: Long) { CategoryRuleAPI.remove(id) }
    }

    companion object {
        /** 0=识别规则 1=分类规则（分类规则在 映射 页中展示） */
        const val ARG_TAB = "tab"
    }

    private var data: DataRulesViewModel? = null
    private var category: CategoryRulesViewModel? = null

    override fun onResume() {
        super.onResume()
        data?.refresh(); category?.reload()
    }

    @Composable
    override fun Content() {
        val d = viewModel<DataRulesViewModel>(factory = viewModelFactory { initializer { DataRulesViewModel(Repo, { ToastUtils.info(it) }) } })
        val cvm = viewModel<CategoryRulesViewModel>(factory = viewModelFactory { initializer { CategoryRulesViewModel(Repo) } })
        if (data == null) { data = d; category = cvm; d.refresh(); cvm.reload() }
        val tab = arguments?.getInt(ARG_TAB) ?: 0
        RuleManageScreen(d, cvm, onBack = ::navigateUp, fixedTab = tab,
            onEditRule = { appNav().navigate(R.id.RuleEditV3Page, Bundle().apply { putString("rule", Gson().toJson(it)) }) },
            onEditCategoryRule = { r ->
                appNav().navigate(R.id.categoryRuleEditPage, r?.let { Bundle().apply { putString("data", Gson().toJson(it)); putLong("ruleId", it.id) } })
            })
    }
}
