package io.appfactory.solararc.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R

internal object StudioHubLinks {
    const val PRIVACY_POLICY =
        "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#solar-arc"
    const val DELETE_ACCOUNT =
        "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#solar-arc"
}

internal fun openExternalUri(context: Context, url: String, onFailure: ((String) -> Unit)? = null): Boolean {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrElse { err ->
        val fallback = context.getString(R.string.status_open_url_failed, url)
        if (err is ActivityNotFoundException) {
            onFailure?.invoke(fallback)
        } else {
            onFailure?.invoke(fallback)
        }
        false
    }
}

enum class LegalDocumentType(val title: String, @StringRes val titleRes: Int) {
    PRIVACY_POLICY("Privacy Policy", R.string.legal_privacy_title),
    TERMS_OF_SERVICE("Terms of Service", R.string.legal_terms_title),
    OPEN_SOURCE_LICENSES("Open-Source Licenses", R.string.legal_licenses_title),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(
    docType: LegalDocumentType,
    isFossBuild: Boolean,
    onDismiss: () -> Unit,
    onOpenUrlFailed: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var linkError by remember(docType) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(docType.titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (docType) {
                    LegalDocumentType.PRIVACY_POLICY ->
                        PrivacyPolicyContent(
                            isFossBuild = isFossBuild,
                            linkError = linkError,
                        )
                    LegalDocumentType.TERMS_OF_SERVICE -> TermsOfServiceContent()
                    LegalDocumentType.OPEN_SOURCE_LICENSES -> OpenSourceLicensesContent()
                }
            }
        },
        dismissButton =
        if (docType == LegalDocumentType.PRIVACY_POLICY) {
            {
                TextButton(
                    onClick = {
                        openExternalUri(context, StudioHubLinks.PRIVACY_POLICY) { msg ->
                            linkError = msg
                            onOpenUrlFailed(msg)
                        }
                    },
                    modifier = Modifier.testTag("btn_privacy_web_link"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.legal_btn_privacy_web))
                }
            }
        } else {
            null
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_legal_close")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun PrivacyPolicyContent(isFossBuild: Boolean, linkError: String?) {
    linkError?.let { err ->
        Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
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
