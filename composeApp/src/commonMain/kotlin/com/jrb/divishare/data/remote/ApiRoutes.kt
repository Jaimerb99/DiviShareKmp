package com.jrb.divishare.data.remote

object ApiRoutes {
    const val USERS = "users"
    const val USERS_LOGOUT = "users/logout"
    const val USERS_ME = "users/me"
    const val USERS_MATCH_CONTACTS = "users/match-contacts"
    const val USERS_REGISTER = "users/register"
    const val USERS_LOGIN = "users/login"
    const val USERS_REFRESH = "users/refresh"
    const val USERS_RECOVER_PASSWORD = "users/recover-password"
    const val USERS_RESET_PASSWORD = "users/reset-password"
    const val USERS_VERIFY_PIN = "users/verify-pin"
    const val USERS_REGISTER_CODE = "users/register-code"

    const val USERS_GOOGLE = "users/google"
    const val USERS_GOOGLE_START = "users/google/start"
    const val USERS_GOOGLE_FINISH = "users/google/finish"

    const val GROUPS = "groups"
    const val GROUPS_JOIN = "groups/join"
    const val MEDIA_AVATAR_UPLOAD = "media/avatar/upload"
    const val MEDIA_RECEIPT_UPLOAD = "media/upload"
    const val EXPENSES = "expenses"
    const val SETTLEMENTS = "settlements"
    const val ACTIVITY_LOGS = "activity-logs"
    const val LIVE = "live"
    const val LIVE_WEB = "live/web"
    const val LIVE_TICKET = "live/ticket"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATIONS_KEY = "notifications/key"
    const val NOTIFICATIONS_DEVICE = "notifications/device"
    const val NOTIFICATIONS_TEST = "notifications/test"
    const val CURRENCIES_SYNC = "currencies/sync"

    private val publicRoutes = setOf(
        USERS_REGISTER,
        USERS_LOGIN,
        USERS_REFRESH,
        USERS_RECOVER_PASSWORD,
        USERS_RESET_PASSWORD,
        USERS_VERIFY_PIN,
        USERS_REGISTER_CODE,
        USERS_GOOGLE,
        USERS_GOOGLE_START,
        USERS_GOOGLE_FINISH,
        CURRENCIES_SYNC
    )

    fun group(groupId: String) = "$GROUPS/$groupId"
    fun groupMembers(groupId: String) = "${group(groupId)}/members"
    fun groupMember(groupId: String, memberId: String) = "${groupMembers(groupId)}/$memberId"
    fun groupPaymentReview(groupId: String) = "${group(groupId)}/payment-review"
    fun settlementConfirm(settlementId: String) = "${settlement(settlementId)}/confirm"
    fun groupArchived(groupId: String) = "${group(groupId)}/archived"
    fun groupLeave(groupId: String) = "${group(groupId)}/leave"
    fun groupBalance(groupId: String) = "${group(groupId)}/balance"
    fun groupInvitation(groupId: String) = "${group(groupId)}/invitation"
    fun groupJoinPreview(code: String) = "$GROUPS_JOIN/$code"
    fun groupReminders(groupId: String) = "${group(groupId)}/reminders"
    fun groupRecurring(groupId: String) = "${group(groupId)}/recurring"
    fun recurring(id: String) = "recurring/$id"
    fun notificationsDevice(deviceId: String) = "$NOTIFICATIONS_DEVICE/$deviceId"
    /** The page of an invitation, which opens the app: it is what is shared. */
    fun invitePage(code: String) = "i/$code"
    fun activityLogs(groupId: String) = "$ACTIVITY_LOGS/$groupId"
    fun expense(id: String) = "$EXPENSES/$id"
    fun expensesDeleted(groupId: String) = "$EXPENSES/$groupId/deleted"
    fun expenseRestore(id: String) = "${expense(id)}/restore"
    fun settlement(id: String) = "$SETTLEMENTS/$id"

    fun isPublic(path: String): Boolean = publicRoutes.any { path.endsWith(it) }
}
