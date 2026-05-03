package com.miplata.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miplata.app.data.MoneyMovement
import com.miplata.app.data.MoneyRepository
import com.miplata.app.data.MoneySummary
import com.miplata.app.data.TYPE_COLLECTION
import com.miplata.app.data.TYPE_EXPENSE
import com.miplata.app.data.TYPE_INCOME
import com.miplata.app.data.TYPE_PAYMENT
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MiPlataUiState(
    val summary: MoneySummary = MoneySummary(),
    val movements: List<MoneyMovement> = emptyList(),
    val selectedType: String = TYPE_EXPENSE,
)

class MiPlataViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MoneyRepository(application)

    val uiState: StateFlow<MiPlataUiState> = combine(
        repository.summary,
        repository.movements,
    ) { summary, movements ->
        MiPlataUiState(summary = summary, movements = movements.take(20))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MiPlataUiState(),
    )

    fun addMovement(
        type: String,
        amountText: String,
        category: String,
        note: String,
        dueInDaysText: String,
        reminderDaysBeforeText: String,
    ) {
        val amountCents = amountText.toAmountCents() ?: return
        val dueAtMillis = dueInDaysText.toDueAtMillis()
        val reminderDaysBefore = reminderDaysBeforeText.toIntOrNull()?.coerceAtLeast(0)
        viewModelScope.launch {
            repository.addMovement(
                type = type,
                amountCents = amountCents,
                category = category,
                note = note,
                dueAtMillis = dueAtMillis,
                reminderDaysBefore = reminderDaysBefore,
            )
        }
    }

    fun markCompleted(id: Long) {
        viewModelScope.launch {
            repository.markCompleted(id)
        }
    }

    fun categoriesFor(type: String): List<String> {
        return when (type) {
            TYPE_EXPENSE -> listOf("Comida", "Transporte", "Supermercado", "Salud", "Ropa", "Entretenimiento", "Otro")
            TYPE_INCOME -> listOf("Sueldo", "Venta", "Regalo", "Transferencia", "Otro")
            TYPE_PAYMENT -> listOf("Alquiler", "Luz", "Agua", "Internet", "Telefono", "Tarjeta", "Prestamo", "Suscripcion")
            TYPE_COLLECTION -> listOf("Sueldo pendiente", "Cliente", "Prestamo", "Venta pendiente", "Otro")
            else -> listOf("Otro")
        }
    }

    private fun String.toAmountCents(): Long? {
        val normalized = trim()
            .replace(".", "")
            .replace(",", ".")
        val amount = normalized.toBigDecimalOrNull() ?: return null
        return amount.movePointRight(2).toLong()
    }

    private fun String.toDueAtMillis(): Long? {
        val days = trim().toLongOrNull()?.coerceAtLeast(0) ?: return null
        return LocalDate.now()
            .plusDays(days)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
