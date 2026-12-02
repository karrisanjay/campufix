package com.example.campusfix.data.model

object Role {
    const val STUDENT = "student"
    const val TECHNICIAN = "technician"
    const val ADMIN = "admin"
    const val MASTER = "master"
}

object Residency {
    const val HOSTEL = "hostel"
    const val DAY_SCHOLAR = "day_scholar"
}

object BlockType {
    const val HOSTEL_BOYS = "hostel_boys"
    const val HOSTEL_GIRLS = "hostel_girls"
    const val ACADEMIC = "academic"
    const val MESS = "mess"
    const val OTHER = "other"
}

object TicketStatus {
    const val SUBMITTED = "Submitted"
    const val TRIAGED = "Triaged"
    const val ASSIGNED = "Assigned"
    const val IN_PROGRESS = "In Progress"
    const val ON_HOLD = "On Hold"
    const val RESOLVED = "Resolved"
    const val CLOSED = "Closed"
    const val REJECTED = "Rejected"
    const val REOPENED = "Reopened"
    const val CANCELLED = "Cancelled"

    /** Must match openStatuses() in firestore.rules. */
    val OPEN = listOf(SUBMITTED, TRIAGED, ASSIGNED, IN_PROGRESS, ON_HOLD, REOPENED)
}

object Priority {
    const val CRITICAL = "Critical"
    const val HIGH = "High"
    const val MEDIUM = "Medium"
    const val LOW = "Low"
    val ALL = listOf(CRITICAL, HIGH, MEDIUM, LOW)
}

/** Firestore collection / document names. Never type these strings anywhere else. */
object Paths {
    const val USERS = "users"
    const val BLOCKS = "blocks"
    const val ROOMS = "rooms"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val SLA_DOC = "sla"
    const val COUNTERS = "counters"
    const val TICKET_COUNTER_DOC = "tickets"
    const val TICKETS = "tickets"
    const val PRIVATE = "private"
    const val PIN_DOC = "pin"
    const val TIMELINE = "timeline"
    const val COMMENTS = "comments"
    const val PHOTOS = "photos"
    const val FEEDBACK = "feedback"
    const val FEEDBACK_DOC = "main"
    const val SURVEYS = "surveys"
    const val RESPONSES = "responses"
    const val NOTIFICATIONS = "notifications"
    const val ITEMS = "items"
    const val ANNOUNCEMENTS = "announcements"
    const val AUDIT_LOGS = "auditLogs"
}