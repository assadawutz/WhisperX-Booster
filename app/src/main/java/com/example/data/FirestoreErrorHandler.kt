package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
): Nothing {
    val auth = runCatching { Firebase.auth }.getOrNull()
    val user = auth?.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error::class.java.simpleName
    val payload = JSONObject().apply {
        put("error", error.message ?: "Unknown Firestore error")
        put("code", code)
        put("operationType", operationType.name.lowercase())
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: "")
                put("email", user?.email ?: "")
                put("providerCount", user?.providerData?.size ?: 0)
            }
        )
    }.toString()
    Log.e("FirestoreError", payload, error)
    throw IllegalStateException("Firestore ${operationType.name} error at $path ($code): ${error.message}", error)
}
