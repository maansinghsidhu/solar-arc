package io.appfactory.solararc.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal object PlatformAuthErrorMapper {
    fun friendlyAuthError(err: Throwable): String = when (err) {
        is GetCredentialCancellationException -> "Sign-in was cancelled."
        is NoCredentialException -> "No Google account found on this device. Try Email sign-in."
        is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try signing in."
        is FirebaseAuthInvalidUserException -> "No account found with this email address."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please try again."
        is FirebaseAuthRecentLoginRequiredException -> "Please re-authenticate before deleting your account."
        is FirebaseNetworkException -> "You appear to be offline. Check your connection and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        else ->
            err.message?.takeIf { !it.contains("Firebase", ignoreCase = true) }
                ?: "Unable to complete authentication right now."
    }

    fun friendlySyncError(err: Throwable): String = when (err) {
        is FirebaseNetworkException -> "Cannot reach cloud sync while offline. Your local data is safe."
        else -> "Cloud sync could not be completed right now. Your local data remains safe."
    }
}
