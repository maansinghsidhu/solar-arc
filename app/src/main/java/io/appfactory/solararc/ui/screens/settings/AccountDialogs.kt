package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R
import io.appfactory.solararc.platform.AuthMethod
import io.appfactory.solararc.platform.DeleteAccountResult

@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.dialog_logout_body))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_logout")) {
                Text(stringResource(R.string.settings_btn_logout))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun DeleteAccountFlowDialog(
    step: Int,
    pendingReauth: DeleteAccountResult.RequiresRecentLogin?,
    errorMessage: String?,
    isBusy: Boolean,
    activity: Activity?,
    onAdvanceToStepTwo: () -> Unit,
    onConfirmDelete: (Activity?, String?) -> Unit,
    onDismiss: () -> Unit,
    onOpenUrlFailed: (String) -> Unit = {},
) {
    when {
        pendingReauth != null ->
            ReauthDeleteDialog(
                pendingReauth = pendingReauth,
                errorMessage = errorMessage,
                isBusy = isBusy,
                activity = activity,
                onReauthAndDelete = onConfirmDelete,
                onDismiss = onDismiss,
            )
        step == 1 ->
            DeleteStepOneDialog(
                onContinue = onAdvanceToStepTwo,
                onDismiss = onDismiss,
                onOpenUrlFailed = onOpenUrlFailed,
            )
        else ->
            DeleteStepTwoDialog(
                errorMessage = errorMessage,
                isBusy = isBusy,
                onConfirm = { onConfirmDelete(activity, null) },
                onDismiss = onDismiss,
                onOpenUrlFailed = onOpenUrlFailed,
            )
    }
}

@Composable
private fun DeleteStepOneDialog(onContinue: () -> Unit, onDismiss: () -> Unit, onOpenUrlFailed: (String) -> Unit) {
    val context = LocalContext.current
    var linkError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_step1_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.dialog_delete_step1_body))
                TextButton(
                    onClick = {
                        openExternalUri(context, StudioHubLinks.DELETE_ACCOUNT) { msg ->
                            linkError = msg
                            onOpenUrlFailed(msg)
                        }
                    },
                    modifier = Modifier.testTag("btn_delete_account_web_link"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.dialog_delete_web_link))
                }
                linkError?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("btn_delete_step_one_continue"),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun DeleteStepTwoDialog(
    errorMessage: String?,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenUrlFailed: (String) -> Unit,
) {
    val context = LocalContext.current
    var linkError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_step2_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.dialog_delete_step2_body))
                TextButton(
                    onClick = {
                        openExternalUri(context, StudioHubLinks.DELETE_ACCOUNT) { msg ->
                            linkError = msg
                            onOpenUrlFailed(msg)
                        }
                    },
                    modifier = Modifier.testTag("btn_delete_account_web_link_step2"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.dialog_delete_web_link))
                }
                (errorMessage ?: linkError)?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("btn_delete_step_two_confirm"),
            ) {
                Text(
                    stringResource(
                        if (isBusy) R.string.dialog_delete_deleting else R.string.dialog_delete_permanently,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.dialog_delete_keep)) }
        },
    )
}

@Composable
private fun ReauthDeleteDialog(
    pendingReauth: DeleteAccountResult.RequiresRecentLogin,
    errorMessage: String?,
    isBusy: Boolean,
    activity: Activity?,
    onReauthAndDelete: (Activity?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    val isEmail = pendingReauth.method == AuthMethod.EMAIL_PASSWORD

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val displayTarget =
                    pendingReauth.email.ifBlank { stringResource(R.string.dialog_reauth_default_target) }
                Text(stringResource(R.string.dialog_reauth_body, displayTarget))
                if (isEmail) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_current_password)) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector =
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription =
                                    stringResource(
                                        if (showPassword) {
                                            R.string.action_hide_password
                                        } else {
                                            R.string.action_show_password
                                        },
                                    ),
                                )
                            }
                        },
                        visualTransformation =
                        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().testTag("input_reauth_password"),
                    )
                }
                errorMessage?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isEmail) onReauthAndDelete(activity, password) else onReauthAndDelete(activity, null)
                },
                enabled = !isBusy && (!isEmail || password.isNotBlank()),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("btn_confirm_reauth_delete"),
            ) {
                Text(
                    stringResource(
                        if (isEmail) R.string.dialog_reauth_verify_delete else R.string.dialog_reauth_continue_google,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = { Text(stringResource(R.string.dialog_clear_cache_body)) },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text(stringResource(R.string.settings_btn_clear_cache))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_clear_cache")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
