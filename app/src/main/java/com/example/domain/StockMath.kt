package com.example.domain

import com.example.data.entities.InventoryEntity
import com.example.domain.models.DashboardSummary
import com.example.domain.models.IssuedHolding

/**
 * Pure deterministic stock calculation rules for Inventory, Issue/Return, and Dashboard summaries.
 * Guarantees the invariant: totalQuantity == availableQuantity + issuedQuantity.
 */
object StockMath {
  sealed class StockCalcResult<out T> {
    data class Valid<T>(val value: T) : StockCalcResult<T>()

    data class Invalid(val errorMessage: String) : StockCalcResult<Nothing>()
  }

  data class StockSnapshot(
    val totalQuantity: Int,
    val availableQuantity: Int,
  ) {
    val issuedQuantity: Int
      get() = (totalQuantity - availableQuantity).coerceAtLeast(0)
  }

  data class ReturnCalc(
    val newAvailableQuantity: Int,
    val remainingOutstanding: Int,
  )

  fun isLowStock(availableQuantity: Int, lowStockThreshold: Int): Boolean =
    availableQuantity <= lowStockThreshold

  fun applyIssue(
    componentName: String,
    unit: String,
    totalQuantity: Int,
    availableQuantity: Int,
    issueQuantity: Int,
  ): StockCalcResult<StockSnapshot> {
    if (issueQuantity <= 0) {
      return StockCalcResult.Invalid("Quantity must be at least 1.")
    }
    if (availableQuantity < issueQuantity) {
      return StockCalcResult.Invalid(
        "Only $availableQuantity $unit of $componentName available."
      )
    }
    return StockCalcResult.Valid(
      StockSnapshot(
        totalQuantity = totalQuantity,
        availableQuantity = availableQuantity - issueQuantity,
      )
    )
  }

  fun applyReturn(
    totalQuantity: Int,
    availableQuantity: Int,
    originalIssuedQuantity: Int,
    alreadyReturnedQuantity: Int,
    returnQuantity: Int,
  ): StockCalcResult<ReturnCalc> {
    if (returnQuantity <= 0) {
      return StockCalcResult.Invalid("Return quantity must be at least 1.")
    }
    val outstanding = (originalIssuedQuantity - alreadyReturnedQuantity).coerceAtLeast(0)
    if (outstanding == 0) {
      return StockCalcResult.Invalid("This issue has already been fully returned.")
    }
    if (returnQuantity > outstanding) {
      return StockCalcResult.Invalid(
        "Cannot return $returnQuantity unit(s). Only $outstanding unit(s) remain outstanding."
      )
    }
    val updatedAvailable = (availableQuantity + returnQuantity).coerceAtMost(totalQuantity)
    return StockCalcResult.Valid(
      ReturnCalc(
        newAvailableQuantity = updatedAvailable,
        remainingOutstanding = outstanding - returnQuantity,
      )
    )
  }

  fun applyStockAdjustment(
    totalQuantity: Int,
    availableQuantity: Int,
    deltaTotal: Int,
    belowIssuedErrorMessage: String? = null,
  ): StockCalcResult<StockSnapshot> {
    if (deltaTotal == 0) {
      return StockCalcResult.Invalid("Adjustment amount cannot be zero.")
    }
    val newTotal = totalQuantity + deltaTotal
    val newAvailable = availableQuantity + deltaTotal
    val currentlyIssued = (totalQuantity - availableQuantity).coerceAtLeast(0)
    if (newTotal < 0 || newAvailable < 0) {
      return StockCalcResult.Invalid(
        belowIssuedErrorMessage
          ?: "Cannot reduce stock below currently issued quantity ($currentlyIssued)."
      )
    }
    return StockCalcResult.Valid(
      StockSnapshot(
        totalQuantity = newTotal,
        availableQuantity = newAvailable,
      )
    )
  }

  fun computeDashboardSummary(
    components: List<InventoryEntity>,
    activeHoldings: List<IssuedHolding>,
    studentCount: Int,
  ): DashboardSummary =
    DashboardSummary(
      totalStockUnits = components.sumOf { it.totalQuantity },
      availableStockUnits = components.sumOf { it.availableQuantity },
      totalComponentTypes = components.size,
      currentlyIssuedUnits = activeHoldings.sumOf { it.outstandingQuantity },
      lowStockCount = components.count { it.isLowStock },
      studentCount = studentCount,
    )
}
