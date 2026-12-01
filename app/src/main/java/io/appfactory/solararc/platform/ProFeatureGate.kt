package io.appfactory.solararc.platform

enum class ProFeature(val title: String, val summary: String) {
    AR_SKY_OVERLAY(
        title = "Live Camera AR Sun-Path",
        summary = "Project hourly solar & lunar arcs across real landscapes using CameraX and sensor fusion.",
    ),
    SHADOW_OPTIMIZER(
        title = "Shadow & Solar-Panel Optimizer",
        summary = "Calculate exact shadow length/direction across seasons plus optimal solar-panel tilt.",
    ),
    ALIGNMENT_PLANNER(
        title = "Sun & Moon Alignment Planner",
        summary = "Find exact dates when sun or moon aligns with a target bearing and export .ICS events.",
    ),
    CUSTOM_ALERTS(
        title = "Custom Golden Hour & Moonrise Alerts",
        summary = "Schedule configurable offline lead-time reminders per saved location.",
    ),
}

object ProFeatureGate {
    fun isUnlocked(tier: AppTier, feature: ProFeature): Boolean = when (feature) {
        ProFeature.AR_SKY_OVERLAY,
        ProFeature.SHADOW_OPTIMIZER,
        ProFeature.ALIGNMENT_PLANNER,
        ProFeature.CUSTOM_ALERTS,
        -> tier == AppTier.PRO
    }
}
