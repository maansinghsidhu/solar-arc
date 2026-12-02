package io.appfactory.solararc.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.ui.viewmodel.SettingsUiState

private enum class BillingPlanOption(
    val title: String,
    val priceLabel: String,
    val subtitle: String,
    val badge: String? = null,
) {
    MONTHLY("Monthly", "$3.99 / mo", "Flexible month-to-month access"),
    YEARLY("Yearly", "$24.99 / yr", "All Pro tools + cloud sync", badge = "SAVE 48%"),
    LIFETIME("Lifetime", "$49.99 once", "Pay once, own forever"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionScreen(
    state: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPro = state.tier == AppTier.PRO
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        topBar = {
            SubscriptionTopBar(onBack = onBack)
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CurrentPlanStatusCard(isPro = isPro, isBillingLive = state.isBillingLive)

            if (!state.isFossBuild) {
                PricingOptionsSection(
                    selectedPlan = selectedPlan,
                    onSelectPlan = { selectedPlan = it },
                )
            }

            PlanComparisonCard(isPro = isPro)

            SubscriptionActionsSection(
                state = state,
                isPro = isPro,
                selectedPlan = selectedPlan,
                onToggleProPreview = onToggleProPreview,
                onRestorePurchases = onRestorePurchases,
                onManagePlaySub = { openPlaySubscriptions(context) },
                onOpenLegalDoc = onOpenLegalDoc,
            )
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("btn_sub_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Settings")
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = "SolarArc Plan & Pro Tools",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CurrentPlanStatusCard(isPro: Boolean, isBillingLive: Boolean) {
    val statusBadge =
        when {
            isPro && isBillingLive -> "PRO ACTIVE"
            isPro -> "PRO PREVIEW ACTIVE"
            else -> "FREE PLAN"
        }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card_subscription_status"),
        shape = MaterialTheme.shapes.large,
        color = if (isPro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val iconTint =
                        if (isPro) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = iconTint,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isPro) "SolarArc Pro" else "SolarArc Free",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text =
                if (isPro) {
                    "All field instruments unlocked: Live CameraX AR Sky-Arc, Shadow & Solar Tilt Optimizer, " +
                        "Alignment Planner with .ICS export, and Custom Alerts."
                } else {
                    "Core offline ephemeris, Golden & Blue Hour scrubber, 2D Astrolabe Compass, and Glance " +
                        "widget are free forever. Upgrade for Pro field instruments."
                },
                style = MaterialTheme.typography.bodyMedium,
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun PricingOptionsSection(
    selectedPlan: BillingPlanOption,
    onSelectPlan: (BillingPlanOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "CHOOSE YOUR PLAN",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        BillingPlanOption.entries.forEach { plan ->
            val selected = plan == selectedPlan
            Surface(
                onClick = { onSelectPlan(plan) },
                modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.name.lowercase()}"),
                shape = MaterialTheme.shapes.medium,
                color =
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border =
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            plan.badge?.let { badge ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = plan.priceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanComparisonCard(isPro: Boolean) {
    val freeFeatures =
        listOf(
            "NOAA / Jean Meeus Sun & Moon Ephemeris (1900–2100)",
            "Golden Hour, Blue Hour & Twilight timelines with haptic scrub",
            "2D Astrolabe Compass Dial + WMM2025 geomagnetic declination",
            "574+ World Cities, custom coordinate pins & Glance Widget",
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Free vs SolarArc Pro", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "INCLUDED IN FREE (100% OFFLINE)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
            freeFeatures.forEach { item ->
                ComparisonItemRow(text = item, active = true)
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Text(
                text = "UNLOCKED IN SOLARARC PRO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            ProFeature.entries.forEach { feature ->
                ComparisonItemRow(text = "${feature.title} — ${feature.summary}", active = isPro)
            }
        }
    }
}

@Composable
private fun ComparisonItemRow(text: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SubscriptionActionsSection(
    state: SettingsUiState,
    isPro: Boolean,
    selectedPlan: BillingPlanOption,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!state.isBillingLive) {
            Text(
                text =
                if (state.isFossBuild) {
                    "Open-source builds include local Pro feature preview at no charge."
                } else {
                    "Google Play Billing is in preview before store launch — explore ${selectedPlan.title} Pro tools " +
                        "free right now."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = { onToggleProPreview(!isPro) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_sub_primary_cta"),
        ) {
            Text(
                text =
                when {
                    isPro -> "Switch to Free Plan"
                    state.isBillingLive -> "Upgrade (${selectedPlan.title})"
                    else -> "Try Pro Free Preview"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!state.isFossBuild) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.weight(1f).testTag("btn_restore_purchases"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlaySub,
                    modifier = Modifier.weight(1f).testTag("btn_manage_subscription"),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { onOpenLegalDoc(LegalDocumentType.PRIVACY_POLICY) }) {
                Text("Privacy Policy")
            }
            TextButton(onClick = { onOpenLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) }) {
                Text("Terms of Service")
            }
        }
    }
}

private fun openPlaySubscriptions(context: Context) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching { context.startActivity(intent) }
}
