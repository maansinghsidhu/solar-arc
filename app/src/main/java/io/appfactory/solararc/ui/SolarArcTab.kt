package io.appfactory.solararc.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class SolarArcTab(val label: String, val icon: ImageVector, val testTag: String) {
    TODAY("Today", Icons.Rounded.WbSunny, "tab_today"),
    COMPASS("Compass", Icons.Rounded.Explore, "tab_compass"),
    TOOLS("Tools", Icons.Rounded.Architecture, "tab_tools"),
    SETTINGS("Settings", Icons.Rounded.Settings, "tab_settings"),
}
