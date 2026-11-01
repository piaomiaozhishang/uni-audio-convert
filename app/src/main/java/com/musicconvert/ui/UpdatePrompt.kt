package com.musicconvert.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.musicconvert.util.UpdateChecker
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/** 自动检查尊重当前版本的 12 小时忽略期限，手动检查仍可查看更新。 */
class UpdateUiState(
    private val readIgnored: () -> Pair<String, Long> = { "" to 0L },
    private val writeIgnored: (String, Long) -> Unit = { _, _ -> },
    private val now: () -> Long = System::currentTimeMillis,
    private val checker: suspend (String) -> UpdateChecker.Result = { UpdateChecker.check(it) },
) {
    var checking by mutableStateOf(false)
        private set
    var status by mutableStateOf("")
        private set
    var available by mutableStateOf<UpdateChecker.Result.Newer?>(null)
        private set

    var downloadUrl by mutableStateOf(UpdateChecker.DOWNLOAD_URL)
        private set

    fun dismiss() { available = null }

    fun ignore() {
        val update = available ?: return
        if (update.forceUpdate) return
        writeIgnored("${update.versionCode}:${update.version}", now())
        dismiss()
    }

    suspend fun check(current: String, manual: Boolean = false) {
        if (checking) return
        checking = true
        if (manual) status = "正在检查…"
        try {
            when (val result = checker(current)) {
                is UpdateChecker.Result.Newer -> {
                    val (ignoredVersion, ignoredAt) = readIgnored()
                    val age = now() - ignoredAt
                    val ignored = ignoredVersion == "${result.versionCode}:${result.version}" &&
                        age >= 0 && age < 12 * 60 * 60 * 1000L
                    available = if (!manual && !result.forceUpdate && ignored) null else result
                    downloadUrl = result.url
                    status = "发现 ${result.version}"
                }
                is UpdateChecker.Result.Latest -> {
                    downloadUrl = result.url
                    available = null
                    if (manual) status = "已是最新版本"
                }
                is UpdateChecker.Result.Failed -> if (manual) status = result.message
            }
        } finally { checking = false }
    }
}

@Composable
fun UpdatePrompt(state: UpdateUiState, version: String) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    LaunchedEffect(lifecycle, state, version) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                // 先呈现主页，返回前台/重启重新检查；忽略当前版本后 12 小时内不自动弹窗。
                delay(1000)
                state.check(version)
                awaitCancellation()
            } finally { state.dismiss() }
        }
    }
    state.available?.let { update ->
        AlertDialog(
            onDismissRequest = { if (!update.forceUpdate) state.ignore() },
            title = { Text(update.title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("新版本 ${update.version}", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(12.dp))
                    Text(update.announcement)
                }
            },
            dismissButton = { if (!update.forceUpdate) TextButton(onClick = state::ignore) { Text("忽略 12 小时") } },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.url)))
                    }.onSuccess { if (!update.forceUpdate) state.dismiss() }.onFailure {
                        Toast.makeText(context, "没有可用的浏览器或网盘应用", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("去下载") }
            },
        )
    }
}
