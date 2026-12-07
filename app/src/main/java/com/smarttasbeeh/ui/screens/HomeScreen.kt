package com.smarttasbeeh.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttasbeeh.R
import com.smarttasbeeh.ui.MainViewModel
import com.smarttasbeeh.ui.components.DhikrCard
import com.smarttasbeeh.ui.components.ar

@Composable
fun HomeScreen(vm: MainViewModel, onStart: () -> Unit, onStop: () -> Unit) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val state by vm.listening.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val review by vm.review.collectAsStateWithLifecycle()
    val heard by vm.heard.collectAsStateWithLifecycle()
    val names = rows.associate { it.id to it.phrase }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("التسبيح الذكي", style = MaterialTheme.typography.headlineMedium)
                Text(rows.sumOf { it.count }.ar(), style = MaterialTheme.typography.displayLarge)
                Text("إجمالي الأذكار")
                Spacer(Modifier.height(8.dp))
                Button(onClick = if (state.listening) onStop else onStart, modifier = Modifier.height(56.dp)) {
                    Icon(painterResource(R.drawable.ic_mic), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.listening) "إيقاف الاستماع" else "بدء الاستماع")
                }
                Text(
                    when {
                        state.speaking -> "● أسمعك"
                        state.listening -> "○ في انتظار الذكر"
                        else -> "الاستماع متوقف"
                    }
                )
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (state.listening && heard.isNotBlank()) Text("سمعت: $heard", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (recent.isNotEmpty()) item {
            Text("آخر ما تم التعرف عليه", style = MaterialTheme.typography.titleMedium)
            recent.take(5).forEach {
                Text("${names[it.dhikrId].orEmpty()} — الثقة ${(it.confidence * 100).toInt().ar()}٪")
            }
        }
        if (review.isNotEmpty()) item {
            Text("تحتاج مراجعة (لم تُحسب)", style = MaterialTheme.typography.titleMedium)
            review.take(5).forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(names[e.dhikrId].orEmpty(), Modifier.weight(1f))
                    TextButton(onClick = { vm.resolve(e, true) }) { Text("احسبها") }
                    TextButton(onClick = { vm.resolve(e, false) }) { Text("تجاهل") }
                }
            }
        }
        items(rows.filter { it.enabled }, key = { it.id }) { row ->
            DhikrCard(row, { vm.adjust(row.id, 1) }, { vm.adjust(row.id, -1) }, { vm.reset(row.id) })
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
