package com.musicconvert.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.musicconvert.MusicConvertApp
import com.musicconvert.ui.about.AboutScreen
import com.musicconvert.ui.convert.ConvertScreen
import com.musicconvert.ui.formats.FormatsScreen
import com.musicconvert.ui.history.HistoryScreen
import com.musicconvert.ui.player.MiniPlayer
import com.musicconvert.ui.settings.SettingsScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("转换", Icons.Default.PlayArrow),
    Tab("历史", Icons.Default.DateRange),
    Tab("设置", Icons.Default.Settings),
    Tab("关于", Icons.Default.Info),
)

@Composable
fun AppRoot(updates: UpdateUiState, version: String) {
    val context = LocalContext.current
    val player = remember { (context.applicationContext as MusicConvertApp).container.player }

    var formatsOpen by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { TABS.size })
    val mainState = rememberSaveableStateHolder()

    if (formatsOpen) {
        BackHandler { formatsOpen = false }
        FormatsScreen(onBack = { formatsOpen = false })
        return
    }

    val scope = rememberCoroutineScope()
    var navigationJob by remember { mutableStateOf<Job?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val requestNotification: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    mainState.SaveableStateProvider("main") {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    MiniPlayer()
                    NavigationBar {
                        TABS.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = pagerState.currentPage == index,
                                onClick = {
                                    navigationJob?.cancel()
                                    navigationJob = scope.launch {
                                        pagerState.animateScrollToPage(
                                            index,
                                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                                        )
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            // 只预加载相邻页，避免每次滑动都测量全部页面，首屏也不创建整个设置页。
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                beyondViewportPageCount = 1,
                key = { it },
            ) { page ->
                when (page) {
                    0 -> ConvertScreen(
                        onRequestNotificationPermission = requestNotification,
                        onOpenFormats = { formatsOpen = true },
                    )

                    1 -> HistoryScreen(onPlay = { uri, title -> player.play(uri, title) })
                    2 -> SettingsScreen()
                    else -> AboutScreen(updates, version)
                }
            }
        }
    }
}
