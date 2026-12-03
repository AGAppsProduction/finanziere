package com.handydev.financier.utils

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.handydev.financier.R

/**
 * Turns a failed Google sign-in into a text for the user, or null when the user just cancelled.
 */
object DriveSignInErrors {
    @JvmStatic
    fun messageFor(context: Context, e: Exception): String? {
        if (e is ApiException) {
            return when (e.statusCode) {
                GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> null
                10 -> context.getString(R.string.google_drive_signin_not_registered)
                else -> context.getString(R.string.google_drive_signin_failed, e.statusCode, GoogleSignInStatusCodes.getStatusCodeString(e.statusCode))
            }
        }
        return e.message
    }
}
