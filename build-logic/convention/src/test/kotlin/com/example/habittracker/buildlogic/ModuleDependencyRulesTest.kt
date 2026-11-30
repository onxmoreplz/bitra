package com.example.habittracker.buildlogic

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ModuleDependencyRulesTest {

    @Test
    fun featureMayDependOnCore() {
        assertNull(ModuleDependencyRules.violation(from = ":feature:habit-list", to = ":core:designsystem"))
    }

    @Test
    fun appMayDependOnFeatureAndCore() {
        assertNull(ModuleDependencyRules.violation(from = ":app", to = ":feature:habit-list"))
        assertNull(ModuleDependencyRules.violation(from = ":app", to = ":core:physics"))
    }

    @Test
    fun coreMayDependOnCore() {
        assertNull(ModuleDependencyRules.violation(from = ":core:data", to = ":core:model"))
    }

    @Test
    fun featureMustNotDependOnAnotherFeature() {
        assertNotNull(ModuleDependencyRules.violation(from = ":feature:habit-list", to = ":feature:habit-detail"))
    }

    @Test
    fun coreMustNotDependOnFeature() {
        assertNotNull(ModuleDependencyRules.violation(from = ":core:designsystem", to = ":feature:habit-list"))
    }

    @Test
    fun nothingMayDependOnApp() {
        assertNotNull(ModuleDependencyRules.violation(from = ":feature:habit-list", to = ":app"))
        assertNotNull(ModuleDependencyRules.violation(from = ":core:physics", to = ":app"))
    }
}
