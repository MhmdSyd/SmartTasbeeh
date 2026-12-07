package com.smarttasbeeh.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttasbeeh.ui.MainViewModel
import com.smarttasbeeh.ui.components.ar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(vm: MainViewModel) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val details by vm.sessionDhikr.collectAsStateWithLifecycle()
    val locale = Locale("ar", "EG")
    val day = SimpleDateFormat("EEEE d MMMM yyyy", locale)
    val time = SimpleDateFormat("h:mm a", locale)
    val byDay = sessions.groupBy { day.format(Date(it.startedAt)) }
    val bySession = details.groupBy { it.sessionId }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("السجل", style = MaterialTheme.typography.headlineSmall) }
        if (sessions.isEmpty()) item { Text("لا توجد جلسات بعد") }
        byDay.forEach { (date, list) ->
            item { Text("$date — ${list.sumOf { it.total }.ar()} ذكراً", style = MaterialTheme.typography.titleMedium) }
            items(list, key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        val seconds = s.durationMs / 1000
                        Text("${time.format(Date(s.startedAt))} · المدة ${(seconds / 60).ar()} د ${(seconds % 60).ar()} ث")
                        Text("الإجمالي: ${s.total.ar()}")
                        bySession[s.id].orEmpty().forEach { Text("${it.phrase}: ${it.count.ar()}") }
                    }
                }
            }
        }
    }
}
