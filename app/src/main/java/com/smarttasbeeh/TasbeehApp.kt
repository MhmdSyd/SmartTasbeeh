package com.smarttasbeeh

import android.app.Application
import com.smarttasbeeh.data.TasbeehRepository
import kotlinx.coroutines.*

class TasbeehApp : Application() {
    val repository by lazy { TasbeehRepository(this) }
    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch { repository.seed() }
    }
}
