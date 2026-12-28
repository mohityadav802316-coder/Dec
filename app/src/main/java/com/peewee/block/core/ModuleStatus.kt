package com.peewee.block.core

enum class FeatureState(val label: String) {
    IMPLEMENTED("IMPLEMENTED"),
    PARTIALLY_IMPLEMENTED("PARTIALLY IMPLEMENTED"),
    NOT_IMPLEMENTED("NOT IMPLEMENTED")
}

data class SecurityModuleInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val featureState: FeatureState,
    val isHealthy: Boolean,
    val statusBadge: String,
    val route: String
)
