package com.example.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable data object DashboardRoute

@Serializable data object InventoryRoute

@Serializable data object StudentsRoute

@Serializable data object HistoryRoute

@Serializable data class ComponentDetailRoute(val componentId: Long)

@Serializable data class StudentDetailRoute(val studentId: Long)

@Serializable data class IssueQrRoute(val issueLogId: Long)

@Serializable data object ReportsRoute

@Serializable data object SettingsRoute
