package com.callisto.keys.core.common.security

/**
 * Immutable privacy/security assessment of the currently focused editor field.
 */
data class SensitiveFieldAssessment(
    val isPasswordOrPin: Boolean = false,
    val isPaymentField: Boolean = false,
    val isNoPersonalizedLearning: Boolean = false,
    val isNoMicrophone: Boolean = false,
    val isSensitive: Boolean = isPasswordOrPin || isPaymentField,
)
