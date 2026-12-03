package io.appfactory.solararc.ui.screens.settings

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R

enum class LegalDocumentType(val title: String, @StringRes val titleRes: Int) {
    PRIVACY_POLICY("Privacy Policy", R.string.legal_privacy_title),
    TERMS_OF_SERVICE("Terms of Service", R.string.legal_terms_title),
    OPEN_SOURCE_LICENSES("Open-Source Licenses", R.string.legal_licenses_title),
}

@Composable
fun LegalDocumentDialog(docType: LegalDocumentType, isFossBuild: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(docType.titleRes)) },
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun PrivacyPolicyContent(isFossBuild: Boolean) {
    LegalSection(
        heading = stringResource(R.string.legal_privacy_h1),
        body = stringResource(R.string.legal_privacy_b1),
    )
    LegalSection(
        heading = stringResource(R.string.legal_privacy_h2),
        body = stringResource(R.string.legal_privacy_b2),
    )
    LegalSection(
        heading = stringResource(if (isFossBuild) R.string.legal_privacy_h3_foss else R.string.legal_privacy_h3_play),
        body = stringResource(if (isFossBuild) R.string.legal_privacy_b3_foss else R.string.legal_privacy_b3_play),
    )
}

@Composable
private fun TermsOfServiceContent() {
    LegalSection(
        heading = stringResource(R.string.legal_terms_h1),
        body = stringResource(R.string.legal_terms_b1),
    )
    LegalSection(
        heading = stringResource(R.string.legal_terms_h2),
        body = stringResource(R.string.legal_terms_b2),
    )
    LegalSection(
        heading = stringResource(R.string.legal_terms_h3),
        body = stringResource(R.string.legal_terms_b3),
    )
}

@Composable
private fun OpenSourceLicensesContent() {
    LegalSection(
        heading = stringResource(R.string.legal_licenses_h1),
        body = stringResource(R.string.legal_licenses_b1),
    )
    LegalSection(
        heading = stringResource(R.string.legal_licenses_h2),
        body = stringResource(R.string.legal_licenses_b2),
    )
    LegalSection(
        heading = stringResource(R.string.legal_licenses_h3),
        body = stringResource(R.string.legal_licenses_b3),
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
