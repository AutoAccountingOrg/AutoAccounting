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

package net.ankio.auto.ui.screen.tag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.settings.ThemeSectionHeader

object TagTags {
    const val ADD = "tag_add"
    const val RESTORE = "tag_restore"
    fun chip(id: Long) = "tag_chip_$id"
    fun delete(id: Long) = "tag_delete_$id"
}

@Composable
fun TagScreen(viewModel: TagViewModel, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val colors = AnkioTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_tag), onBack, actions = {
            ThemeIconButton(onClick = viewModel::requestRestore, modifier = Modifier.testTag(TagTags.RESTORE)) {
                ThemeIcon(R.drawable.ic_restore, stringResource(R.string.restore_default_tags), tint = colors.onSurface)
            }
        }) {
            if (viewModel.loaded && viewModel.groups.isEmpty()) EmptyHint()
            else LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                items(viewModel.groups, key = { it.first }) { (group, tags) ->
                    ThemeSectionHeader(group)
                    FlowRow(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tags.forEach { t ->
                            TagChip(
                                t.name,
                                modifier = Modifier.testTag(TagTags.chip(t.id)),
                                onClick = { onEdit(t.id) },
                                onClose = { viewModel.requestDelete(t) },
                                closeModifier = Modifier.testTag(TagTags.delete(t.id)),
                            )
                        }
                    }
                }
            }
        }
        ThemeFloatingActionButton(onClick = { onEdit(0) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(TagTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = colors.onPrimaryContainer)
        }
    }
    viewModel.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_tag), stringResource(R.string.delete_tag_message, it.name),
            viewModel::confirmDelete, viewModel::cancelDelete)
    }
    if (viewModel.confirmRestore) {
        ConfirmSheet(stringResource(R.string.restore_default_tags_title), stringResource(R.string.restore_default_tags_message),
            viewModel::restoreDefaults, viewModel::cancelRestore)
    }
}
