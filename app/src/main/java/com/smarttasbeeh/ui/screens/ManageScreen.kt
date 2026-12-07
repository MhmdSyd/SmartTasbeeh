package com.smarttasbeeh.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttasbeeh.data.DhikrRow
import com.smarttasbeeh.ui.MainViewModel
import com.smarttasbeeh.ui.components.ar

@Composable
fun ManageScreen(vm: MainViewModel, withMic: (() -> Unit) -> Unit) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val enrollment by vm.enrollment.collectAsStateWithLifecycle()
    val state by vm.listening.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<DhikrRow?>(null) }
    var adding by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("إدارة الأذكار", style = MaterialTheme.typography.headlineSmall)
            Text("سجّل ٣ عينات لكل ذكر تريد عدّه: مرة ببطء، ومرة بسرعتك المعتادة، ومرة بسرعة.")
            if (enrollment.message.isNotEmpty()) Text(enrollment.message, color = MaterialTheme.colorScheme.primary)
            if (state.listening) Text("أوقف الاستماع لتسجيل العينات")
            Button(onClick = { adding = true }) { Text("إضافة ذكر") }
        }
        items(rows, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(row.phrase, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(checked = row.enabled, onCheckedChange = { vm.saveDhikr(row.id, row.phrase, row.target, it) })
                    }
                    Text("العينات الصوتية: ${row.samples.ar()}")
                    Row {
                        TextButton(
                            onClick = { withMic { vm.enroll(row.id) } },
                            enabled = enrollment.dhikrId == null && !state.listening
                        ) { Text(if (enrollment.dhikrId == row.id) "يسجل…" else "سجّل عينة") }
                        TextButton(onClick = { vm.clearSamples(row.id) }, enabled = row.samples > 0) { Text("حذف العينات") }
                        TextButton(onClick = { editing = row }) { Text("تعديل") }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        val row = editing
        var phrase by remember(row) { mutableStateOf(row?.phrase.orEmpty()) }
        var target by remember(row) { mutableStateOf(row?.target?.toString().orEmpty()) }
        val close = { adding = false; editing = null }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(if (row == null) "إضافة ذكر" else "تعديل الذكر") },
            text = {
                Column {
                    OutlinedTextField(phrase, { phrase = it }, label = { Text("نص الذكر") })
                    OutlinedTextField(
                        target, { v -> target = v.filter { it.isDigit() }.take(6) }, label = { Text("الهدف (اختياري)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (row != null) TextButton(onClick = { vm.delete(row.id); close() }) {
                        Text("حذف الذكر", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = phrase.isNotBlank(), onClick = {
                    vm.saveDhikr(row?.id, phrase.trim(), target.toIntOrNull(), row?.enabled ?: true); close()
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = close) { Text("إلغاء") } }
        )
    }
}
