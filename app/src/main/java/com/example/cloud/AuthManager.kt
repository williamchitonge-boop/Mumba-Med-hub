package com.example.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.HubTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class CloudUserSummary(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val adminAccess: Boolean = false
)

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data class Failure(val message: String) : AuthResult
}

class AuthManager(private val appContext: Context) {
    private val tag = "MedHubAuth"
    private val auth get() = Firebase.auth

    fun currentUser(): FirebaseUser? = try {
        auth.currentUser
    } catch (_: Exception) {
        null
    }

    suspend fun attemptAutoSignIn(activityContext: Context): FirebaseUser? {
        val existing = currentUser()
        if (existing != null) return existing
        val activity = activityContext.findActivity() ?: return null
        val serverClientId = appContext.getString(R.string.default_web_client_id).trim()
        if (serverClientId.isEmpty()) return null

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val cm = CredentialManager.create(activity)
            val result = cm.getCredential(context = activity, request = request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                auth.signInWithCredential(firebaseCred).await().user
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (e: Exception) {
            Log.d(tag, "Silent sign-in skipped: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        val activity = activityContext.findActivity()
            ?: return AuthResult.Failure("Unable to locate active screen for Google Sign-In.")
        val serverClientId = appContext.getString(R.string.default_web_client_id).trim()
        if (serverClientId.isEmpty()) {
            return AuthResult.Failure("Google Sign-In client ID is missing from configuration.")
        }

        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val cm = CredentialManager.create(activity)
            val result = cm.getCredential(context = activity, request = request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                val user = auth.signInWithCredential(firebaseCred).await().user
                if (user != null) AuthResult.Success(user)
                else AuthResult.Failure("Sign-in succeeded without a user profile.")
            } else {
                AuthResult.Failure("Unsupported credential returned by Google Sign-In.")
            }
        } catch (e: CancellationException) {
            if (e is GetCredentialCancellationException) AuthResult.Cancelled
            else throw e
        } catch (e: GetCredentialCancellationException) {
            AuthResult.Cancelled
        } catch (e: GetCredentialException) {
            AuthResult.Failure(e.message ?: "Google Sign-In failed. Check network and Google Play Services.")
        } catch (e: Exception) {
            AuthResult.Failure(e.message ?: "Google Sign-In encountered an error.")
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                auth.signOut()
            } catch (_: Exception) {
            }
            withContext(Dispatchers.IO) {
                try {
                    CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                }
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    loading: Boolean,
    label: String = "Sign in with Google",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = HubTheme.palette
    Button(
        onClick = onClick,
        enabled = !loading,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = p.accentStrong,
            contentColor = Color.White
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("google_signin_btn")
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(Modifier.width(10.dp))
            Text("Signing in...", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CloudAuthPromptCard(
    title: String,
    message: String,
    loading: Boolean,
    error: String?,
    onSignIn: () -> Unit
) {
    val p = HubTheme.palette
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(14.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.AccountCircle,
                contentDescription = "Google account required",
                tint = p.accent,
                modifier = Modifier.size(40.dp)
            )
            Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(message, color = p.textMuted, fontSize = 13.sp, lineHeight = 18.sp)
            if (!error.isNullOrBlank()) {
                Text(error, color = p.rose, fontSize = 12.sp)
            }
            GoogleSignInButton(loading = loading, onClick = onSignIn, modifier = Modifier.fillMaxWidth())
        }
    }
}
