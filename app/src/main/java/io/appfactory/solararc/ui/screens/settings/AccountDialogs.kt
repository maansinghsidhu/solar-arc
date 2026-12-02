package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.platform.AuthMethod
import io.appfactory.solararc.platform.DeleteAccountResult

@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out of Cloud Sync?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Your saved locations, alignment plans, and alert rules stay safe on this device. " +
                        "Cloud backup sync will pause until you sign in again.",
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_logout")) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
            )
        else ->
            DeleteStepTwoDialog(
                errorMessage = errorMessage,
                isBusy = isBusy,
                onConfirm = { onConfirmDelete(activity, null) },
                onDismiss = onDismiss,
            )
    }
}

@Composable
private fun DeleteStepOneDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Cloud Account?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Deleting your account permanently removes your SolarArc sign-in profile and all " +
                        "synced cloud backups from our servers. Local on-device data remains offline unless " +
                        "you uninstall the app.",
                )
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
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DeleteStepTwoDialog(
    errorMessage: String?,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Permanent Deletion") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "This action cannot be undone. All cloud-synced backups and preferences under your " +
                        "account will be permanently erased before your login is deleted.",
                )
                errorMessage?.let { err ->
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
                Text(if (isBusy) "Deleting..." else "Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Keep Account") }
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
        title = { Text("Verify Identity to Delete") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val displayTarget = pendingReauth.email.ifBlank { "current account" }
                Text(
                    "For your security, please re-authenticate ($displayTarget) " +
                        "before your cloud data and account are permanently erased.",
                )
                if (isEmail) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector =
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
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
                Text(if (isEmail) "Verify & Delete" else "Continue with Google")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Export Cache?") },
        text = {
            Text(
                "Removes temporary CSV, ICS, and JSON files prepared for sharing. Your saved locations, " +
                    "shoot plans, and alerts are not affected.",
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
