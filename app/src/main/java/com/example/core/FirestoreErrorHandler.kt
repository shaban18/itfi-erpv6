package com.example.core

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Structured Firestore error logger complying with the zero-trust observability contract.
 * Logs machine-readable JSON to Logcat under tag "FirestoreError" and returns the JSON string.
 * Never surfaces raw JSON or tokens to end-user UI copy; use [friendlyFirestoreMessage] for UI.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreMessage(exception: Throwable, fallback: String = "Cloud operation failed."): String {
    val fse = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    return when (fse?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Access denied by institute security rules. Verify your assigned role or approval status."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud server unreachable. Changes saved locally and queued for sync."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Your session expired. Please sign in again."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Cloud daily quota reached. Please try again later."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "A record with the same identifier already exists."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "Requested record was not found in the cloud database."
        else -> fse?.localizedMessage ?: exception.localizedMessage ?: fallback
    }
}
