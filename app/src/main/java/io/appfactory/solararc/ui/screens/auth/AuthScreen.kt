package io.appfactory.solararc.ui.screens.auth

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R
import io.appfactory.solararc.ui.theme.LocalSolarArcExtras
import io.appfactory.solararc.ui.viewmodel.AuthUiState
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(
    state: AuthUiState,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onClearError: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        topBar = { AuthTopBar(onBack = onContinueOffline) },
    ) { innerPadding ->
        AuthScreenBody(
            state = state,
            isCreateAccount = isCreateAccount,
            displayName = displayName,
            email = email,
            password = password,
            onToggleMode = { create ->
                isCreateAccount = create
                onClearError()
            },
            onNameChange = { displayName = it },
            onEmailChange = {
                email = it
                onClearError()
            },
            onPasswordChange = {
                password = it
                onClearError()
            },
            onGoogleSignIn = onGoogleSignIn,
            onEmailSignIn = onEmailSignIn,
            onEmailSignUp = onEmailSignUp,
            onForgotPassword = { showResetDialog = true },
            onContinueOffline = onContinueOffline,
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onSendReset = { targetEmail ->
                onSendPasswordReset(targetEmail)
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false },
        )
    }
}

@Composable
private fun AuthScreenBody(
    state: AuthUiState,
    isCreateAccount: Boolean,
    displayName: String,
    email: String,
    password: String,
    onToggleMode: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthHeroSection(isCreateAccount = isCreateAccount)
        if (!state.isFirebaseConfigured) PreviewModeNoticeCard()
        state.errorMessage?.let { AuthErrorBanner(message = it) }
        GoogleSignInCtaButton(isBusy = state.isBusy, onClick = { onGoogleSignIn(activity) })
        OrEmailDivider()
        AuthModeToggleRow(isCreateAccount = isCreateAccount, onSelectMode = onToggleMode)
        EmailAuthFormCard(
            isCreateAccount = isCreateAccount,
            isBusy = state.isBusy,
            displayName = displayName,
            email = email,
            password = password,
            onNameChange = onNameChange,
            onEmailChange = onEmailChange,
            onPasswordChange = onPasswordChange,
            onForgotPassword = onForgotPassword,
            onSubmit = {
                if (isCreateAccount) onEmailSignUp(displayName, email, password) else onEmailSignIn(email, password)
            },
        )
        ContinueOfflineButton(onClick = onContinueOffline)
    }
}

@Composable
private fun GoogleSignInCtaButton(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_google_signin"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(text = stringResource(R.string.auth_btn_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueOfflineButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("btn_continue_offline"),
    ) {
        Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.auth_btn_offline),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("btn_auth_back")) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back_to_settings),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.auth_topbar_title),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthHeroSection(isCreateAccount: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SolarAstrolabeHeroEmblem(modifier = Modifier.size(116.dp))
        Text(
            text = stringResource(if (isCreateAccount) R.string.auth_hero_create else R.string.auth_hero_sync),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.auth_hero_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SolarAstrolabeHeroEmblem(modifier: Modifier = Modifier) {
    val extras = LocalSolarArcExtras.current
    val surface = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.45f
        val innerR = outerR * 0.72f

        drawCircle(
            brush =
            Brush.radialGradient(
                colors = listOf(extras.solarGold.copy(alpha = 0.25f), surface.copy(alpha = 0.35f)),
                center = center,
                radius = outerR,
            ),
            radius = outerR,
            center = center,
        )
        drawCircle(
            color = extras.compassBrass,
            radius = outerR,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = extras.horizonGrid.copy(alpha = 0.7f),
            radius = innerR,
            center = center,
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
        )
        for (deg in 0 until 360 step 15) {
            val rad = Math.toRadians(deg.toDouble())
            val startR = if (deg % 45 == 0) outerR * 0.85f else outerR * 0.91f
            drawLine(
                color = if (deg % 90 == 0) extras.solarGold else extras.compassBrass.copy(alpha = 0.6f),
                start = Offset(center.x + (startR * cos(rad)).toFloat(), center.y + (startR * sin(rad)).toFloat()),
                end = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat()),
                strokeWidth = if (deg % 45 == 0) 2.dp.toPx() else 1.dp.toPx(),
            )
        }
        val sunCenter = Offset(center.x + innerR * 0.42f, center.y - innerR * 0.38f)
        drawCircle(color = extras.solarGold.copy(alpha = 0.32f), radius = 16.dp.toPx(), center = sunCenter)
        drawCircle(color = extras.solarGold, radius = 8.dp.toPx(), center = sunCenter)

        val moonCenter = Offset(center.x - innerR * 0.46f, center.y + innerR * 0.34f)
        drawCircle(color = extras.lunarSilver, radius = 6.dp.toPx(), center = moonCenter)
        drawCircle(
            color = Color(0xFF11182C),
            radius = 4.5.dp.toPx(),
            center = Offset(moonCenter.x + 2.5.dp.toPx(), moonCenter.y - 1.dp.toPx()),
        )
    }
}

