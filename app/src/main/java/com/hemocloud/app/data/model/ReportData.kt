package com.hemocloud.app.data.model

data class ReportData(
    val totalUsers: Int = 0,
    val totalRequests: Int = 0,
    val totalInventory: Int = 0,
    val requestByStatus: Map<String, Int> = emptyMap()
)