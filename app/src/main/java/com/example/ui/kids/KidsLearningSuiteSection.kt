package com.example.ui.kids

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.KidsAgeLevelContent
import com.example.domain.KidsOrderStep
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.CairoFont
import com.example.viewmodel.KidsOrderingFeedback

@Composable
fun KidsLearningSuiteSection(
    bookTitleAr: String,
    content: KidsAgeLevelContent,
    selectedQuizAnswers: Map<String, Int>,
    isQuizSubmitted: Boolean,
    orderingSteps: List<KidsOrderStep>,
    orderingFeedback: KidsOrderingFeedback?,
    isPracticalActivityCompleted: Boolean,
    onSelectQuizOption: (String, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onMoveOrderingStep: (Int, Int) -> Unit,
    onResetOrderingPuzzle: () -> Unit,
    onCheckOrderingPuzzle: () -> Unit,
    onCompletePracticalActivity: () -> Unit,
    onBackToCatalog: () -> Unit
) {
    var revealedQuestionIdx by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Celebration Hero Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KidsStoryPalette.SageEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, KidsStoryPalette.SageEmerald.copy(alpha = 0.38f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = KidsStoryPalette.SageEmerald,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "أحسنت! أتممت قراءة «$bookTitleAr»",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "هيا نثبّت الفائدة بالأسئلة وترتيب الأحداث والنشاط العملي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. ماذا تعلمنا؟
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = KidsStoryPalette.HoneyAmber)
                    Text(
                        "ماذا تعلمنا من القصة؟",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                content.lessonsLearned.forEach { lesson ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = KidsStoryPalette.SageEmerald,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(18.dp)
                        )
                        Text(
                            lesson,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. أسئلة الفهم والاستيعاب
        if (content.comprehensionQuestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = KidsStoryPalette.SkyLapis)
                        Text(
                            "سؤال وجواب للمناقشة مع الأسرة",
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    content.comprehensionQuestions.forEachIndexed { idx, item ->
                        val isOpen = revealedQuestionIdx == idx
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    revealedQuestionIdx = if (isOpen) null else idx
                                }
                                .testTag("kids_comprehension_$idx")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.questionAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "إظهار الإجابة",
                                        tint = KidsStoryPalette.SkyLapis
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isOpen,
                                    enter = sanctuaryEnterTransition(),
                                    exit = sanctuaryExitTransition()
                                ) {
                                    Text(
                                        "الإجابة النموذجية: ${item.suggestedAnswerAr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KidsStoryPalette.SageEmerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. اختر الإجابة الصحيحة (Interactive MCQ Quiz)
        if (content.quizQuestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = KidsStoryPalette.IndigoTwilight)
                        Text(
                            "اختر الإجابة الصحيحة",
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    content.quizQuestions.forEach { q ->
                        val chosen = selectedQuizAnswers[q.id]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                q.questionAr,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            q.options.forEachIndexed { optIdx, option ->
                                val isSelected = chosen == optIdx
                                val isRight = optIdx == q.correctIndex
                                val bgColor = when {
                                    isQuizSubmitted && isRight -> KidsStoryPalette.SageEmerald.copy(alpha = 0.18f)
                                    isQuizSubmitted && isSelected && !isRight -> KidsStoryPalette.CoralBerry.copy(alpha = 0.18f)
                                    isSelected -> KidsStoryPalette.IndigoTwilight.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                }
                                val borderColor = when {
                                    isQuizSubmitted && isRight -> KidsStoryPalette.SageEmerald
                                    isQuizSubmitted && isSelected && !isRight -> KidsStoryPalette.CoralBerry
                                    isSelected -> KidsStoryPalette.IndigoTwilight
                                    else -> Color.Transparent
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.5.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectQuizOption(q.id, optIdx) }
                                        .testTag("kids_quiz_${q.id}_$optIdx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RadioButton(selected = isSelected, onClick = null)
                                        Text(option, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        if (isQuizSubmitted && isRight) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "صحيح", tint = KidsStoryPalette.SageEmerald)
                                        }
                                    }
                                }
                            }
                            if (isQuizSubmitted) {
                                Text(
                                    "التوضيح: ${q.explanationAr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KidsStoryPalette.SageEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onSubmitQuiz,
                        enabled = selectedQuizAnswers.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("kids_submit_quiz_btn")
                    ) {
                        Text(
                            if (isQuizSubmitted) "تحديث النتيجة" else "تحقق من إجابتي",
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. نشاط تفاعلي: رتّب أحداث القصة
        if (orderingSteps.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, tint = KidsStoryPalette.HoneyAmber)
                        Text(
                            content.orderingActivityTitleAr,
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "استعمل أسهم الأعلى والأسفل لترتيب خطوات القصة بالتسلسل الصحيح:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    orderingSteps.forEachIndexed { idx, step ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kids_order_step_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = KidsStoryPalette.HoneyAmber.copy(alpha = 0.22f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "${idx + 1}",
                                            fontWeight = FontWeight.Bold,
                                            color = KidsStoryPalette.HoneyAmber
                                        )
                                    }
                                }
                                Text(
                                    step.eventAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onMoveOrderingStep(idx, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("kids_order_up_$idx")
                                ) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "تحريك لأعلى")
                                }
                                IconButton(
                                    onClick = { onMoveOrderingStep(idx, 1) },
                                    enabled = idx < orderingSteps.lastIndex,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("kids_order_down_$idx")
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "تحريك لأسفل")
                                }
                            }
                        }
                    }

                    orderingFeedback?.let { fb ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (fb.isSolvedCorrectly) KidsStoryPalette.SageEmerald.copy(alpha = 0.16f)
                            else KidsStoryPalette.HoneyAmber.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (fb.isSolvedCorrectly) "ممتاز يا بطل! الترتيب صحيح ١٠٠٪ (${fb.matchedCount}/${fb.totalCount})"
                                else "قريب جدًا! لديك ${fb.matchedCount} من أصل ${fb.totalCount} في موضعها الصحيح، حاول تعديل الباقي.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (fb.isSolvedCorrectly) KidsStoryPalette.SageEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onResetOrderingPuzzle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("kids_order_reset_btn")
                        ) {
                            Text("إعادة خلط")
                        }
                        Button(
                            onClick = onCheckOrderingPuzzle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("kids_order_check_btn")
                        ) {
                            Text("تحقق من الترتيب", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. نشاط عملي بسيط في الحياة اليومية
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = KidsStoryPalette.CoralBerry.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, KidsStoryPalette.CoralBerry.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = KidsStoryPalette.CoralBerry)
                    Text(
                        "نشاطي العملي: ${content.practicalActivity.titleAr}",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    content.practicalActivity.instructionAr,
                    fontFamily = AmiriFont,
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = onCompletePracticalActivity,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPracticalActivityCompleted) KidsStoryPalette.SageEmerald else KidsStoryPalette.CoralBerry
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("kids_complete_activity_btn")
                ) {
                    Icon(
                        if (isPracticalActivityCompleted) Icons.Default.WorkspacePremium else Icons.Default.Check,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isPracticalActivityCompleted) "أتممت النشاط ونلت: ${content.practicalActivity.rewardBadgeAr}"
                        else "نفّذت هذا النشاط الجميل!",
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onBackToCatalog,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("kids_finish_back_btn")
        ) {
            Text("العودة إلى مكتبة الحكايات لاختيار قصة جديدة", fontFamily = CairoFont, fontWeight = FontWeight.Bold)
        }
    }
}