@Composable
private fun PreviewModeNoticeCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
    ) {
        Text(
            text = stringResource(R.string.auth_preview_notice),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("banner_auth_error"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun OrEmailDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AuthModeToggleRow(isCreateAccount: Boolean, onSelectMode: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isCreateAccount,
            onClick = { onSelectMode(false) },
            label = { Text(stringResource(R.string.auth_tab_signin), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("tab_auth_signin"),
        )
        FilterChip(
            selected = isCreateAccount,
            onClick = { onSelectMode(true) },
            label = { Text(stringResource(R.string.auth_tab_signup), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("tab_auth_signup"),
        )
    }
}

@Composable
private fun EmailAuthFormCard(
    isCreateAccount: Boolean,
    isBusy: Boolean,
    displayName: String,
    email: String,
    password: String,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    val cleanEmail = email.trim()
    val emailValid = cleanEmail.contains("@") && cleanEmail.contains(".")
    val passwordValid = password.length >= 6

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isCreateAccount) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.auth_field_display_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
                )
            }
            AuthEmailField(email = email, emailValid = emailValid, onEmailChange = onEmailChange)
            AuthPasswordField(
                password = password,
                passwordValid = passwordValid,
                onPasswordChange = onPasswordChange,
            )
            if (!isCreateAccount) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onForgotPassword,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("btn_forgot_password"),
                    ) { Text(stringResource(R.string.auth_btn_forgot_password)) }
                }
            }
            Button(
                onClick = onSubmit,
                enabled = !isBusy && emailValid && passwordValid,
                modifier = Modifier.fillMaxWidth().testTag("btn_email_auth_submit"),
            ) {
                Text(
                    text =
                    stringResource(
                        if (isCreateAccount) R.string.auth_tab_signup else R.string.auth_btn_signin_email,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AuthEmailField(email: String, emailValid: Boolean, onEmailChange: (String) -> Unit) {
    val showError = email.isNotBlank() && !emailValid
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_field_email)) },
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        isError = showError,
        supportingText =
        if (showError) {
            { Text(stringResource(R.string.auth_error_email)) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
    )
}

@Composable
private fun AuthPasswordField(password: String, passwordValid: Boolean, onPasswordChange: (String) -> Unit) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val showError = password.isNotBlank() && !passwordValid
    val toggleIcon = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
    val toggleLabel =
        stringResource(if (passwordVisible) R.string.action_hide_password else R.string.action_show_password)

    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_field_password)) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("btn_toggle_password"),
            ) {
                Icon(imageVector = toggleIcon, contentDescription = toggleLabel)
            }
        },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        isError = showError,
        supportingText =
        if (showError) {
            { Text(stringResource(R.string.auth_error_password)) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
}

@Composable
private fun ForgotPasswordDialog(initialEmail: String, onSendReset: (String) -> Unit, onDismiss: () -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    val valid = resetEmail.trim().contains("@") && resetEmail.trim().contains(".")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.auth_reset_body))
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_field_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("input_reset_email"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendReset(resetEmail) },
                enabled = valid,
                modifier = Modifier.testTag("btn_confirm_reset_email"),
            ) {
                Text(stringResource(R.string.auth_reset_btn_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
