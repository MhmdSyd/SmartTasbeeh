package com.smarttasbeeh.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttasbeeh.recognition.ArabicAsrEngine
import com.smarttasbeeh.ui.MainViewModel

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasModel = remember { ArabicAsrEngine.available(context.assets) }
    var sensitivity by remember(s.sensitivity) { mutableFloatStateOf(s.sensitivity) }
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("الإعدادات", style = MaterialTheme.typography.headlineSmall)
        Text("حساسية التعرف")
        Slider(sensitivity, { sensitivity = it }, valueRange = 0.7f..1.5f,
            onValueChangeFinished = { vm.save(s.copy(sensitivity = sensitivity)) })
        Text("إذا فاتتك تكرارات فارفعها، وإذا حُسب ما لم تقله فاخفضها. تُطبَّق عند بدء استماع جديد.",
            style = MaterialTheme.typography.bodySmall)
        Toggle("اهتزاز عند العدّ", s.vibrate, true) { vm.save(s.copy(vibrate = it)) }
        Toggle("عرض النص المسموع (يستهلك بطارية أكثر)", s.asrCheck && hasModel, hasModel) { vm.save(s.copy(asrCheck = it)) }
        OutlinedButton(onClick = { confirm = true }) { Text("تصفير كل العدّادات") }
        Text("يعمل التطبيق دون إنترنت، ولا يحفظ التسجيلات الصوتية.", style = MaterialTheme.typography.bodySmall)
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("تصفير كل العدّادات؟") },
        confirmButton = { TextButton(onClick = { vm.resetAll(); confirm = false }) { Text("تصفير") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}

@Composable
private fun Toggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
