package com.example.campusfix

import android.content.Context
import com.example.campusfix.data.repo.AuditRepo
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.PrefsRepo
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.data.repo.UserAdminRepo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(val appContext: Context) {

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val prefsRepo: PrefsRepo by lazy { PrefsRepo(appContext) }
    val authRepo: AuthRepo by lazy { AuthRepo(auth, firestore) }
    val auditRepo: AuditRepo by lazy { AuditRepo(auth, firestore) }
    val masterDataRepo: MasterDataRepo by lazy { MasterDataRepo(firestore, auditRepo) }
    val userAdminRepo: UserAdminRepo by lazy { UserAdminRepo(appContext, firestore, auditRepo) }
    val ticketRepo: TicketRepo by lazy { TicketRepo(firestore) }
}