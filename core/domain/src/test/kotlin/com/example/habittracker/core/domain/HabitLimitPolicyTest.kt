package com.example.habittracker.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HabitLimitPolicyTest {

    private val signedIn = Account.SignedIn("uid-1")
    private val pro = Entitlements(setOf(Feature.UNLIMITED_HABITS))

    @Test
    fun guestCanCreateOnlyTheFirstHabit() {
        val policy = HabitLimitPolicy()
        assertEquals(HabitCreation.Allowed, policy.checkCreate(0, Account.Guest, Entitlements.NONE))
        assertEquals(HabitCreation.NeedsSignIn, policy.checkCreate(1, Account.Guest, Entitlements.NONE))
    }

    @Test
    fun signedInUserHasNoLimitUntilBillingExists() {
        val policy = HabitLimitPolicy()
        assertEquals(HabitCreation.Allowed, policy.checkCreate(50, signedIn, Entitlements.NONE))
    }

    @Test
    fun signedInFreeLimitAsksForUpgradeNotSignIn() {
        val policy = HabitLimitPolicy(signedInFreeLimit = 3)
        assertEquals(HabitCreation.Allowed, policy.checkCreate(2, signedIn, Entitlements.NONE))
        assertEquals(HabitCreation.NeedsUpgrade, policy.checkCreate(3, signedIn, Entitlements.NONE))
    }

    @Test
    fun unlimitedEntitlementLiftsEveryLimit() {
        val policy = HabitLimitPolicy(signedInFreeLimit = 3)
        assertEquals(HabitCreation.Allowed, policy.checkCreate(100, signedIn, pro))
        assertEquals(null, policy.maxHabits(signedIn, pro))
    }
}
