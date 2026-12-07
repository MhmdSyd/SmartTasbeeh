package com.smarttasbeeh.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smarttasbeeh.data.DhikrRow

/** أرقام عربية مشرقية. */
fun Any.ar(): String = toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")

@Composable
fun DhikrCard(row: DhikrRow, onAdd: () -> Unit, onSubtract: () -> Unit, onReset: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(row.phrase, style = MaterialTheme.typography.titleLarge)
            Text(row.count.ar(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            row.target?.takeIf { it > 0 }?.let { target ->
                LinearProgressIndicator(progress = { (row.count.toFloat() / target).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth())
                Text("الهدف: ${target.ar()}", style = MaterialTheme.typography.labelMedium)
            }
            if (row.samples == 0) Text("لا توجد عينة صوتية بعد", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSubtract) { Text("−") }
                TextButton(onClick = onReset) { Text("تصفير") }
                OutlinedButton(onClick = onAdd) { Text("+") }
            }
        }
    }
}
