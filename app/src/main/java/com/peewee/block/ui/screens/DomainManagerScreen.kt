package com.peewee.block.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.peewee.block.database.DomainEntity
import com.peewee.block.database.DomainListTypes
import com.peewee.block.ui.DomainFilterQuery
import com.peewee.block.ui.GuardUiState
import com.peewee.block.ui.components.AppCard
import com.peewee.block.ui.components.AppOutlinedButton
import com.peewee.block.ui.components.AppPrimaryButton
import com.peewee.block.ui.components.AppStatusTag
import com.peewee.block.ui.components.AppTopBar
import com.peewee.block.ui.components.TagTone
import com.peewee.block.ui.components.appTextFieldColors
import com.peewee.block.ui.theme.AppRadii
import com.peewee.block.ui.theme.AppSpacing
import com.peewee.block.ui.theme.AppTheme

@Composable
fun DomainManagerScreen(
    state: GuardUiState,
    filter: DomainFilterQuery,
    domains: List<DomainEntity>,
    onFilterChange: (query: String, listType: String?, category: String?, sortBy: String) -> Unit,
    onAddDomain: (String, String, String) -> Unit,
    onEditDomain: (DomainEntity, String, String, String) -> Unit,
    onDeleteDomain: (DomainEntity) -> Unit,
    onReportFalsePositive: (DomainEntity) -> Unit,
    onCheckUrl: (String) -> Unit,
    onSyncDatabase: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    val tokens = AppTheme.tokens
    var showEditor by remember { mutableStateOf(false) }
    var editingDomain by remember { mutableStateOf<DomainEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<DomainEntity?>(null) }
    var urlTestInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = AppSpacing.maxContentWidth)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            item {
                Spacer(Modifier.height(AppSpacing.sm))
                AppTopBar(
                    title = "Domain Manager",
                    subtitle = "Room DB v${state.metadata?.version ?: 1} • ${state.totalDomains} Entries"
                )
            }

            item {
                AppCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Block: ${state.blocklistCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.error
                        )
                        Text(
                            text = "Allow: ${state.allowlistCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.success
                        )
                        Text(
                            text = "Custom: ${state.customCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.warning
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        AppPrimaryButton(
                            text = "Add",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                editingDomain = null
                                showEditor = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("domain_add_button")
                        )
                        AppOutlinedButton(
                            text = "Update",
                            icon = Icons.Rounded.Sync,
                            enabled = !state.isBusy,
                            loading = state.isBusy,
                            onClick = onSyncDatabase,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("domain_sync_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        AppOutlinedButton(
                            text = "Import",
                            icon = Icons.Rounded.Upload,
                            onClick = onImportJson,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("domain_import_button")
                        )
                        AppOutlinedButton(
                            text = "Export",
                            icon = Icons.Rounded.Download,
                            onClick = onExportJson,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("domain_export_button")
                        )
                    }
                }
            }

            // In-app URL Filter Checker (Browser Protection Module)
            item {
                AppCard {
                    Text(
                        text = "Local URL Filter Check",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        OutlinedTextField(
                            value = urlTestInput,
                            onValueChange = { urlTestInput = it },
                            singleLine = true,
                            shape = RoundedCornerShape(AppRadii.field),
                            placeholder = { Text("sub.example.com") },
                            colors = appTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("url_check_input")
                        )
                        Button(
                            onClick = { onCheckUrl(urlTestInput) },
                            shape = RoundedCornerShape(AppRadii.button),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.primary,
                                contentColor = tokens.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = AppSpacing.touchMin)
                                .testTag("url_check_button")
                        ) {
                            Text("जाँचें", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    state.lastUrlCheck?.let { check ->
                        AppStatusTag(
                            text = if (check.isBlocked) "Blocked • ${check.reason}" else "Allowed • ${check.reason}",
                            tone = if (check.isBlocked) TagTone.ERROR else TagTone.SUCCESS
                        )
                    }
                }
            }

            // Search + List Type Filter Chips
            item {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { onFilterChange(it, filter.listType, filter.category, filter.sortBy) },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.field),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Domain या category खोजें...") },
                    colors = appTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("domain_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.primaryContainer,
                        selectedLabelColor = tokens.primary,
                        labelColor = tokens.textSecondary
                    )
                    val types = listOf(
                        null to "All",
                        DomainListTypes.BLOCKLIST to "Blocklist",
                        DomainListTypes.ALLOWLIST to "Allowlist",
                        DomainListTypes.CUSTOM to "Custom"
                    )
                    types.forEach { (value, label) ->
                        FilterChip(
                            selected = filter.listType == value,
                            onClick = { onFilterChange(filter.query, value, filter.category, filter.sortBy) },
                            label = { Text(label) },
                            colors = chipColors,
                            modifier = Modifier.heightIn(min = AppSpacing.touchMin)
                        )
                    }
                    FilterChip(
                        selected = filter.sortBy == "NAME_ASC",
                        onClick = {
                            val next = if (filter.sortBy == "NAME_ASC") "UPDATED_DESC" else "NAME_ASC"
                            onFilterChange(filter.query, filter.listType, filter.category, next)
                        },
                        label = { Text(if (filter.sortBy == "NAME_ASC") "A–Z" else "Recent") },
                        colors = chipColors,
                        modifier = Modifier.heightIn(min = AppSpacing.touchMin)
                    )
                }
            }

            if (domains.isEmpty()) {
                item {
                    AppCard {
                        Text(
                            text = "कोई डोमेन नियम नहीं मिला। 'Add' या 'Update' दबाएँ।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            } else {
                items(domains, key = { it.domainId }) { item ->
                    AppCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.domainName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "${item.category} • ${item.source}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            AppStatusTag(
                                text = item.listType,
                                tone = when (item.listType) {
                                    DomainListTypes.ALLOWLIST -> TagTone.SUCCESS
                                    DomainListTypes.CUSTOM -> TagTone.WARNING
                                    else -> TagTone.ERROR
                                }
                            )
                        }
                        HorizontalDivider(color = tokens.border, thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppStatusTag(
                                text = item.verificationStatus,
                                tone = TagTone.NEUTRAL
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onReportFalsePositive(item) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "False Positive",
                                    tint = tokens.warning,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = {
                                editingDomain = item
                                showEditor = true
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit Domain",
                                    tint = tokens.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { pendingDelete = item }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Domain",
                                    tint = tokens.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(AppSpacing.md)) }
        }
    }

    if (showEditor) {
        DomainEditorDialog(
            existing = editingDomain,
            onDismiss = { showEditor = false },
            onSave = { name, category, listType ->
                val target = editingDomain
                if (target == null) onAddDomain(name, category, listType)
                else onEditDomain(target, name, category, listType)
                showEditor = false
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            containerColor = tokens.surface,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            onDismissRequest = { pendingDelete = null },
            title = { Text("डोमेन हटाएँ?") },
            text = { Text("${target.domainName} को स्थायी रूप से हटाना चाहते हैं?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDomain(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.error,
                        contentColor = tokens.background
                    )
                ) { Text("हटाएँ") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("रद्द करें", color = tokens.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun DomainEditorDialog(
    existing: DomainEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val tokens = AppTheme.tokens
    var domainText by remember { mutableStateOf(existing?.domainName ?: "") }
    var categoryText by remember { mutableStateOf(existing?.category ?: "CUSTOM") }
    var selectedType by remember { mutableStateOf(existing?.listType ?: DomainListTypes.BLOCKLIST) }

    AlertDialog(
        containerColor = tokens.surface,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "नया डोमेन जोड़ें" else "डोमेन एडिट करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                OutlinedTextField(
                    value = domainText,
                    onValueChange = { domainText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.field),
                    label = { Text("Domain (उदा. example.com)") },
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.field),
                    label = { Text("Category") },
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    listOf(
                        DomainListTypes.BLOCKLIST,
                        DomainListTypes.ALLOWLIST,
                        DomainListTypes.CUSTOM
                    ).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type) },
                            modifier = Modifier.heightIn(min = AppSpacing.touchMin)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(domainText, categoryText, selectedType) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.onAccent
                )
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.textSecondary)
            }
        }
    )
}
