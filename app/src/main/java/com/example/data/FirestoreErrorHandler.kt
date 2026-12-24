package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE,
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String,
) {
    val user = Firebase.auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.name)
        put("path", path)
        put("uid", user?.uid ?: "unauthenticated")
    }
    Log.e("FirestoreError", payload.toString(), error)
}
