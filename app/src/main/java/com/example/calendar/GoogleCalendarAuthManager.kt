package com.example.calendar

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.IntentSenderRequest
import com.example.data.remote.findActivity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface CalendarTokenOutcome {
    data class Authorized(val accessToken: String) : CalendarTokenOutcome
    data class NeedsResolution(val intentSenderRequest: IntentSenderRequest) : CalendarTokenOutcome
    data class Cancelled(val message: String) : CalendarTokenOutcome
    data class Error(val message: String) : CalendarTokenOutcome
}

object GoogleCalendarAuthManager {
    private const val TAG = "GoogleCalAuth"
    const val CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events"

    suspend fun authorizeCalendarAccess(
        context: Context,
        lang: AppLanguage = LanguagePreferences.getLanguage(context)
    ): CalendarTokenOutcome {
        val authContext = context.findActivity() ?: context.applicationContext
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(CALENDAR_EVENTS_SCOPE)))
            .build()

        return try {
            val result = Identity.getAuthorizationClient(authContext)
                .authorize(request)
                .await()

            when {
                result.hasResolution() && result.pendingIntent != null -> {
                    CalendarTokenOutcome.NeedsResolution(
                        IntentSenderRequest.Builder(result.pendingIntent!!.intentSender).build()
                    )
                }
                !result.accessToken.isNullOrBlank() -> {
                    CalendarTokenOutcome.Authorized(result.accessToken!!)
                }
                else -> {
                    CalendarTokenOutcome.Error(
                        txt(
                            "Jeton Google Agenda indisponible. Réessayez.",
                            "Google Calendar access token unavailable. Please try again.",
                            "Token de Google Calendar no disponible. Inténtalo de nuevo.",
                            lang
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            Log.w(TAG, "AuthorizationClient ApiException code=${e.statusCode}", e)
            if (e.statusCode == CommonStatusCodes.CANCELED) {
                CalendarTokenOutcome.Cancelled(
                    txt(
                        "Autorisation Google Agenda annulée.",
                        "Google Calendar authorization cancelled.",
                        "Autorización de Google Calendar cancelada.",
                        lang
                    )
                )
            } else {
                CalendarTokenOutcome.Error(
                    mapApiExceptionMessage(e, lang)
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Calendar authorization", e)
            CalendarTokenOutcome.Error(
                e.localizedMessage ?: txt(
                    "Impossible d'autoriser l'accès à Google Agenda.",
                    "Unable to authorize Google Calendar access.",
                    "No se pudo autorizar el acceso a Google Calendar.",
                    lang
                )
            )
        }
    }

    fun parseResolutionResult(
        context: Context,
        data: Intent?,
        lang: AppLanguage = LanguagePreferences.getLanguage(context)
    ): CalendarTokenOutcome {
        if (data == null) {
            return CalendarTokenOutcome.Cancelled(
                txt(
                    "Autorisation Google Agenda annulée.",
                    "Google Calendar authorization cancelled.",
                    "Autorización de Google Calendar cancelada.",
                    lang
                )
            )
        }
        val authContext = context.findActivity() ?: context.applicationContext
        return try {
            val result = Identity.getAuthorizationClient(authContext)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                CalendarTokenOutcome.Authorized(token)
            } else {
                CalendarTokenOutcome.Error(
                    txt(
                        "Autorisation accordée sans jeton d'accès valide.",
                        "Authorization completed without a valid access token.",
                        "Autorización completada sin un token de acceso válido.",
                        lang
                    )
                )
            }
        } catch (e: ApiException) {
            Log.w(TAG, "parseResolutionResult ApiException code=${e.statusCode}", e)
            if (e.statusCode == CommonStatusCodes.CANCELED) {
                CalendarTokenOutcome.Cancelled(
                    txt(
                        "Autorisation Google Agenda annulée.",
                        "Google Calendar authorization cancelled.",
                        "Autorización de Google Calendar cancelada.",
                        lang
                    )
                )
            } else {
                CalendarTokenOutcome.Error(mapApiExceptionMessage(e, lang))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing Google Calendar resolution intent", e)
            CalendarTokenOutcome.Error(
                e.localizedMessage ?: txt(
                    "Erreur lors de la validation Google Agenda.",
                    "Error validating Google Calendar authorization.",
                    "Error al validar la autorización de Google Calendar.",
                    lang
                )
            )
        }
    }

    private fun mapApiExceptionMessage(e: ApiException, lang: AppLanguage): String = when (e.statusCode) {
        CommonStatusCodes.SIGN_IN_REQUIRED -> txt(
            "Connectez-vous avec votre compte Google pour synchroniser Google Agenda.",
            "Sign in with your Google account to sync Google Calendar.",
            "Inicia sesión con tu cuenta de Google para sincronizar Google Calendar.",
            lang
        )
        CommonStatusCodes.NETWORK_ERROR -> txt(
            "Réseau indisponible pour contacter Google Agenda.",
            "Network unavailable to contact Google Calendar.",
            "Red no disponible para contactar con Google Calendar.",
            lang
        )
        else -> e.localizedMessage ?: txt(
            "Erreur d'autorisation Google Agenda (code ${e.statusCode}).",
            "Google Calendar authorization error (code ${e.statusCode}).",
            "Error de autorización de Google Calendar (código ${e.statusCode}).",
            lang
        )
    }
}
