package com.tsagent.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.database.FirebaseDatabase

/**
 * Connects TS Agent to the TS Chat Firebase project (tschat-26b6a) using the project's own settings,
 * taken from TS Chat's google-services.json. Only the public client values are here; no private keys.
 */
object FirebaseHub {
    private const val NAME = "tschat"
    private const val PROJECT = "tschat-26b6a"
    private const val APP_ID = "1:107267683184:android:73fce96e92dd3774cd15b5"
    private const val API_KEY = "AIzaSyDF82Jy_jsHp3cmUqUTs7Qz-1YI9h_M80g"
    private const val DB_URL = "https://tschat-26b6a-default-rtdb.firebaseio.com/"

    fun app(ctx: Context): FirebaseApp {
        FirebaseApp.getApps(ctx).firstOrNull { it.name == NAME }?.let { return it }
        val opts = FirebaseOptions.Builder()
            .setProjectId(PROJECT).setApplicationId(APP_ID).setApiKey(API_KEY).setDatabaseUrl(DB_URL)
            .setStorageBucket("$PROJECT.firebasestorage.app").build()
        return FirebaseApp.initializeApp(ctx.applicationContext, opts, NAME)
    }

    fun db(ctx: Context): FirebaseDatabase = FirebaseDatabase.getInstance(app(ctx), DB_URL)
}
