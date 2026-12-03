package io.appfactory.solararc.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.solararc.R

enum class SolarArcTab(val label: String, @StringRes val labelRes: Int, val icon: ImageVector, val testTag: String) {
    TODAY("Today", R.string.nav_today, Icons.Rounded.WbSunny, "tab_today"),
    COMPASS("Compass", R.string.nav_compass, Icons.Rounded.Explore, "tab_compass"),
    TOOLS("Tools", R.string.nav_tools, Icons.Rounded.Architecture, "tab_tools"),
    SETTINGS("Settings", R.string.nav_settings, Icons.Rounded.Settings, "tab_settings"),
}
