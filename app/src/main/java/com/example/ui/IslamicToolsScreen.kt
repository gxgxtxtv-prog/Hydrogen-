package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslamicExtraData
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOrbButton
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.SanctuarySegmentItem
import com.example.ui.components.SanctuarySegmentedBar
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.ui.theme.AmiriFont
import java.text.NumberFormat
import java.util.Locale

enum class ToolsSection(val title: String) {
    NAMES_OF_ALLAH("أسماء الله الحسنى"),
    HIJRI_CALENDAR("التقويم الهجري"),
    ZAKAT_CALCULATOR("حاسبة الزكاة")
}

private val ToolsSectionSaver = Saver<ToolsSection, String>(
    save = { it.name },
    restore = { name -> ToolsSection.entries.firstOrNull { it.name == name } ?: ToolsSection.NAMES_OF_ALLAH }
)

@Composable
fun IslamicToolsScreen(
    initialSection: ToolsSection = ToolsSection.NAMES_OF_ALLAH,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)
    var activeSection by rememberSaveable(stateSaver = ToolsSectionSaver) { mutableStateOf(initialSection) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            SanctuaryScreenHeader(
                title = "الأدوات الإسلامية",
                subtitle = "أسماء الله الحسنى • التقويم الهجري • حساب الزكاة",
                onBackClick = onNavigateBack,
                backTestTag = "tools_back_btn",
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            SanctuarySegmentedBar(
                items = ToolsSection.entries.map { section ->
                    SanctuarySegmentItem(
                        value = section,
                        label = section.title,
                        testTag = "tools_tab_${section.name}"
                    )
                },
                selected = activeSection,
                onSelect = { activeSection = it },
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (activeSection) {
                ToolsSection.NAMES_OF_ALLAH -> NamesOfAllahSection()
                ToolsSection.HIJRI_CALENDAR -> HijriCalendarSection()
                ToolsSection.ZAKAT_CALCULATOR -> ZakatCalculatorSection()
            }
        }
    }
}

