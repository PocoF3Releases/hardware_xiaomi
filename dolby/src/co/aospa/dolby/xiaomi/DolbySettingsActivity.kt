/* SPDX-License-Identifier: Apache-2.0 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package co.aospa.dolby.xiaomi

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.windowsizeclass.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import co.aospa.dolby.xiaomi.geq.ui.EqualizerScreen
import co.aospa.dolby.xiaomi.geq.ui.EqualizerViewModel
import co.aospa.dolby.xiaomi.profiles.ProfileManager
import co.aospa.dolby.xiaomi.ui.*
import co.aospa.dolby.xiaomi.ui.DolbyStatusDialog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

class DolbySettingsActivity : ComponentActivity() {
    private val equalizer: EqualizerViewModel by viewModels { EqualizerViewModel.Factory }
    private var page by mutableStateOf(DolbyPage.MAIN)

    internal fun showPage(value: DolbyPage) {
        page = value
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        page =
            DolbyPage.entries.firstOrNull { it.name == intent.getStringExtra("page") }
                ?: DolbyPage.MAIN
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("page", page.name)
        super.onSaveInstanceState(outState)
    }

    private val controller by lazy { DolbyController.getInstance(this) }

    override fun onResume() {
        super.onResume()
        controller.requestRefresh()
    }

    @OptIn(
        ExperimentalMaterial3Api::class,
        ExperimentalMaterial3ExpressiveApi::class,
        ExperimentalMaterial3WindowSizeClassApi::class,
    )
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        page =
            DolbyPage.entries.firstOrNull {
                it.name == (savedInstanceState?.getString("page") ?: intent.getStringExtra("page"))
            } ?: DolbyPage.MAIN
        setContent {
            DolbyTheme {
                val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }
                val windowSize = calculateWindowSizeClass(this@DolbySettingsActivity)
                val expanded = windowSize.widthSizeClass != WindowWidthSizeClass.Compact
                val scope = rememberCoroutineScope()
                var details by remember { mutableStateOf(false) }
                var reset by remember { mutableStateOf<Boolean?>(null) }
                var failure by remember { mutableStateOf(false) }
                val pages = remember { SeekableTransitionState(page) }
                var gesture by remember { mutableStateOf(false) }
                LaunchedEffect(page) {
                    pages.animateTo(page)
                    gesture = false
                }
                PredictiveBackHandler(enabled = page != DolbyPage.MAIN) { progress ->
                    gesture = true
                    try {
                        progress.collect { pages.seekTo(it.progress, DolbyPage.MAIN) }
                        page = DolbyPage.MAIN
                    } catch (cancelled: CancellationException) {
                        scope.launch {
                            pages.animateTo(page)
                            gesture = false
                        }
                        throw cancelled
                    }
                }
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = {
                                when (page) {
                                    DolbyPage.MAIN -> Unit
                                    DolbyPage.EQUALIZER ->
                                        Text(
                                            stringResource(R.string.dolby_preset),
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    DolbyPage.SETTINGS ->
                                        Text(
                                            stringResource(R.string.dolby_nav_settings),
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                }
                            },
                            navigationIcon = {
                                FilledTonalIconButton(
                                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                                    shapes = IconButtonDefaults.shapes(RoundedCornerShape(20.dp)),
                                    colors =
                                        IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor =
                                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor =
                                                MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    onClick = {
                                        if (page == DolbyPage.MAIN) finish()
                                        else page = DolbyPage.MAIN
                                    },
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        stringResource(R.string.dolby_navigate_back),
                                    )
                                }
                            },
                            actions = {
                                if (page == DolbyPage.MAIN) {
                                    var menu by remember { mutableStateOf(false) }
                                    IconButton(
                                        shapes = IconButtonDefaults.shapes(),
                                        onClick = { menu = true },
                                    ) {
                                        Icon(Icons.Default.MoreVert, overflowLabel())
                                    }
                                    DropdownMenu(
                                        expanded = menu,
                                        onDismissRequest = { menu = false },
                                        shape = RoundedCornerShape(20.dp),
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        fun choose(action: () -> Unit): () -> Unit = {
                                            menu = false
                                            action()
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.dolby_status_title))
                                            },
                                            onClick = choose { details = true },
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.dolby_reset_profile))
                                            },
                                            onClick = choose { reset = false },
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.dolby_reset_all))
                                            },
                                            onClick = choose { reset = true },
                                        )
                                    }
                                }
                            },
                            expandedHeight =
                                maxOf(64.dp, (56 * LocalDensity.current.fontScale + 8).dp),
                            colors =
                                TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                ),
                        )
                    },
                    bottomBar = { if (!expanded) DolbyNavigation(this@DolbySettingsActivity, page) },
                ) { padding ->
                    val motion = MaterialTheme.motionScheme
                    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                        Row(Modifier.fillMaxSize()) {
                            if (expanded) DolbyRail(this@DolbySettingsActivity, page)
                            rememberTransition(pages, "page").AnimatedContent(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                transitionSpec = {
                                    // Move the way the navigation pill moves.
                                    val towards =
                                        if (targetState.ordinal > initialState.ordinal)
                                            SlideDirection.Start
                                        else SlideDirection.End
                                    if (gesture) {
                                        // Under a finger the pages move evenly, and one is gone
                                        // before the other appears.
                                        val place = tween<IntOffset>(300, easing = LinearEasing)
                                        (slideIntoContainer(towards, place) { it / 8 } +
                                            fadeIn(tween(200, 100, LinearEasing))) togetherWith
                                            (slideOutOfContainer(towards, place) { it / 8 } +
                                                fadeOut(tween(100, easing = LinearEasing)))
                                    } else {
                                        val place = motion.defaultSpatialSpec<IntOffset>()
                                        (slideIntoContainer(towards, place) { it / 8 } +
                                            fadeIn(motion.defaultEffectsSpec())) togetherWith
                                            (slideOutOfContainer(towards, place) { it / 8 } +
                                                fadeOut(motion.fastEffectsSpec()))
                                    }
                                },
                            ) { destination ->
                                when (destination) {
                                    DolbyPage.MAIN -> MainScreen(controller, Modifier)
                                    DolbyPage.EQUALIZER ->
                                        EqualizerScreen(equalizer, expanded = expanded)
                                    DolbyPage.SETTINGS ->
                                        ProfileManager(controller, Modifier) {
                                            page = DolbyPage.MAIN
                                        }
                                }
                            }
                        }
                    }
                }
                if (details) DolbyStatusDialog(controller) { details = false }
                reset?.let { all ->
                    BackdropBlur()
                    DolbyDialog(
                        onDismissRequest = { reset = null },
                        title = {
                            Text(
                                stringResource(
                                    if (all) R.string.dolby_reset_all
                                    else R.string.dolby_reset_profile
                                )
                            )
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (all) R.string.dolby_reset_all_message
                                    else R.string.dolby_reset_profile_message
                                )
                            )
                        },
                        confirmButton = {
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    scope.launch {
                                        try {
                                            if (all) controller.resetAllProfiles()
                                            else controller.resetProfileSpecificSettings()
                                        } catch (_: RuntimeException) {
                                            failure = true
                                        }
                                        reset = null
                                    }
                                }
                            ) {
                                Text(stringResource(android.R.string.ok))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { reset = null },
                            ) {
                                Text(stringResource(android.R.string.cancel))
                            }
                        },
                    )
                }
                if (failure) {
                    BackdropBlur()
                    DolbyDialog(
                        onDismissRequest = { failure = false },
                        text = { Text(stringResource(R.string.dolby_setting_failed)) },
                        confirmButton = {
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { failure = false },
                            ) {
                                Text(stringResource(android.R.string.ok))
                            }
                        },
                    )
                }
            }
        }
    }

    private fun overflowLabel(): String? {
        val id = resources.getIdentifier("action_menu_overflow_description", "string", "android")
        return if (id != 0) getString(id) else null
    }
}
