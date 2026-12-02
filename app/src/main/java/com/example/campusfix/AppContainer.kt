package com.example.campusfix

import android.content.Context
import com.example.campusfix.data.ai.GeminiTriage
import com.example.campusfix.data.ai.TriageService
import com.example.campusfix.data.repo.AdminTicketRepo
import com.example.campusfix.data.repo.AuditRepo
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.NotificationRepo
import com.example.campusfix.data.repo.PrefsRepo
import com.example.campusfix.data.repo.SurveyRepo
import com.example.campusfix.data.repo.TechnicianRepo
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.data.repo.UserAdminRepo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.campusfix.data.repo.AnnouncementRepo
import com.example.campusfix.data.repo.DraftRepo

class AppContainer(val appContext: Context) {

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val prefsRepo: PrefsRepo by lazy { PrefsRepo(appContext) }
    val authRepo: AuthRepo by lazy { AuthRepo(auth, firestore) }
    val auditRepo: AuditRepo by lazy { AuditRepo(auth, firestore) }
    val notificationRepo: NotificationRepo by lazy { NotificationRepo(firestore) }
    val masterDataRepo: MasterDataRepo by lazy { MasterDataRepo(firestore, auditRepo) }
    val userAdminRepo: UserAdminRepo by lazy { UserAdminRepo(appContext, firestore, auditRepo) }
    val ticketRepo: TicketRepo by lazy { TicketRepo(firestore) }
    val adminTicketRepo: AdminTicketRepo by lazy { AdminTicketRepo(firestore, auditRepo, notificationRepo) }
    val technicianRepo: TechnicianRepo by lazy { TechnicianRepo(firestore, notificationRepo) }
    val surveyRepo: SurveyRepo by lazy { SurveyRepo(firestore, auditRepo) }
    val triageService: TriageService by lazy { TriageService(GeminiTriage()) }
    val announcementRepo: AnnouncementRepo by lazy { AnnouncementRepo(firestore, auditRepo) }
    val draftRepo: DraftRepo by lazy { DraftRepo(appContext, prefsRepo) }
}