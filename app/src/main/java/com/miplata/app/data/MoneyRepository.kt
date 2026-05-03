package com.miplata.app.data

import android.content.Context
import com.miplata.app.reminders.MoneyReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class MoneyRepository(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("mi_plata_storage", Context.MODE_PRIVATE)
    private val reminderScheduler = MoneyReminderScheduler(appContext)
    private val _movements = MutableStateFlow(loadMovements())

    val movements: Flow<List<MoneyMovement>> = _movements.asStateFlow()

    init {
        reminderScheduler.createChannel()
        _movements.value
            .filter { it.isPendingReminder() }
            .forEach(reminderScheduler::schedule)
    }

    val summary: Flow<MoneySummary> = movements.map { items ->
        val today = LocalDate.now()
        val month = today.month
        val year = today.year

        val completedItems = items.filter { it.completedAtMillis != null || it.type in completedImmediatelyTypes }
        val available = completedItems.sumOf {
            when (it.type) {
                TYPE_INCOME, TYPE_COLLECTION -> it.amountCents
                TYPE_EXPENSE, TYPE_PAYMENT -> -it.amountCents
                else -> 0
            }
        }

        val spentToday = items
            .filter { it.type == TYPE_EXPENSE && it.createdAtMillis.toLocalDate() == today }
            .sumOf { it.amountCents }

        val incomeThisMonth = items
            .filter {
                val date = it.createdAtMillis.toLocalDate()
                it.type == TYPE_INCOME && date.month == month && date.year == year
            }
            .sumOf { it.amountCents }

        val expenseThisMonth = items
            .filter {
                val date = it.createdAtMillis.toLocalDate()
                it.type == TYPE_EXPENSE && date.month == month && date.year == year
            }
            .sumOf { it.amountCents }

        MoneySummary(
            availableCents = available,
            spentTodayCents = spentToday,
            incomeThisMonthCents = incomeThisMonth,
            expenseThisMonthCents = expenseThisMonth,
            monthlyBalanceCents = incomeThisMonth - expenseThisMonth,
            pendingPaymentsCents = items
                .filter { it.type == TYPE_PAYMENT && it.completedAtMillis == null }
                .sumOf { it.amountCents },
            pendingCollectionsCents = items
                .filter { it.type == TYPE_COLLECTION && it.completedAtMillis == null }
                .sumOf { it.amountCents },
        )
    }

    fun addMovement(
        type: String,
        amountCents: Long,
        category: String,
        note: String,
        dueAtMillis: Long?,
        reminderDaysBefore: Int?,
    ) {
        val movement = MoneyMovement(
            id = System.currentTimeMillis(),
            type = type,
            amountCents = amountCents,
            category = category,
            note = note.trim(),
            dueAtMillis = dueAtMillis,
            reminderDaysBefore = reminderDaysBefore,
            completedAtMillis = if (type in completedImmediatelyTypes) System.currentTimeMillis() else null,
        )
        updateMovements { current ->
            listOf(movement) + current
        }
        if (movement.isPendingReminder()) {
            reminderScheduler.schedule(movement)
        }
    }

    fun markCompleted(id: Long) {
        updateMovements { current ->
            current.map {
                if (it.id == id) it.copy(completedAtMillis = System.currentTimeMillis()) else it
            }
        }
        reminderScheduler.cancel(id)
    }

    private fun updateMovements(transform: (List<MoneyMovement>) -> List<MoneyMovement>) {
        val updated = transform(_movements.value)
        _movements.value = updated
        saveMovements(updated)
    }

    private fun loadMovements(): List<MoneyMovement> {
        val raw = preferences.getString(KEY_MOVEMENTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                array.getJSONObject(index).toMovement()
            }
        }.getOrDefault(emptyList())
    }

    private fun saveMovements(items: List<MoneyMovement>) {
        val array = JSONArray()
        items.forEach { array.put(it.toJson()) }
        preferences.edit().putString(KEY_MOVEMENTS, array.toString()).apply()
    }

    private fun Long.toLocalDate(): LocalDate {
        return Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    private fun MoneyMovement.toJson(): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("type", type)
            .put("amountCents", amountCents)
            .put("category", category)
            .put("note", note)
            .put("createdAtMillis", createdAtMillis)
            .put("dueAtMillis", dueAtMillis)
            .put("reminderDaysBefore", reminderDaysBefore)
            .put("completedAtMillis", completedAtMillis)
    }

    private fun JSONObject.toMovement(): MoneyMovement {
        return MoneyMovement(
            id = optLong("id"),
            type = optString("type"),
            amountCents = optLong("amountCents"),
            category = optString("category"),
            note = optString("note"),
            createdAtMillis = optLong("createdAtMillis"),
            dueAtMillis = optNullableLong("dueAtMillis"),
            reminderDaysBefore = optNullableInt("reminderDaysBefore"),
            completedAtMillis = optNullableLong("completedAtMillis"),
        )
    }

    private fun JSONObject.optNullableLong(name: String): Long? {
        return if (isNull(name)) null else optLong(name)
    }

    private fun JSONObject.optNullableInt(name: String): Int? {
        return if (isNull(name)) null else optInt(name)
    }

    private fun MoneyMovement.isPendingReminder(): Boolean {
        return type in setOf(TYPE_PAYMENT, TYPE_COLLECTION) &&
            completedAtMillis == null &&
            dueAtMillis != null
    }

    private companion object {
        const val KEY_MOVEMENTS = "movements"
        val completedImmediatelyTypes = setOf(TYPE_EXPENSE, TYPE_INCOME)
    }
}