@Composable
private fun NamesOfAllahSection() {
    var search by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val filtered = remember(search) {
        if (search.isBlank()) IslamicExtraData.namesOfAllah
        else IslamicExtraData.namesOfAllah.filter {
            it.name.contains(search.trim()) ||
                it.meaning.contains(search.trim()) ||
                it.number.toString() == search.trim()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SanctuarySearchField(
            value = search,
            onValueChange = { search = it },
            placeholder = "ابحث في أسماء الله الحسنى...",
            modifier = Modifier.padding(horizontal = 20.dp),
            testTag = "names_search_input"
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(filtered, key = { _, item -> item.number }) { index, item ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            ),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${item.number}",
                                    style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.name,
                                fontFamily = AmiriFont,
                                fontSize = 25.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                item.meaning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SanctuaryOrbButton(
                            icon = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            containerColor = MaterialTheme.colorScheme.surface,
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "من أسماء الله الحسنى: ${item.name}\nالمعنى: ${item.meaning}")
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة"))
                            }
                        )
                    }
                    if (index < filtered.lastIndex) {
                        SanctuaryHairlineDivider(insetStart = 56.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HijriCalendarSection() {
    val summary = remember { IslamicExtraData.getCurrentHijriMonthSummary() }
    val headers = listOf("سبت", "أحد", "إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SanctuaryOutlinedGroup(cornerRadius = 20.dp) {
            Column(
                modifier = Modifier
                    .islamicGeometricWatermark(MaterialTheme.colorScheme.secondary, lineAlpha = 0.045f)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        summary.monthTitle,
                        fontFamily = AmiriFont,
                        fontSize = 24.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            "الأيام البيض: ١٣-١٤-١٥",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEach { dayName ->
                        Text(
                            dayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val totalSlots = summary.startDayOffset + summary.days.size
                val rows = (totalSlots + 6) / 7
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c - summary.startDayOffset
                            if (idx in summary.days.indices) {
                                val cell = summary.days[idx]
                                val bg = when {
                                    cell.isToday -> MaterialTheme.colorScheme.primary
                                    cell.isWhiteDay -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> Color.Transparent
                                }
                                val fg = when {
                                    cell.isToday -> MaterialTheme.colorScheme.onPrimary
                                    cell.isWhiteDay -> MaterialTheme.colorScheme.secondary
                                    cell.isFriday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .then(
                                            if (cell.isWhiteDay && !cell.isToday) Modifier.border(
                                                1.dp,
                                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                                                CircleShape
                                            ) else Modifier
                                        )
                                ) {
                                    Text(
                                        "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                                        fontWeight = if (cell.isToday || cell.isWhiteDay) FontWeight.Bold else FontWeight.Normal,
                                        color = fg
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }

        SanctuarySectionTitle(title = "سنن الصيام والعبادات الشهرية")
        SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendRow("الأيام البيض (١٣، ١٤، ١٥)", "صيام ثلاثة أيام من كل شهر يعدل صيام الدهر كله.")
                SanctuaryHairlineDivider()
                LegendRow("صيام الإثنين والخميس", "تُعرض فيهما الأعمال على الله، وأحب النبي ﷺ أن يُعرض عمله وهو صائم.")
                SanctuaryHairlineDivider()
                LegendRow("يوم الجمعة", "الإكثار من الصلاة على النبي ﷺ وقراءة سورة الكهف وتحرّي ساعة الإجابة.")
            }
        }
    }
}

@Composable
private fun LegendRow(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ZakatCalculatorSection() {
    var cashStr by rememberSaveable { mutableStateOf("") }
    var goldGramsStr by rememberSaveable { mutableStateOf("") }
    var goldPriceStr by rememberSaveable { mutableStateOf("350") }
    var investmentsStr by rememberSaveable { mutableStateOf("") }
    var debtsStr by rememberSaveable { mutableStateOf("") }

    val cash = cashStr.toDoubleOrNull() ?: 0.0
    val goldGrams = goldGramsStr.toDoubleOrNull() ?: 0.0
    val goldPrice = goldPriceStr.toDoubleOrNull() ?: 0.0
    val investments = investmentsStr.toDoubleOrNull() ?: 0.0
    val debts = debtsStr.toDoubleOrNull() ?: 0.0

    val nisabValue = 85.0 * goldPrice
    val totalWealth = (cash + (goldGrams * goldPrice) + investments - debts).coerceAtLeast(0.0)
    val isZakatDue = goldPrice > 0.0 && totalWealth >= nisabValue
    val zakatAmount = if (isZakatDue) totalWealth * 0.025 else 0.0
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 2 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SanctuaryOutlinedGroup(
            cornerRadius = 20.dp,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .islamicGeometricWatermark(MaterialTheme.colorScheme.secondary, lineAlpha = 0.08f)
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "الزكاة المستحقة (٢.٥٪)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    formatter.format(zakatAmount),
                    fontFamily = AmiriFont,
                    fontSize = 38.sp,
                    lineHeight = 54.sp,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (totalWealth == 0.0) "أدخل مدخراتك لحساب النصاب والزكاة"
                    else if (isZakatDue) "بلغ المال النصاب (${formatter.format(nisabValue)}) • تجب الزكاة إذا حال الحول"
                    else "صافي المال (${formatter.format(totalWealth)}) أقل من نصاب ٨٥ جم ذهب (${formatter.format(nisabValue)})",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        ZakatInputField("السيولة النقدية والحسابات البنكية", cashStr, { cashStr = it }, "مثال: 50000", "zakat_cash_input")
        ZakatInputField("وزن الذهب المدخر (بالجرام)", goldGramsStr, { goldGramsStr = it }, "مثال: 40")
        ZakatInputField("سعر جرام الذهب عيار ٢١ (بعملتك)", goldPriceStr, { goldPriceStr = it }, "مثال: 350")
        ZakatInputField("الأسهم وعروض التجارة", investmentsStr, { investmentsStr = it }, "مثال: 10000")
        ZakatInputField("الديون المستحقة عليك (تُخصم)", debtsStr, { debtsStr = it }, "مثال: 2000")
    }
}

@Composable
private fun ZakatInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.all { it.isDigit() || it == '.' }) onValueChange(input)
        },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
    )
}
