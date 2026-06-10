package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore

object FirestoreManager {
    private const val TAG = "FirestoreManager"
    private var isInitialized = false
    private var firestoreInstance: FirebaseFirestore? = null

    /**
     * Checks if Firestore has been successfully initialized either implicitly or through manual config
     */
    fun isConfigured(context: Context): Boolean {
        return getFirestore(context) != null
    }

    /**
     * Retrieves the FirebaseFirestore instance, initializing it gracefully if not yet configured.
     */
    fun getFirestore(context: Context): FirebaseFirestore? {
        if (isInitialized && firestoreInstance != null) {
            return firestoreInstance
        }

        try {
            // Check if Firebase is already initialized (e.g., via google-services.json context auto-init)
            FirebaseApp.getInstance()
            firestoreInstance = FirebaseFirestore.getInstance()
            isInitialized = true
            Log.i(TAG, "Firebase initialized successfully via default provider context.")
            return firestoreInstance
        } catch (e: Exception) {
            Log.w(TAG, "Default FirebaseApp is not initialized yet. Fetching custom user settings.")
        }

        // Try load custom manual parameters from Shared Preferences
        try {
            val prefs = context.getSharedPreferences("firestore_settings", Context.MODE_PRIVATE)
            val projectId = prefs.getString("project_id", "") ?: ""
            val apiKey = prefs.getString("api_key", "") ?: ""
            val appId = prefs.getString("app_id", "") ?: ""

            if (projectId.isNotEmpty() && apiKey.isNotEmpty() && appId.isNotEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setProjectId(projectId)
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .build()

                FirebaseApp.initializeApp(context.applicationContext, options)
                firestoreInstance = FirebaseFirestore.getInstance()
                isInitialized = true
                Log.i(TAG, "Firebase manually initialized using saved preference values for project: $projectId")
                return firestoreInstance
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed programmatic Firestore setup", e)
        }

        return null
    }

    /**
     * Configures the Firestore engine using custom API key parameters.
     */
    fun configureManually(
        context: Context,
        projectId: String,
        apiKey: String,
        appId: String
    ): Boolean {
        if (projectId.isBlank() || apiKey.isBlank() || appId.isBlank()) return false

        return try {
            val options = FirebaseOptions.Builder()
                .setProjectId(projectId.trim())
                .setApiKey(apiKey.trim())
                .setApplicationId(appId.trim())
                .build()

            try {
                // Delete existing app to rebuild options cleanly
                FirebaseApp.getInstance().delete()
            } catch (e: Exception) {
                // Ignore if it didn't exist
            }

            FirebaseApp.initializeApp(context.applicationContext, options)
            firestoreInstance = FirebaseFirestore.getInstance()
            isInitialized = true

            // Store cleanly in Shared Preferences for session persistence!
            val prefs = context.getSharedPreferences("firestore_settings", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("project_id", projectId.trim())
                .putString("api_key", apiKey.trim())
                .putString("app_id", appId.trim())
                .apply()

            Log.i(TAG, "Firestore configured successfully on user request.")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error during manual configuration", e)
            false
        }
    }

    /**
     * Clears stored Firestore configurations and resets state.
     */
    fun disconnect(context: Context) {
        try {
            FirebaseApp.getInstance().delete()
        } catch (e: Exception) {
            // Ignore
        }
        firestoreInstance = null
        isInitialized = false

        val prefs = context.getSharedPreferences("firestore_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        Log.i(TAG, "Firestore configurations disconnected.")
    }
}
