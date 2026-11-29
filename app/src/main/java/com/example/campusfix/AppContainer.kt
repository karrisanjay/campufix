package com.example.campusfix

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Manual dependency container. Repositories added in later phases are created here
 * as lazy singletons, e.g. `val ticketRepo by lazy { TicketRepo(firestore, storage) }`.
 */
class AppContainer(val appContext: Context) {

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Offline persistence is enabled by default on Android.
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // No Firebase Storage: it needs the paid Blaze plan. Photos are saved in Firestore (see bible).
}