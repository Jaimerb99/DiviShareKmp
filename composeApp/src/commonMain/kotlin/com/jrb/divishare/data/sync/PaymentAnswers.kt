package com.jrb.divishare.data.sync

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.SettlementRepository
import kotlinx.coroutines.flow.first

enum class PaymentAnswer { DONE, /** It was answered before, here or in another device. */ ALREADY_ANSWERED, FAILED }

/** Answering from a notification whether a payment has arrived, without opening the app. */
class PaymentAnswers(private val settlements: SettlementRepository, private val refresher: CacheRefresher) {

    suspend fun answer(groupId: String, paymentId: String, hasArrived: Boolean): PaymentAnswer {
        // The notification may be hours old, and saying that it has not arrived deletes it: first, how it is now
        if (refresher.refreshGroupData(listOf(groupId)) is DiviResult.Error) return PaymentAnswer.FAILED
        val payment = settlements.observeSettlements(groupId).first().firstOrNull { it.id == paymentId }
        if (payment?.isPending != true) return PaymentAnswer.ALREADY_ANSWERED
        val result = if (hasArrived) settlements.confirmSettlement(paymentId) else settlements.deleteSettlement(paymentId)
        return if (result is DiviResult.Success) PaymentAnswer.DONE else PaymentAnswer.FAILED
    }
}
