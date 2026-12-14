package org.tlife.electronicpolicy.feature.policy

import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyActions
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyStatus
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyType
import org.tlife.electronicpolicy.feature.policy.domain.model.sortedForCards
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal fun testPolicy(
    id: String = "P1",
    type: PolicyType = PolicyType.OL,
    status: PolicyStatus = PolicyStatus.InForce,
    start: String = "2022-12-15",
    billPayment: Boolean = true,
) = Policy(
    id = id,
    type = type,
    typeName = "ประกัน",
    plan = "แผน",
    number = "51000$id",
    certificate = null,
    insuredName = "นายสมชาย ใจดี",
    holder = null,
    coverages = emptyList(),
    sumAssured = 1_000_000.0,
    medicalLimit = null,
    startDate = start,
    endDate = "2042-12-15",
    status = status,
    billPayment = billPayment,
)

class PolicyDomainTest {
    @Test
    fun ordinaryLifePaysByBillPaymentButCannotClaim() {
        val actions = PolicyActions.of(testPolicy(type = PolicyType.OL))
        assertFalse(actions.claim)
        assertTrue(actions.changeInfo)
        assertTrue(actions.pay)
    }

    @Test
    fun accidentPolicyCanClaimChangeAndPay() {
        val actions = PolicyActions.of(testPolicy(type = PolicyType.IPA))
        assertTrue(actions.claim && actions.changeInfo && actions.pay)
    }

    @Test
    fun groupLifeClaimsButCannotChangeInfoOrPay() {
        val actions = PolicyActions.of(testPolicy(type = PolicyType.GL))
        assertTrue(actions.claim)
        assertFalse(actions.changeInfo)
        assertFalse(actions.pay)
    }

    @Test
    fun noPayActionWithoutBillPayment() {
        assertFalse(PolicyActions.of(testPolicy(billPayment = false)).pay)
    }

    @Test
    fun endedPolicyOffersNoServices() {
        val actions = PolicyActions.of(testPolicy(type = PolicyType.IPA, status = PolicyStatus.Ended))
        assertFalse(actions.claim || actions.changeInfo || actions.pay)
    }

    @Test
    fun groupTypesAreGroups() {
        assertTrue(PolicyType.GL.isGroup && PolicyType.GMRTA.isGroup)
        assertFalse(PolicyType.OL.isGroup || PolicyType.IPA.isGroup)
    }

    @Test
    fun cardsShowActiveFirstThenNewestStart() {
        val sorted =
            listOf(
                testPolicy("ended", status = PolicyStatus.Ended, start = "2024-01-01"),
                testPolicy("old", start = "2020-01-01"),
                testPolicy("new", start = "2024-06-01"),
            ).sortedForCards()
        assertEquals(listOf("new", "old", "ended"), sorted.map { it.id })
    }
}
