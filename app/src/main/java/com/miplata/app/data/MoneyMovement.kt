package com.miplata.app.data

const val TYPE_EXPENSE = "expense"
const val TYPE_INCOME = "income"
const val TYPE_PAYMENT = "payment"
const val TYPE_COLLECTION = "collection"

data class MoneyMovement(
    val id: Long = 0,
    val type: String,
    val amountCents: Long,
    val category: String,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val dueAtMillis: Long? = null,
    val reminderDaysBefore: Int? = null,
    val completedAtMillis: Long? = null,
)

data class MoneySummary(
    val availableCents: Long = 0,
    val spentTodayCents: Long = 0,
    val incomeThisMonthCents: Long = 0,
    val expenseThisMonthCents: Long = 0,
    val monthlyBalanceCents: Long = 0,
    val pendingPaymentsCents: Long = 0,
    val pendingCollectionsCents: Long = 0,
)
