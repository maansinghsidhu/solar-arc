package io.appfactory.solararc.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
}

@Composable
fun LegalDocumentDialog(
    docType: LegalDocumentType,
    isFossBuild: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(docType.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (docType) {
                    LegalDocumentType.PRIVACY_POLICY -> PrivacyPolicyContent(isFossBuild)
                    LegalDocumentType.TERMS_OF_SERVICE -> TermsOfServiceContent()
                    LegalDocumentType.OPEN_SOURCE_LICENSES -> OpenSourceLicensesContent()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun PrivacyPolicyContent(isFossBuild: Boolean) {
    LegalSection(
        heading = "Offline-First Ephemeris",
        body =
        "All solar, lunar, twilight, shadow, alignment, and WMM2025 geomagnetic calculations run 100% locally " +
            "on your device. SolarArc contains zero ads and zero third-party ad trackers.",
    )
    LegalSection(
        heading = "Device Sensors & Permissions",
        body =
        "Location (optional) is used strictly on-device to pin your current coordinates. Camera (optional, Pro) " +
            "powers the live AR sky-arc preview locally without recording or uploading images.",
    )
    LegalSection(
        heading = if (isFossBuild) "FOSS Edition Isolation" else "Optional Cloud Sync & Account Deletion",
        body =
        if (isFossBuild) {
            "This FOSS edition requests zero INTERNET permission and contains zero Firebase or Google Play " +
                "Services SDKs. Exports and JSON backups stay completely under your control."
        } else {
            "Signing in with Google or Email/Password is completely optional. When signed in, only your saved " +
                "locations, shoot plans, alert rules, and display preferences are synced to your private " +
                "isolated SolarArc cloud database. You can export your data or permanently delete your account " +
                "and all cloud data at any time in Settings -> Account -> Delete Account."
        },
    )
}

@Composable
private fun TermsOfServiceContent() {
    LegalSection(
        heading = "Open-Source License",
        body =
        "SolarArc is distributed under the Apache License, Version 2.0. Core ephemeris algorithms are provided " +
            "for photography, outdoor planning, and educational reference.",
    )
    LegalSection(
        heading = "Astronomical & Navigational Disclaimer",
        body =
        "Compass headings depend on device magnetometer calibration and local magnetic interference. Always " +
            "verify terrain, weather, and safety conditions in the field.",
    )
    LegalSection(
        heading = "Subscriptions & Optional Purchases",
        body =
        "Core offline ephemeris, 2D compass, and widget features remain free with zero ads. Optional Pro " +
            "upgrades on Google Play can be managed or cancelled anytime via Google Play Subscriptions.",
    )
}

@Composable
private fun OpenSourceLicensesContent() {
    LegalSection(
        heading = "Astronomical & Geomagnetic Models",
        body =
        "Jean Meeus Astronomical Algorithms / NOAA Solar Equations (1900–2100) and NOAA/NCEI World Magnetic " +
            "Model (WMM2025) spherical harmonic coefficients.",
    )
    LegalSection(
        heading = "Android & Kotlin Libraries",
        body =
        "Jetpack Compose, Material 3, Room, DataStore, Glance AppWidgets, WorkManager, CameraX, and Kotlinx " +
            "Coroutines & Serialization (Apache License 2.0).",
    )
    LegalSection(
        heading = "Typography",
        body = "Space Grotesk, IBM Plex Sans, and JetBrains Mono (SIL Open Font License 1.1).",
    )
}

@Composable
private fun LegalSection(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 4.dp))
    }
}
