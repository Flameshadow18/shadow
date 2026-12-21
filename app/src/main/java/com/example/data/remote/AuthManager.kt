package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.i18n.txt
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AuthManager {
    private const val TAG = "AuthManager"
    private const val INSTANT_REJECTION_THRESHOLD_MS = 350L
    const val BOOTSTRAP_ADMIN_EMAIL = "jesselukolongo@gmail.com"

    fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        addAuthStateListener(listener)
        awaitClose { removeAuthStateListener(listener) }
    }

    internal fun classifyCancellationDiagnostic(elapsedMs: Long, rawMessage: String?): String? {
        val normalized = rawMessage?.trim().orEmpty()
        val lower = normalized.lowercase()
        val isExplicitUserDismiss = lower == "activity is cancelled by the user." ||
            lower == "activity is canceled by the user." ||
            lower.contains("user cancel") ||
            lower.contains("cancelled by user") ||
            lower.contains("canceled by user") ||
            lower.contains("cancelled by the user") ||
            lower.contains("canceled by the user")

        val isSystemOrConfigRejection = elapsedMs < INSTANT_REJECTION_THRESHOLD_MS ||
            lower.contains("blocked") ||
            lower.contains("reauth") ||
            lower.contains("developer") ||
            lower.contains("cannot find") ||
            lower.contains("configuration") ||
            (normalized.isNotEmpty() && !isExplicitUserDismiss)

        return if (isSystemOrConfigRejection) {
            publishedSignInDiagnosticMessage()
        } else {
            null
        }
    }

    internal fun publishedSignInDiagnosticMessage(): String = txt(
        "La connexion Google a été bloquée ou rejetée par les services Google Play. Vérifiez qu'un compte Google est connecté sur l'appareil et, sur une version publiée (Play Store), que l'empreinte SHA-1 de signature Play App Signing est bien ajoutée dans Firebase Console et le testeur autorisé.",
        "Google Sign-In was blocked or rejected by Google Play Services. Check that a Google account is signed in on this device and, on a published (Play Store) build, ensure the Play App Signing SHA-1 fingerprint is registered in Firebase Console and the tester account is authorized.",
        "Google Play Services bloqueó o rechazó el inicio de sesión con Google. Verifica que haya una cuenta de Google activa en el dispositivo y, en una versión publicada (Play Store), confirma que la huella SHA-1 de Play App Signing esté registrada en Firebase Console y que el tester esté autorizado."
    )

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val activity = context.findActivity() ?: run {
            onUnauthenticated()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    Firebase.auth.signInWithCredential(authCredential).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: NoCredentialException) {
                onUnauthenticated()
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: (diagnosticMessage: String?) -> Unit = {}
    ) {
        val activity = context.findActivity() ?: run {
            onAuthError(
                txt(
                    "Impossible d'ouvrir Google Sign-In sans contexte d'activité valide.",
                    "Unable to launch Google Sign-In without a valid Activity context.",
                    "No se puede iniciar Google Sign-In sin un contexto de actividad válido."
                )
            )
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError(
                txt(
                    "Configuration Google Sign-In manquante (default_web_client_id introuvable).",
                    "Missing Google Sign-In configuration (default_web_client_id not found).",
                    "Falta la configuración de Google Sign-In (no se encontró default_web_client_id)."
                )
            )
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            val startedAtMs = SystemClock.elapsedRealtime()
            try {
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    Firebase.auth.signInWithCredential(authCredential).await()
                    onAuthSuccess()
                } else {
                    onAuthError(
                        txt(
                            "Type d'identifiant inattendu.",
                            "Unexpected credential type.",
                            "Tipo de credencial inesperado."
                        )
                    )
                }
            } catch (e: GetCredentialCancellationException) {
                val elapsedMs = SystemClock.elapsedRealtime() - startedAtMs
                val rawMessage = e.errorMessage?.toString()
                Log.w(TAG, "Google Sign-In cancelled or dismissed (elapsed=${elapsedMs}ms, type=${e.type}): $rawMessage", e)
                onAuthCancelled(classifyCancellationDiagnostic(elapsedMs, rawMessage))
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credential available on device: ${e.message}", e)
                onAuthError(
                    txt(
                        "Aucun compte Google disponible sur cet appareil ou configuration SHA-1 manquante. Ajoutez un compte Google sur l'appareil (et, si l'appli vient du Play Store, vérifiez l'empreinte SHA-1 dans Firebase).",
                        "No Google account available on this device or SHA-1 configuration missing. Add a Google account on the device (and if installed from Play Store, verify the SHA-1 fingerprint in Firebase).",
                        "No hay ninguna cuenta de Google disponible en este dispositivo o falta la configuración SHA-1. Agrega una cuenta de Google en el dispositivo (y si proviene de Play Store, verifica la huella SHA-1 en Firebase)."
                    )
                )
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.e(TAG, "Credential provider configuration error: ${e.errorMessage}", e)
                onAuthError(
                    txt(
                        "Services Google Play ou fournisseur d'authentification non configuré sur cet appareil.",
                        "Google Play Services or authentication provider is not properly configured on this device.",
                        "Google Play Services o el proveedor de autenticación no está configurado correctamente en este dispositivo."
                    )
                )
            } catch (e: GetCredentialUnsupportedException) {
                Log.e(TAG, "Credential Manager unsupported: ${e.errorMessage}", e)
                onAuthError(
                    txt(
                        "La connexion Google (Credential Manager) nécessite Google Play Services à jour sur cet appareil.",
                        "Google Sign-In requires updated Google Play Services on this device.",
                        "El inicio de sesión con Google requiere tener Google Play Services actualizado en este dispositivo."
                    )
                )
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Google Sign-In GetCredentialException (${e.type}): ${e.errorMessage}", e)
                val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                onAuthError(
                    detail ?: txt(
                        "Impossible d'ouvrir le sélecteur de compte Google.",
                        "Unable to open the Google account selector.",
                        "No se pudo abrir el selector de cuentas de Google."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: txt(
                        "Échec de la connexion Google.",
                        "Google Sign-In failed.",
                        "Error al iniciar sesión con Google."
                    )
                )
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
