/*
 * Copyright 2022, Lawnchair
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package app.thelauncher.ui.preferences.destinations

import app.thelauncher.ui.preferences.components.colorpreference.ColorPreference
import app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.thelauncher.TheLauncherApp
import app.thelauncher.data.iconoverride.IconOverrideRepository
import app.thelauncher.nexuslauncher.OverlayCallbackImpl
import app.thelauncher.preferences.getAdapter
import app.thelauncher.preferences.preferenceManager
import app.thelauncher.preferences2.preferenceManager2
import app.thelauncher.theme.color.ColorMode
import app.thelauncher.ui.preferences.LocalIsExpandedScreen
import app.thelauncher.ui.preferences.components.FeedPreference
import app.thelauncher.ui.preferences.components.GestureHandlerPreference
import app.thelauncher.ui.preferences.components.HomeLayoutSettings
import app.thelauncher.ui.preferences.components.NavigationActionPreference
import app.thelauncher.ui.preferences.components.controls.ClickablePreference
import app.thelauncher.ui.preferences.components.controls.ListPreference
import app.thelauncher.ui.preferences.components.controls.SliderPreference
import app.thelauncher.ui.preferences.components.controls.SwitchPreference
import app.thelauncher.ui.preferences.components.layout.ExpandAndShrink
import app.thelauncher.ui.preferences.components.layout.PreferenceGroup
import app.thelauncher.ui.preferences.components.layout.PreferenceLayout
import app.thelauncher.ui.preferences.navigation.HomeScreenGrid
import app.thelauncher.util.collectAsStateBlocking
import com.android.launcher3.LauncherAppState
import com.android.launcher3.LauncherSettings
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.android.launcher3.celllayout.CellPosMapper
import kotlinx.coroutines.launch

object HomeScreenRoutes {
    const val GRID = "grid"
    const val POPUP_EDITOR = "popup_editor"
}

/**
 * Shows home-screen settings and exposes tilt-to-page only when a motion sensor is available.
 */
