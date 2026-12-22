package com.example.cloud

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType { CREATE, UPDATE, DELETE, LIST, GET, WRITE }

object FirestoreErrorHandler {
    private const val TAG = "MedHubFirestore"

    fun handleFirestoreError(
        error: Exception,
        operationType: OperationType,
        path: String
    ): String {
        val user = try { Firebase.auth.currentUser } catch (_: Exception) { null }
        val code = (error as? FirebaseFirestoreException)?.code?.name ?: error.javaClass.simpleName
        val message = error.message ?: "Unexpected Firestore error"

        val payload = JSONObject().apply {
            put("error", message)
            put("code", code)
            put("operationType", operationType.name)
            put("path", path)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", user?.uid ?: "")
                    put("emailVerified", user?.isEmailVerified ?: false)
                    put("isAnonymous", user?.isAnonymous ?: false)
                    put("hasGoogleProvider", user?.providerData?.any { it.providerId == "google.com" } ?: false)
                }
            )
        }
        Log.e(TAG, payload.toString())

        return when (code) {
            "PERMISSION_DENIED" -> "Access denied. Sign in with an authorized Google account and try again."
            "UNAVAILABLE" -> "Cloud library is currently unreachable. Your offline files remain available."
            "UNAUTHENTICATED" -> "Please sign in with Google to access cloud resources."
            else -> message.take(140)
        }
    }
}
