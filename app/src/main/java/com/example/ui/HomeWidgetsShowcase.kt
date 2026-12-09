package com.example.ui

import android.appwidget.AppWidgetProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.luxurySpecularBorder
import com.example.widget.AzkarDailyWidgetProvider
import com.example.widget.HidayatWidgetUpdater
import com.example.widget.PrayerTimesWidgetProvider
import com.example.widget.QuickActionsWidgetProvider
import kotlinx.coroutines.launch

private data class WidgetItemSpec(
    val id: String,
    val titleAr: String,
    val sizeLabel: String,
    val descriptionAr: String,
    val previewLine: String,
    val providerClass: Class<out AppWidgetProvider>
)

private val homeWidgetSpecs = listOf(
    WidgetItemSpec(
        id = "prayer",
        titleAr = "ويدجت مواقيت الصلاة والأذان",
        sizeLabel = "٤ × ٢",
        descriptionAr = "يعرض الصلوات الخمس، الصلاة القادمة، العداد المتبقي، وحالة التنبيه المسبق والمؤذن",
        previewLine = "مكة المكرمة • القادمة: العصر 03:35 م • الفجر | الظهر | العصر | المغرب | العشاء",
        providerClass = PrayerTimesWidgetProvider::class.java
    ),
    WidgetItemSpec(
        id = "azkar",
        titleAr = "ويدجت إشراقة وذكر اليوم",
        sizeLabel = "٤ × ١",
        descriptionAr = "يتجدد تلقائيًا بآية قرآنية وذكر الصباح أو المساء أو النوم حسب وقتك",
        previewLine = "«أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ» • سورة الرعد",
        providerClass = AzkarDailyWidgetProvider::class.java
    ),
    WidgetItemSpec(
        id = "quick",
        titleAr = "ويدجت الاختصارات السريعة",
        sizeLabel = "٤ × ١",
        descriptionAr = "أزرار سريعة لفتح الأذان والمصحف المصور والأذكار والقبلة مباشرة",
        previewLine = "الأذان  •  المصحف  •  الأذكار  •  القبلة",
        providerClass = QuickActionsWidgetProvider::class.java
    )
)

@Composable
fun HomeWidgetsShowcaseSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "أضف ويدجات هداية إلى الشاشة الرئيسية لهاتفك لمتابعة المواقيت والأذكار دون فتح التطبيق:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        homeWidgetSpecs.forEach { spec ->
            SanctuarySurfaceCard(
                cornerRadius = 20.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.testTag("widget_spec_${spec.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                spec.titleAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                spec.sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        spec.descriptionAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Mini Sanctuary Preview Strip matching Velvet Midnight Slate & Brass
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0B1214), Color(0xFF12352E))
                                ),
                                RoundedCornerShape(14.dp)
                            )
                            .luxurySpecularBorder(cornerRadius = 14.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            spec.previewLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF2EFE9),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                HidayatWidgetUpdater.updateAllWidgets(context)
                            }
                            val pinned = HidayatWidgetUpdater.requestPinWidget(context, spec.providerClass)
                            feedback = if (pinned) {
                                "تم إرسال طلب تثبيت «${spec.titleAr}» إلى الشاشة الرئيسية"
                            } else {
                                "لإضافة الويدجت: اضغط مطولًا على مساحة فارغة بالشاشة الرئيسية ← الويدجات (Widgets) ← هداية"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pin_widget_${spec.id}")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.AddToHomeScreen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة للشاشة الرئيسية", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (feedback != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    feedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeWidgetsBottomSheet(
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "الويدجات العامة للشاشة الرئيسية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            HomeWidgetsShowcaseSection()
        }
    }
}
