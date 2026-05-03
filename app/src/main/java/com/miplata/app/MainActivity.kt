package com.miplata.app

import android.Manifest
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.miplata.app.BuildConfig
import com.miplata.app.data.MoneyMovement
import com.miplata.app.data.MoneySummary
import com.miplata.app.data.TYPE_COLLECTION
import com.miplata.app.data.TYPE_EXPENSE
import com.miplata.app.data.TYPE_INCOME
import com.miplata.app.data.TYPE_PAYMENT
import com.miplata.app.monetization.MonetizationState
import com.miplata.app.ui.theme.BlueSoft
import com.miplata.app.ui.theme.GreenPrimary
import com.miplata.app.ui.theme.GreenSoft
import com.miplata.app.ui.theme.MiPlataTheme
import com.miplata.app.ui.theme.Muted
import com.miplata.app.ui.theme.OrangeSoft
import com.miplata.app.ui.theme.RedSoft
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        if (BuildConfig.ADS_ENABLED) {
            MobileAds.initialize(this)
        }
        setContent {
            MiPlataTheme {
                val viewModel = viewModel<MiPlataViewModel>()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                MiPlataApp(
                    uiState = uiState,
                    categoriesFor = viewModel::categoriesFor,
                    onAddMovement = viewModel::addMovement,
                    onMarkCompleted = viewModel::markCompleted,
                )
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                1001,
            )
        }
    }
}

