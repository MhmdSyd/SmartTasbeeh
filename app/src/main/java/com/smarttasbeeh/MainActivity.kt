package com.smarttasbeeh

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smarttasbeeh.service.AudioRecognitionService
import com.smarttasbeeh.ui.MainViewModel
import com.smarttasbeeh.ui.screens.*
import com.smarttasbeeh.ui.theme.TasbeehTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TasbeehTheme { Root() } }
    }
}

@Composable
private fun Root(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    var explain by remember { mutableStateOf(false) }

    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (granted()) pending?.invoke()
        pending = null
    }
    val withMic: (() -> Unit) -> Unit = { action ->
        if (granted()) action() else { pending = action; explain = true }
    }

    Scaffold(bottomBar = {
        NavigationBar {
            listOf("الرئيسية", "الأذكار", "السجل", "الإعدادات").forEachIndexed { i, name ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = {}, label = { Text(name) })
            }
        }
    }) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> HomeScreen(vm,
                    onStart = { withMic { AudioRecognitionService.start(context) } },
                    onStop = { AudioRecognitionService.stop(context) })
                1 -> ManageScreen(vm, withMic)
                2 -> HistoryScreen(vm)
                else -> SettingsScreen(vm)
            }
        }
    }

    if (explain) AlertDialog(
        onDismissRequest = { explain = false; pending = null },
        title = { Text("إذن الميكروفون") },
        text = { Text("يحتاج التطبيق الميكروفون للتعرف على أذكارك وعدّها. تتم المعالجة على هاتفك، ولا يُحفظ الصوت ولا يُرسل.") },
        confirmButton = {
            TextButton(onClick = {
                explain = false
                val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
                launcher.launch(permissions.toTypedArray())
            }) { Text("متابعة") }
        },
        dismissButton = { TextButton(onClick = { explain = false; pending = null }) { Text("ليس الآن") } }
    )
}
