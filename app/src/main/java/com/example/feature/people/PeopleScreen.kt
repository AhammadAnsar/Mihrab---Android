package com.example.feature.people

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.PersonEntity
import com.example.core.designsystem.*
import com.example.core.model.MoneyMath
import com.example.core.model.Permission
import com.example.core.model.PersonRoleTag
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

@Composable
fun PeopleScreen(
    vm: MihrabViewModel,
    onCollectContributionFor: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val actor = session ?: return
    val canManage = actor.has(Permission.MANAGE_PEOPLE)
    val canFinance = actor.has(Permission.VIEW_FINANCE_DETAIL)

    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingPerson by remember { mutableStateOf<PersonEntity?>(null) }
    var selectedDetailPerson by remember { mutableStateOf<PersonEntity?>(null) }

    val filtered = remember(persons, search, roleFilter) {
        persons.filter { p ->
            val matchQ = search.isBlank() ||
                p.nameBn.contains(search, ignoreCase = true) ||
                p.nameEn.contains(search, ignoreCase = true) ||
                p.phone.contains(search, ignoreCase = true) ||
                p.area.contains(search, ignoreCase = true)
            val matchR = roleFilter.isBlank() || p.rolesCsv.split(",").contains(roleFilter)
            matchQ && matchR
        }
    }

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("people_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("সদস্য ও ব্যক্তি তালিকা", "Members & Directory", "دليل الأعضاء"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (canManage) {
                        FilledTonalButton(
                            onClick = { editingPerson = null; showAddEditDialog = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("add_person_button")
                        ) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("যুক্ত করুন", "Add"))
                        }
                    }
                }
            }

            item(key = "search_filters") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(tr("নাম, মোবাইল বা মহল্লা খুঁজুন...", "Search name, phone, or area...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "" to tr("সবাই", "All"),
                        PersonRoleTag.MEMBER to tr("চাঁদা সদস্য", "Member"),
                        PersonRoleTag.DONOR to tr("দাতা", "Donor"),
                        PersonRoleTag.COMMITTEE to tr("কমিটি", "Committee"),
                        PersonRoleTag.STAFF to tr("জনবল", "Staff"),
                        PersonRoleTag.VOLUNTEER to tr("স্বেচ্ছাসেবক", "Volunteer")
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = roleFilter == code,
                            onClick = { roleFilter = code },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = tr("কোনো সদস্য পাওয়া যায়নি", "No people in directory"),
                        subtitle = tr("দাতা, মাসিক চাঁদা সদস্য, কমিটি ও জনবল একই ডিরেক্টরিতে সংরক্ষণ করুন।", "Manage donors, monthly contributors, committee, and staff in one directory."),
                        actionLabel = if (canManage) tr("প্রথম ব্যক্তি যুক্ত করুন", "Add First Person") else null,
                        onAction = if (canManage) { { editingPerson = null; showAddEditDialog = true } } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { person ->
                    SanctuaryCard(onClick = { selectedDetailPerson = person }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = person.nameBn.take(1),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                val sub = listOf(person.phone, person.area).filter { it.isNotBlank() }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                }
                                if (person.rolesCsv.isNotBlank()) {
                                    Text(person.rolesCsv.replace(",", " • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = semantics.mutedText)
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        PersonEditorDialog(
            existing = editingPerson,
            onDismiss = { showAddEditDialog = false },
            onSave = { nameBn, nameEn, phone, area, roles, notes ->
                vm.savePerson(editingPerson?.id, nameBn, nameEn, phone, area, roles, notes) {
                    showAddEditDialog = false
                }
            }
        )
    }

    selectedDetailPerson?.let { person ->
        val personObs by remember(person.id) { vm.getPersonObligations(person.id) }.collectAsStateWithLifecycle(emptyList())
        val personEntries by remember(person.id) { vm.getPersonEntries(person.id) }.collectAsStateWithLifecycle(emptyList())
        val currency = mosque?.currencyCode ?: "BDT"

        AlertDialog(
            onDismissRequest = { selectedDetailPerson = null },
            title = { Text(person.nameBn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (person.phone.isNotBlank()) Text("${tr("মোবাইল", "Phone")}: ${person.phone}")
                    if (person.area.isNotBlank()) Text("${tr("মহল্লা/ঠিকানা", "Area")}: ${person.area}")
                    if (person.rolesCsv.isNotBlank()) Text("${tr("ভূমিকা", "Roles")}: ${person.rolesCsv}")
                    if (canFinance) {
                        HorizontalDivider(color = semantics.hairline)
                        val totalDue = personObs.sumOf { it.remainingMinor }
                        Text(
                            tr("মোট বকেয়া চাঁদা: ", "Open Contribution Dues: ") + MoneyMath.formatMoney(totalDue, currency, lang, useBn),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (totalDue > 0L) semantics.warning else semantics.income
                        )
                        Text(
                            tr("মোট সংরক্ষিত রসিদ: ", "Recorded Receipts: ") + MoneyMath.formatDigits(personEntries.size.toString(), lang, useBn),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (actor.has(Permission.MANAGE_CONTRIBUTIONS)) {
                        Button(onClick = {
                            val pid = person.id
                            selectedDetailPerson = null
                            onCollectContributionFor(pid)
                        }) { Text(tr("চাঁদা আদায়", "Collect")) }
                    }
                    if (canManage) {
                        OutlinedButton(onClick = {
                            editingPerson = person
                            selectedDetailPerson = null
                            showAddEditDialog = true
                        }) { Text(tr("সম্পাদনা", "Edit")) }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDetailPerson = null }) { Text(tr("বন্ধ", "Close")) }
            }
        )
    }
}

@Composable
private fun PersonEditorDialog(
    existing: PersonEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Set<String>, String) -> Unit
) {
    var nameBn by remember { mutableStateOf(existing?.nameBn ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var area by remember { mutableStateOf(existing?.area ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    val selectedRoles = remember {
        mutableStateListOf<String>().apply {
            val init = existing?.rolesCsv?.split(",")?.filter { it.isNotBlank() }.orEmpty()
            if (init.isEmpty()) add(PersonRoleTag.MEMBER) else addAll(init)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) tr("নতুন ব্যক্তি যুক্ত করুন", "Add Person") else tr("তথ্য সম্পাদনা", "Edit Person")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(tr("নাম (বাংলায়) *", "Name *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("person_name_input"))
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(tr("ইংরেজি নাম (ঐচ্ছিক)", "English Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("মোবাইল নম্বর (ঐচ্ছিক)", "Phone (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(tr("মহল্লা / পাড়া", "Locality / Area")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(tr("ভূমিকা নির্বাচন:", "Roles:"), style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PersonRoleTag.MEMBER to tr("চাঁদা সদস্য", "Member"),
                        PersonRoleTag.DONOR to tr("দাতা", "Donor"),
                        PersonRoleTag.COMMITTEE to tr("কমিটি", "Committee"),
                        PersonRoleTag.STAFF to tr("জনবল", "Staff"),
                        PersonRoleTag.VOLUNTEER to tr("স্বেচ্ছাসেবক", "Volunteer")
                    ).forEach { (code, label) ->
                        val has = selectedRoles.contains(code)
                        FilterChip(
                            selected = has,
                            onClick = { if (has) selectedRoles.remove(code) else selectedRoles.add(code) },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr("নোট", "Notes")) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nameBn, nameEn, phone, area, selectedRoles.toSet(), notes) },
                modifier = Modifier.testTag("person_save_button")
            ) { Text(tr("সংরক্ষণ", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel")) } }
    )
}