@Composable
fun HomeScreenPreferences(
    modifier: Modifier = Modifier,
) {
    val prefs = preferenceManager()
    val prefs2 = preferenceManager2()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hasMotionSensor = remember {
        context.getSystemService(SensorManager::class.java)
            ?.let { manager ->
                manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null ||
                    manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
            } == true
    }
    val panToMoveEnabledAdapter = prefs.panToMoveEnabled.getAdapter()
    val panToMoveSensitivityAdapter = prefs.panToMoveSensitivity.getAdapter()
    PreferenceLayout(
        label = stringResource(id = R.string.home_screen_label),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
    ) {
        val lockHomeScreenAdapter = prefs2.lockHomeScreen.getAdapter()
        val showDeckLayout = prefs2.showDeckLayout.getAdapter().state.value

        if (showDeckLayout) {
            HomeLayoutSettings()
        }

        PreferenceGroup(heading = stringResource(id = R.string.general_label)) {
            val addIconToHomeAdapter = prefs.addIconToHome.getAdapter()
            val isDeckLayoutAdapter = prefs2.deckLayout.getAdapter()
            ExpandAndShrink(visible = !isDeckLayoutAdapter.state.value) {
                SwitchPreference(
                    checked = (!lockHomeScreenAdapter.state.value && addIconToHomeAdapter.state.value) || isDeckLayoutAdapter.state.value,
                    onCheckedChange = addIconToHomeAdapter::onChange,
                    label = stringResource(id = R.string.auto_add_shortcuts_label),
                    description = if (lockHomeScreenAdapter.state.value) stringResource(id = R.string.home_screen_locked) else null,
                    enabled = lockHomeScreenAdapter.state.value.not(),
                )
            }
            GestureHandlerPreference(
                adapter = prefs2.doubleTapGestureHandler.getAdapter(),
                label = stringResource(id = R.string.gesture_double_tap),
            )
            SwitchPreference(
                prefs.infiniteScrolling.getAdapter(),
                label = stringResource(id = R.string.infinite_scrolling_label),
                description = stringResource(id = R.string.infinite_scrolling_description),
            )
            // Tilt to swipe was in a group without a heading, which the category menus never
            // showed; it now sits here, under Advanced.
            if (hasMotionSensor) {
                app.thelauncher.ui.preferences.components.layout.AdvancedSection {
                    SwitchPreference(
                        adapter = panToMoveEnabledAdapter,
                        label = stringResource(id = R.string.pan_to_move_icon_label),
                        description = stringResource(id = R.string.pan_to_move_icon_description),
                    )
                    ExpandAndShrink(visible = panToMoveEnabledAdapter.state.value) {
                        SliderPreference(
                            adapter = panToMoveSensitivityAdapter,
                            label = stringResource(id = R.string.pan_to_move_sensitivity_label),
                            valueRange = 0f..1f,
                            step = 0.05f,
                            showAsPercentage = true,
                        )
                    }
                }
            }
        }
        PreferenceGroup(heading = stringResource(id = R.string.page_indicator_label)) {
            SwitchPreference(
                adapter = prefs2.pageIndicatorHidden.getAdapter(),
                label = stringResource(id = R.string.page_indicator_hide),
                description = stringResource(id = R.string.page_indicator_hide_desc),
            )
            SwitchPreference(
                adapter = prefs2.dockPageIndicatorHidden.getAdapter(),
                label = stringResource(id = R.string.dock_page_indicator_hide),
                description = stringResource(id = R.string.dock_page_indicator_hide_desc),
            )
            SwitchPreference(
                adapter = prefs2.pageIndicatorLine.getAdapter(),
                label = stringResource(id = R.string.page_indicator_line),
                description = stringResource(id = R.string.page_indicator_line_desc),
            )
            SwitchPreference(
                adapter = prefs2.fadeOnSwipe.getAdapter(),
                label = stringResource(id = R.string.fade_on_swipe),
                description = stringResource(id = R.string.fade_on_swipe_desc),
            )
        }
        PreferenceGroup(heading = stringResource(id = R.string.home_screen_actions)) {
            ClickablePreference(
                label = stringResource(id = R.string.remove_all_views_from_home_screen),
                confirmationText = stringResource(id = R.string.remove_all_views_from_home_screen_desc),
                onClick = {
                    scope.launch {
                        clearAllViewsFromHomeScreen(context, LauncherSettings.Favorites.CONTAINER_DESKTOP)
                    }
                },
            )
        }
        val feedContext = LocalContext.current
        val feedAvailable = OverlayCallbackImpl.minusOneAvailable(feedContext)
        val enableFeedAdapter = prefs2.enableFeed.getAdapter()
        // A release build reaches the Google feed only through the TheLauncher Feed companion app;
        // checked again on return, in case it was just installed.
        var needsCompanion by androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(app.thelauncher.FeedBridge.getInstance(feedContext).needsCompanionApp())
        }
        var companionOutdated by androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(app.thelauncher.FeedBridge.getInstance(feedContext).companionOutdated())
        }
        var googleRefuses by androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(app.thelauncher.FeedBridge.getInstance(feedContext).googleRefuses())
        }
        androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
            googleRefuses = app.thelauncher.FeedBridge.getInstance(feedContext).googleRefuses()
            needsCompanion = app.thelauncher.FeedBridge.getInstance(feedContext).needsCompanionApp()
            companionOutdated = app.thelauncher.FeedBridge.getInstance(feedContext).companionOutdated()
            onPauseOrDispose { }
        }
        PreferenceGroup(heading = stringResource(id = R.string.minus_one)) {
            SwitchPreference(
                adapter = enableFeedAdapter,
                label = stringResource(id = R.string.minus_one_enable),
                description = when {
                    !feedAvailable -> stringResource(id = R.string.minus_one_unavailable)
                    googleRefuses -> stringResource(id = R.string.feed_refused_by_google)
                    needsCompanion && companionOutdated -> stringResource(id = R.string.feed_companion_outdated)
                    needsCompanion -> stringResource(id = R.string.feed_needs_companion)
                    else -> null
                },
                enabled = feedAvailable,
            )
            ExpandAndShrink(visible = feedAvailable && needsCompanion && enableFeedAdapter.state.value) {
                ClickablePreference(
                    label = stringResource(id = if (companionOutdated) R.string.feed_update_companion else R.string.feed_get_companion),
                    subtitle = stringResource(id = R.string.feed_get_companion_desc),
                ) {
                    app.thelauncher.FeedCompanion.install(feedContext)
                }
            }
            ExpandAndShrink(visible = feedAvailable && enableFeedAdapter.state.value) {
                FeedPreference()
            }
            ExpandAndShrink(visible = feedAvailable && enableFeedAdapter.state.value) {
                app.thelauncher.ui.preferences.components.controls.ListPreference(
                    adapter = prefs2.feedTheme.getAdapter(),
                    entries = listOf(
                        app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry("auto") { stringResource(id = R.string.feed_theme_auto) },
                        app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry("light") { stringResource(id = R.string.feed_theme_light) },
                        app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry("dark") { stringResource(id = R.string.feed_theme_dark) },
                    ),
                    label = stringResource(id = R.string.feed_theme),
                )
            }
        }
        // Animations only; the text colour is a colour, under Colors → Home screen.
        PreferenceGroup(heading = stringResource(R.string.style)) {
            ListPreference(
                adapter = prefs2.animationSpeed.getAdapter(),
                entries = listOf(
                    ListPreferenceEntry("slow") { stringResource(R.string.animation_speed_slow) },
                    ListPreferenceEntry("default") { stringResource(R.string.animation_speed_default) },
                    ListPreferenceEntry("fast") { stringResource(R.string.animation_speed_fast) },
                ),
                label = stringResource(id = R.string.animation_speed),
            )
        }
        PreferenceGroup(heading = stringResource(id = R.string.wallpaper)) {
            HomeScreenTextColorPreference()
            val glowAdapter = prefs2.desktopGlow.getAdapter()
            SwitchPreference(
                adapter = glowAdapter,
                label = stringResource(id = R.string.desktop_glow),
                description = stringResource(id = R.string.desktop_glow_desc),
            )
            ExpandAndShrink(visible = glowAdapter.state.value) {
                SliderPreference(
                    label = stringResource(id = R.string.desktop_glow_opacity),
                    adapter = prefs2.desktopGlowOpacity.getAdapter(),
                    step = 0.05f,
                    valueRange = 0.1F..1F,
                    showAsPercentage = true,
                )
            }
            ExpandAndShrink(visible = glowAdapter.state.value) {
                ColorPreference(preference = prefs2.desktopGlowTopColor)
            }
            ExpandAndShrink(visible = glowAdapter.state.value) {
                ColorPreference(preference = prefs2.desktopGlowBottomColor)
            }
            SwitchPreference(
                prefs.wallpaperScrolling.getAdapter(),
                label = stringResource(id = R.string.wallpaper_scrolling_label),
            )
            ExpandAndShrink(visible = Utilities.ATLEAST_R) {
                SwitchPreference(
                    prefs2.wallpaperDepthEffect.getAdapter(),
                    label = stringResource(id = R.string.wallpaper_depth_effect_label),
                    description = stringResource(id = R.string.wallpaper_depth_effect_description),
                )
            }
            SwitchPreference(
                adapter = prefs2.showTopShadow.getAdapter(),
                label = stringResource(id = R.string.show_sys_ui_scrim),
            )
            SwitchPreference(
                adapter = prefs2.systemBarGradient.getAdapter(),
                label = stringResource(id = R.string.system_bar_gradient_label),
                description = stringResource(id = R.string.system_bar_gradient_description),
            )
            SliderPreference(
                label = stringResource(id = R.string.wallpaper_dim_label),
                adapter = prefs2.wallpaperDimAmount.getAdapter(),
                step = 0.05f,
                valueRange = 0F..0.9F,
                showAsPercentage = true,
            )
            SwitchPreference(
                adapter = prefs2.dimWallpaperInDarkTheme.getAdapter(),
                label = stringResource(id = R.string.dim_wallpaper_dark_theme_label),
                description = stringResource(id = R.string.dim_wallpaper_dark_theme_description),
            )
            SwitchPreference(
                adapter = prefs2.desktopTextShadow.getAdapter(),
                label = stringResource(id = R.string.desktop_text_shadow_label),
                description = stringResource(id = R.string.desktop_text_shadow_description),
            )
            SwitchPreference(
                adapter = prefs2.resetPageOnScreenOff.getAdapter(),
                label = stringResource(id = R.string.reset_page_on_screen_off_label),
                description = stringResource(id = R.string.reset_page_on_screen_off_description),
            )
        }
        val columns by prefs.workspaceColumns.getAdapter()
        val rows by prefs.workspaceRows.getAdapter()
        PreferenceGroup(heading = stringResource(id = R.string.layout)) {
            NavigationActionPreference(
                label = stringResource(id = R.string.home_screen_grid),
                destination = HomeScreenGrid,
                subtitle = stringResource(id = R.string.x_by_y, columns, rows),
            )
            SliderPreference(
                label = stringResource(id = R.string.horizontal_padding_label),
                adapter = prefs2.workspacePaddingHorizontalFactor.getAdapter(),
                step = 0.05f,
                valueRange = 0F..2F,
                showAsPercentage = true,
            )
            SliderPreference(
                label = stringResource(id = R.string.vertical_padding_label),
                adapter = prefs2.workspacePaddingVerticalFactor.getAdapter(),
                step = 0.05f,
                valueRange = 0F..2F,
                showAsPercentage = true,
            )
            SwitchPreference(
                adapter = lockHomeScreenAdapter,
                label = stringResource(id = R.string.home_screen_lock),
                description = stringResource(id = R.string.home_screen_lock_description),
            )
        }
        PreferenceGroup(heading = stringResource(id = R.string.popup_menu)) {
            LauncherPopupPreferenceItem()
        }
        val showStatusBarAdapter = prefs2.showStatusBar.getAdapter()
        PreferenceGroup(heading = stringResource(id = R.string.status_bar_label)) {
            SwitchPreference(
                adapter = prefs2.hideNavigationBar.getAdapter(),
                label = stringResource(id = R.string.hide_navigation_bar),
                description = stringResource(id = R.string.hide_navigation_bar_desc),
            )
            SwitchPreference(
                adapter = showStatusBarAdapter,
                label = stringResource(id = R.string.show_status_bar),
            )
            ExpandAndShrink(visible = showStatusBarAdapter.state.value) {
                SwitchPreference(
                    adapter = prefs2.darkStatusBar.getAdapter(),
                    label = stringResource(id = R.string.dark_status_bar_label),
                )
            }
            ExpandAndShrink(visible = showStatusBarAdapter.state.value && TheLauncherApp.isRecentsEnabled) {
                SwitchPreference(
                    adapter = prefs2.statusBarClock.getAdapter(),
                    label = stringResource(id = R.string.status_bar_clock_label),
                    description = stringResource(id = R.string.status_bar_clock_description),
                )
            }
        }
        val homeScreenLabelsAdapter = prefs2.showIconLabelsOnHomeScreen.getAdapter()
        PreferenceGroup(heading = stringResource(id = R.string.icons)) {
            ColorPreference(preference = prefs2.homeLabelColor)
            SliderPreference(
                label = stringResource(id = R.string.icon_sizes),
                adapter = prefs2.homeIconSizeFactor.getAdapter(),
                step = 0.1f,
                valueRange = 0.5F..1.5F,
                showAsPercentage = true,
            )
            SwitchPreference(
                adapter = homeScreenLabelsAdapter,
                label = stringResource(id = R.string.show_labels),
            )
            ExpandAndShrink(visible = homeScreenLabelsAdapter.state.value) {
                Column {
                    SliderPreference(
                        label = stringResource(id = R.string.label_size),
                        adapter = prefs2.homeIconLabelSizeFactor.getAdapter(),
                        step = 0.1f,
                        valueRange = 0.5F..1.5F,
                        showAsPercentage = true,
                    )
                    SwitchPreference(
                        adapter = prefs2.twoLineHome.getAdapter(),
                        label = stringResource(id = R.string.twoline_label),
                    )
                    SwitchPreference(
                        adapter = prefs2.scrollLabelsHome.getAdapter(),
                        label = stringResource(id = R.string.scroll_labels),
                        description = stringResource(id = R.string.scroll_labels_desc),
                    )
                }
            }
            app.thelauncher.ui.preferences.components.controls.ListPreference(
                adapter = prefs2.labelTextStyle.getAdapter(),
                entries = listOf(
                    app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry(android.graphics.Typeface.NORMAL) { stringResource(id = R.string.label_style_regular) },
                    app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry(android.graphics.Typeface.BOLD) { stringResource(id = R.string.label_style_bold) },
                    app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry(android.graphics.Typeface.ITALIC) { stringResource(id = R.string.label_style_italic) },
                    app.thelauncher.ui.preferences.components.controls.ListPreferenceEntry(android.graphics.Typeface.BOLD_ITALIC) { stringResource(id = R.string.label_style_bold_italic) },
                ),
                label = stringResource(id = R.string.label_style),
                description = stringResource(id = R.string.label_style_desc),
            )
        }
        val overrideRepo = IconOverrideRepository.INSTANCE.get(LocalContext.current)
        val customIconsCount by remember { overrideRepo.observeCount() }.collectAsStateBlocking()
        if (customIconsCount > 0) {
            PreferenceGroup {
                ClickablePreference(
                    label = stringResource(id = R.string.reset_custom_icons),
                    confirmationText = stringResource(id = R.string.reset_custom_icons_confirmation),
                    onClick = { scope.launch { overrideRepo.deleteAll() } },
                )
            }
        }
        PreferenceGroup(heading = stringResource(id = R.string.widget_button_text)) {
            SwitchPreference(
                adapter = prefs2.roundedWidgets.getAdapter(),
                label = stringResource(id = R.string.force_rounded_widgets),
            )
            SliderPreference(
                label = stringResource(id = R.string.widget_padding_label),
                adapter = prefs2.widgetPaddingFactor.getAdapter(),
                step = 0.05f,
                valueRange = 0F..2F,
                showAsPercentage = true,
            )
            app.thelauncher.ui.preferences.components.layout.AdvancedSection {
                SwitchPreference(
                    adapter = prefs2.allowWidgetOverlap.getAdapter(),
                    label = stringResource(id = R.string.allow_widget_overlap),
                )
                SwitchPreference(
                    adapter = prefs2.widgetUnlimitedSize.getAdapter(),
                    label = stringResource(id = R.string.widget_unlimited_size_label),
                    description = stringResource(id = R.string.widget_unlimited_size_description),
                )
                SwitchPreference(
                    adapter = prefs2.forceWidgetResize.getAdapter(),
                    label = stringResource(id = R.string.force_widget_resize_label),
                    description = stringResource(id = R.string.force_widget_resize_description),
                )
            }
        }
    }
}

private fun clearAllViewsFromHomeScreen(context: Context, type: Int) {
    val launcherModel = LauncherAppState.getInstance(context).model
    val modelWriter = launcherModel.getWriter(
        verifyChanges = false,
        cellPosMapper = CellPosMapper.DEFAULT,
        owner = null,
    )
    val isViewsRemoved = modelWriter.clearAllHomeScreenViewsByType(type)
    if (isViewsRemoved) {
        launcherModel.forceReload()
        Toast.makeText(
            context,
            R.string.home_screen_all_views_removed_msg,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

@Composable
fun HomeScreenTextColorPreference(
    modifier: Modifier = Modifier,
) {
    ListPreference(
        adapter = preferenceManager2().workspaceTextColor.getAdapter(),
        entries = ColorMode.entries(),
        label = stringResource(id = R.string.home_screen_text_color),
        modifier = modifier,
    )
}
