package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.BuildConfig
import io.appfactory.solararc.R
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.BillingPlanOption
import io.appfactory.solararc.platform.BillingProductOffer
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.ui.viewmodel.SettingsUiState

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionScreen(
    state: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectPlan: (BillingPlanOption) -> Unit = {},
    onPurchasePlan: (BillingPlanOption, Activity?) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val isPro = state.tier == AppTier.PRO
    var selectedPlan by rememberSaveable(state.selectedBillingPlan) { mutableStateOf(state.selectedBillingPlan) }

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
                    offers = state.billingCatalog.offers,
                    onSelectPlan = { plan ->
                        selectedPlan = plan
                        onSelectPlan(plan)
                    },
                )
            }

            SubscriptionActionsSection(
                state = state,
                isPro = isPro,
                selectedPlan = selectedPlan,
                selectedOffer = state.billingCatalog.offers[selectedPlan],
                onPrimaryAction = {
                    when {
                        !isPro && state.isBillingLive -> onPurchasePlan(selectedPlan, context.findActivity())
                        !isPro -> onToggleProPreview(true)
                        !state.isBillingLive || BuildConfig.DEBUG -> onToggleProPreview(false)
                    }
                },
                onRestorePurchases = onRestorePurchases,
                onManagePlaySub = { openPlaySubscriptions(context) },
                onOpenLegalDoc = onOpenLegalDoc,
            )

            PlanComparisonCard(isPro = isPro)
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
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back_to_settings),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.sub_topbar_title),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentPlanStatusCard(isPro: Boolean, isBillingLive: Boolean) {
    val statusBadge =
        stringResource(
            when {
                isPro && isBillingLive -> R.string.plan_badge_pro_active
                isPro -> R.string.plan_badge_pro_preview
                else -> R.string.plan_badge_free_plan
            },
        )
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card_subscription_status"),
        shape = MaterialTheme.shapes.large,
        color = if (isPro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        text = stringResource(if (isPro) R.string.plan_name_pro else R.string.plan_name_free),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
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
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = stringResource(if (isPro) R.string.sub_status_pro_body else R.string.sub_status_free_body),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PricingOptionsSection(
    selectedPlan: BillingPlanOption,
    offers: Map<BillingPlanOption, BillingProductOffer>,
    onSelectPlan: (BillingPlanOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.sub_choose_plan),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        BillingPlanOption.entries.forEach { plan ->
            val selected = plan == selectedPlan
            val priceLabel = offers[plan]?.formattedPrice ?: stringResource(plan.priceRes)
            Surface(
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
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelectPlan(plan) })
                    .testTag(plan.tag),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(plan.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            plan.badgeRes?.let { badgeRes ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(badgeRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(plan.subtitleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = priceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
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
            stringResource(R.string.sub_free_feat_1),
            stringResource(R.string.sub_free_feat_2),
            stringResource(R.string.sub_free_feat_3),
            stringResource(R.string.sub_free_feat_4),
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.sub_comparison_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.sub_comparison_free_header),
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
                text = stringResource(R.string.sub_comparison_pro_header),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            ProFeature.entries.forEach { feature ->
                ComparisonItemRow(
                    text =
                    stringResource(
                        R.string.sub_pro_feat_row,
                        stringResource(feature.titleRes),
                        stringResource(feature.summaryRes),
                    ),
                    active = isPro,
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionActionsSection(
    state: SettingsUiState,
    isPro: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    onPrimaryAction: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
) {
    val showPrimaryButton = !isPro || !state.isBillingLive || BuildConfig.DEBUG
    val priceSuffix = selectedOffer?.formattedPrice?.let { " · $it" }.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!state.isBillingLive) {
            Text(
                text =
                if (state.isFossBuild) {
                    stringResource(R.string.sub_preview_foss_note)
                } else {
                    stringResource(R.string.sub_preview_play_note, stringResource(selectedPlan.titleRes))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (showPrimaryButton) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_sub_primary_cta"),
            ) {
                Text(
                    text =
                    when {
                        isPro -> stringResource(R.string.sub_cta_switch_free)
                        state.isBillingLive ->
                            stringResource(R.string.sub_cta_upgrade, stringResource(selectedPlan.titleRes) + priceSuffix)
                        else -> stringResource(R.string.sub_cta_try_preview)
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!state.isFossBuild) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_restore_purchases"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.sub_btn_restore),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onManagePlaySub,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_subscription"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.sub_btn_manage_plan),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(
                onClick = { onOpenLegalDoc(LegalDocumentType.PRIVACY_POLICY) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sub_privacy"),
            ) {
                Text(stringResource(R.string.settings_btn_privacy), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = { onOpenLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sub_terms"),
            ) {
                Text(stringResource(R.string.settings_btn_terms), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openPlaySubscriptions(context: Context) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching { context.startActivity(intent) }
}