@Composable
fun MiPlataApp(
    uiState: MiPlataUiState,
    categoriesFor: (String) -> List<String>,
    onAddMovement: (String, String, String, String, String, String) -> Unit,
    onMarkCompleted: (Long) -> Unit,
    monetizationState: MonetizationState = MonetizationState(),
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        bottomBar = {
            if (monetizationState.shouldShowAds) {
                AdSpace()
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { Header() }
            item { SummaryGrid(uiState.summary) }
            item { StatsSection(uiState.summary, uiState.movements) }
            item {
                MovementForm(
                    categoriesFor = categoriesFor,
                    onAddMovement = onAddMovement,
                )
            }
            item { SectionTitle("Ultimos movimientos") }
            items(uiState.movements, key = { it.id }) { movement ->
                MovementRow(
                    movement = movement,
                    onMarkCompleted = onMarkCompleted,
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Mi Plata",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Tu dinero de todos los dias, claro y sin vueltas.",
            color = Muted,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun SummaryGrid(summary: MoneySummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryCard(
            title = "Disponible",
            value = summary.availableCents.toMoney(),
            color = GreenSoft,
            icon = Icons.Default.Savings,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Gastado hoy",
                value = summary.spentTodayCents.toMoney(),
                color = RedSoft,
                icon = Icons.Default.ShoppingCart,
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Ingreso mensual",
                value = summary.incomeThisMonthCents.toMoney(),
                color = BlueSoft,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Gasto mensual",
                value = summary.expenseThisMonthCents.toMoney(),
                color = RedSoft,
                icon = Icons.AutoMirrored.Filled.TrendingDown,
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Balance del mes",
                value = summary.monthlyBalanceCents.toMoney(),
                color = if (summary.monthlyBalanceCents >= 0) GreenSoft else RedSoft,
                icon = Icons.Default.AccountBalanceWallet,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Por pagar",
                value = summary.pendingPaymentsCents.toMoney(),
                color = OrangeSoft,
                icon = Icons.Default.TaskAlt,
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Por cobrar",
                value = summary.pendingCollectionsCents.toMoney(),
                color = GreenSoft,
                icon = Icons.Default.CheckCircle,
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = GreenPrimary)
            Text(text = title, color = Muted, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StatsSection(
    summary: MoneySummary,
    movements: List<MoneyMovement>,
) {
    val topExpenseCategory = movements
        .filter { it.type == TYPE_EXPENSE && it.createdAtMillis.isThisMonth() }
        .groupBy { it.category }
        .maxByOrNull { (_, items) -> items.sumOf { it.amountCents } }
        ?.key ?: "Sin gastos"

    val nextDue = movements
        .filter { it.completedAtMillis == null && it.dueAtMillis != null }
        .minByOrNull { it.dueAtMillis ?: Long.MAX_VALUE }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitle("Estadisticas simples")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatPill(
                    modifier = Modifier.weight(1f),
                    title = "Mas gastado",
                    value = topExpenseCategory,
                    icon = Icons.Default.ShoppingCart,
                )
                StatPill(
                    modifier = Modifier.weight(1f),
                    title = "Resultado",
                    value = if (summary.monthlyBalanceCents >= 0) "Vas bien" else "Ojo gastos",
                    icon = Icons.Default.AccountBalanceWallet,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatPill(
                    modifier = Modifier.weight(1f),
                    title = "Proximo aviso",
                    value = nextDue?.dueAtMillis?.toShortDate() ?: "Sin avisos",
                    icon = Icons.Default.Event,
                )
                StatPill(
                    modifier = Modifier.weight(1f),
                    title = "Movimientos",
                    value = movements.size.toString(),
                    icon = Icons.Default.Paid,
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(GreenSoft, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = GreenPrimary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = title, color = Muted, style = MaterialTheme.typography.bodySmall)
            Text(text = value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MovementForm(
    categoriesFor: (String) -> List<String>,
    onAddMovement: (String, String, String, String, String, String) -> Unit,
) {
    var selectedType by rememberSaveable { mutableStateOf(TYPE_EXPENSE) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var dueInDays by rememberSaveable { mutableStateOf("") }
    var reminderDaysBefore by rememberSaveable { mutableStateOf("1") }
    var selectedCategory by rememberSaveable { mutableStateOf(categoriesFor(TYPE_EXPENSE).first()) }
    val isScheduledMovement = selectedType in listOf(TYPE_PAYMENT, TYPE_COLLECTION)

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionTitle("Cargar movimiento")
            TypeSelector(
                selectedType = selectedType,
                onSelected = {
                    selectedType = it
                    selectedCategory = categoriesFor(it).first()
                },
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monto") },
                placeholder = { Text("Ej: 2500") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
            CategorySelector(
                categories = categoriesFor(selectedType),
                selectedCategory = selectedCategory,
                onSelected = { selectedCategory = it },
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nota opcional") },
                placeholder = { Text("Ej: cena, cuota, cliente") },
                singleLine = true,
            )
            if (isScheduledMovement) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = dueInDays,
                        onValueChange = { dueInDays = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Vence en dias") },
                        placeholder = { Text("Ej: 7") },
                        leadingIcon = {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = reminderDaysBefore,
                        onValueChange = { reminderDaysBefore = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Avisar antes") },
                        placeholder = { Text("Ej: 1") },
                        leadingIcon = {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                Text(
                    text = "Ejemplo: si vence en 7 dias y avisas 2 dias antes, Mi Plata te avisa en 5 dias.",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                onClick = {
                    onAddMovement(selectedType, amount, selectedCategory, note, dueInDays, reminderDaysBefore)
                    amount = ""
                    note = ""
                    dueInDays = ""
                },
            ) {
                Text("Guardar")
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun TypeSelector(
    selectedType: String,
    onSelected: (String) -> Unit,
) {
    val options = listOf(
        ActionOption(TYPE_EXPENSE, "Gasto", Icons.Default.ShoppingCart),
        ActionOption(TYPE_INCOME, "Ingreso", Icons.Default.Paid),
        ActionOption(TYPE_PAYMENT, "Pago", Icons.Default.TaskAlt),
        ActionOption(TYPE_COLLECTION, "Cobro", Icons.Default.CheckCircle),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val selected = selectedType == option.type
            if (selected) {
                Button(onClick = { onSelected(option.type) }) {
                    Icon(option.icon, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(option.label)
                }
            } else {
                OutlinedButton(onClick = { onSelected(option.type) }) {
                    Icon(option.icon, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(option.label)
                }
            }
        }
    }
}

private data class ActionOption(
    val type: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CategorySelector(
    categories: List<String>,
    selectedCategory: String,
    onSelected: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            if (category == selectedCategory) {
                Button(onClick = { onSelected(category) }) {
                    Text(category)
                }
            } else {
                OutlinedButton(onClick = { onSelected(category) }) {
                    Text(category)
                }
            }
        }
    }
}

@Composable
private fun MovementRow(
    movement: MoneyMovement,
    onMarkCompleted: (Long) -> Unit,
) {
    val isPending = movement.type in listOf(TYPE_PAYMENT, TYPE_COLLECTION) && movement.completedAtMillis == null
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movement.category,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = movement.label(),
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (movement.note.isNotBlank()) {
                    Text(text = movement.note, color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                if (movement.dueAtMillis != null) {
                    Text(
                        text = "Vence: ${movement.dueAtMillis.toShortDate()} · Aviso: ${movement.reminderDaysBefore ?: 0} dia(s) antes",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = movement.signedAmount(),
                    color = movement.amountColor(),
                    fontWeight = FontWeight.Bold,
                )
                if (isPending) {
                    OutlinedButton(onClick = { onMarkCompleted(movement.id) }) {
                        Text(if (movement.type == TYPE_PAYMENT) "Pague" else "Cobre")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun AdSpace() {
    if (BuildConfig.ADMOB_BANNER_AD_UNIT_ID.isBlank()) {
        return
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(GreenSoft),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BuildConfig.ADMOB_BANNER_AD_UNIT_ID
                loadAd(AdRequest.Builder().build())
            }
        },
    )
}

private fun MoneyMovement.label(): String {
    return when (type) {
        TYPE_EXPENSE -> "Gasto"
        TYPE_INCOME -> "Ingreso"
        TYPE_PAYMENT -> if (completedAtMillis == null) "Pago pendiente" else "Pago realizado"
        TYPE_COLLECTION -> if (completedAtMillis == null) "Cobro pendiente" else "Cobro recibido"
        else -> "Movimiento"
    }
}

private fun MoneyMovement.signedAmount(): String {
    val prefix = when (type) {
        TYPE_EXPENSE, TYPE_PAYMENT -> "-"
        else -> "+"
    }
    return prefix + amountCents.toMoney()
}

private fun MoneyMovement.amountColor(): Color {
    return when (type) {
        TYPE_EXPENSE, TYPE_PAYMENT -> Color(0xFFC44D3A)
        else -> GreenPrimary
    }
}

private fun Long.toMoney(): String {
    val format = NumberFormat.getCurrencyInstance(Locale("es", "AR"))
    return format.format(this / 100.0)
}

private fun Long.toShortDate(): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM", Locale("es", "AR"))
    return Instant.ofEpochMilli(this)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(formatter)
}

private fun Long.isThisMonth(): Boolean {
    val date = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return date.month == today.month && date.year == today.year
}

@Preview(showBackground = true)
@Composable
private fun MiPlataPreview() {
    MiPlataTheme {
        MiPlataApp(
            uiState = MiPlataUiState(
                summary = MoneySummary(
                    availableCents = 152_000,
                    spentTodayCents = 15_500,
                    incomeThisMonthCents = 420_000,
                    expenseThisMonthCents = 115_000,
                    monthlyBalanceCents = 305_000,
                    pendingPaymentsCents = 80_000,
                    pendingCollectionsCents = 65_000,
                ),
            ),
            categoriesFor = { listOf("Comida", "Transporte", "Supermercado") },
            onAddMovement = { _, _, _, _, _, _ -> },
            onMarkCompleted = {},
        )
    }
}
