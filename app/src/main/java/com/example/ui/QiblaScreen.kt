package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.LocationHelper
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.ReadexProFont
import com.example.viewmodel.QiblaViewModel
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    onNavigateBack: (() -> Unit)? = null,
    qiblaViewModel: QiblaViewModel = viewModel()
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val uiState by qiblaViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var locationNotice by rememberSaveable { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = LocationHelper.getBestLastKnownLocation(context)
            if (loc != null) {
                qiblaViewModel.updateCoordinatesFromGps(loc.latitude, loc.longitude)
                locationNotice = "تم تحديث إحداثياتك بنجاح"
            } else {
                locationNotice = "تعذر الحصول على إشارة GPS حاليًا، يمكنك اختيار المدينة من الإعدادات"
            }
        } else {
            locationNotice = "لم يتم منح إذن الموقع؛ يتم الحساب بناءً على المدينة المختارة"
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            hasSensor = false
            onDispose { }
        } else {
            hasSensor = true
            val accelReading = FloatArray(3)
            val magnetReading = FloatArray(3)
            var hasAccel = false
            var hasMagnet = false
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var smoothedAzimuth = 0f
            var lastEmittedAzimuth = -1000f
            var isRegistered = false

            fun smoothAngle(current: Float, target: Float): Float {
                val diff = ((target - current + 540f) % 360f) - 180f
                return (current + diff * 0.18f + 360f) % 360f
            }

            fun publishIfMoved(candidate: Float) {
                val delta = abs(((candidate - lastEmittedAzimuth + 540f) % 360f) - 180f)
                if (delta >= 0.35f) {
                    lastEmittedAzimuth = candidate
                    azimuthDeg = candidate
                }
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()).toFloat()) + 360f) % 360f
                            smoothedAzimuth = smoothAngle(smoothedAzimuth, deg)
                            publishIfMoved(smoothedAzimuth)
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, accelReading, 0, 3)
                            hasAccel = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, magnetReading, 0, 3)
                            hasMagnet = true
                        }
                    }
                    if (rotationSensor == null && hasAccel && hasMagnet) {
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()).toFloat()) + 360f) % 360f
                            smoothedAzimuth = smoothAngle(smoothedAzimuth, deg)
                            publishIfMoved(smoothedAzimuth)
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            fun registerSensors() {
                if (isRegistered) return
                isRegistered = true
                if (rotationSensor != null) {
                    sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
                } else {
                    sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                    sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
                }
            }

            fun unregisterSensors() {
                if (!isRegistered) return
                isRegistered = false
                sensorManager.unregisterListener(listener)
            }

            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                registerSensors()
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> registerSensors()
                    Lifecycle.Event.ON_PAUSE -> unregisterSensors()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregisterSensors()
            }
        }
    }

    val angleDelta = remember(azimuthDeg, uiState.qiblaBearing) {
        val raw = abs(uiState.qiblaBearing - azimuthDeg) % 360f
        if (raw > 180f) 360f - raw else raw
    }
    val isAligned = hasSensor && angleDelta <= 5f

    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline
    val errorColor = MaterialTheme.colorScheme.error

    val reducedMotion = rememberReducedMotionEnabled()
    val colorMotionMs = sanctuaryMotionMillis(180)
    val ringColor by animateColorAsState(
        targetValue = if (isAligned) primaryColor else goldColor,
        animationSpec = tween(colorMotionMs),
        label = "qiblaRingColor"
    )
    val animatedDialRotation by animateFloatAsState(
        targetValue = -azimuthDeg,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.88f, stiffness = 420f),
        label = "dialRotation"
    )

    val cardinals = remember {
        listOf(0f to "ش", 90f to "ق", 180f to "ج", 270f to "غ")
    }

    val onGpsClick: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val loc = LocationHelper.getBestLastKnownLocation(context)
            if (loc != null) {
                qiblaViewModel.updateCoordinatesFromGps(loc.latitude, loc.longitude)
                locationNotice = "تم التحديث بموقعك الحالي"
            } else {
                locationNotice = "تعذر تحديد GPS الآن، تأكد من تفعيل الموقع"
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideLandscape = maxWidth >= 600.dp
        val isShortLandscape = maxHeight < 520.dp
        val dialDiameter = if (isWideLandscape) {
            minOf(296.dp, (maxHeight - 100.dp).coerceAtLeast(188.dp))
        } else {
            312.dp
        }
        val canvasDiameter = dialDiameter - 24.dp

        if (isWideLandscape) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = if (isShortLandscape) 8.dp else 14.dp)
            ) {
                SanctuaryScreenHeader(
                    title = "اتجاه القبلة",
                    subtitle = "رصد فلكي دقيق نحو المسجد الحرام",
                    onBackClick = onNavigateBack,
                    backTestTag = "qibla_back_btn"
                )
                Spacer(modifier = Modifier.height(if (isShortLandscape) 8.dp else 14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        QiblaAstrolabeDial(
                            dialDiameter = dialDiameter,
                            canvasDiameter = canvasDiameter,
                            ringColor = ringColor,
                            isAligned = isAligned,
                            surfaceColor = surfaceColor,
                            outlineColor = outlineColor,
                            goldColor = goldColor,
                            errorColor = errorColor,
                            onSurfaceColor = onSurfaceColor,
                            primaryColor = primaryColor,
                            hasSensor = hasSensor,
                            animatedDialRotation = animatedDialRotation,
                            qiblaBearing = uiState.qiblaBearing,
                            cardinals = cardinals,
                            textMeasurer = textMeasurer
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QiblaLocationCard(
                            cityName = uiState.cityName,
                            goldColor = goldColor,
                            primaryColor = primaryColor,
                            onSurfaceColor = onSurfaceColor,
                            onGpsClick = onGpsClick
                        )
                        if (locationNotice != null) {
                            Text(
                                locationNotice!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = goldColor,
                                textAlign = TextAlign.Center
                            )
                        }
                        QiblaTelemetryCard(
                            isAligned = isAligned,
                            hasSensor = hasSensor,
                            primaryColor = primaryColor,
                            goldColor = goldColor,
                            surfaceColor = surfaceColor,
                            onSurfaceColor = onSurfaceColor,
                            outlineColor = outlineColor,
                            qiblaBearing = uiState.qiblaBearing,
                            distanceKm = uiState.distanceKm,
                            azimuthDeg = azimuthDeg
                        )
                        if (!hasSensor) {
                            Text(
                                "يمكنك الاعتماد على زاوية القبلة (${uiState.qiblaBearing.roundToInt()}° شرق الشمال الحقيقي) عند استخدام بوصلة خارجية.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SanctuaryScreenHeader(
                    title = "اتجاه القبلة",
                    subtitle = "رصد فلكي دقيق نحو المسجد الحرام",
                    onBackClick = onNavigateBack,
                    backTestTag = "qibla_back_btn"
                )

                Spacer(modifier = Modifier.height(14.dp))

                QiblaLocationCard(
                    cityName = uiState.cityName,
                    goldColor = goldColor,
                    primaryColor = primaryColor,
                    onSurfaceColor = onSurfaceColor,
                    onGpsClick = onGpsClick
                )

                if (locationNotice != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        locationNotice!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = goldColor,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                QiblaAstrolabeDial(
                    dialDiameter = dialDiameter,
                    canvasDiameter = canvasDiameter,
                    ringColor = ringColor,
                    isAligned = isAligned,
                    surfaceColor = surfaceColor,
                    outlineColor = outlineColor,
                    goldColor = goldColor,
                    errorColor = errorColor,
                    onSurfaceColor = onSurfaceColor,
                    primaryColor = primaryColor,
                    hasSensor = hasSensor,
                    animatedDialRotation = animatedDialRotation,
                    qiblaBearing = uiState.qiblaBearing,
                    cardinals = cardinals,
                    textMeasurer = textMeasurer
                )

                Spacer(modifier = Modifier.height(18.dp))

                QiblaTelemetryCard(
                    isAligned = isAligned,
                    hasSensor = hasSensor,
                    primaryColor = primaryColor,
                    goldColor = goldColor,
                    surfaceColor = surfaceColor,
                    onSurfaceColor = onSurfaceColor,
                    outlineColor = outlineColor,
                    qiblaBearing = uiState.qiblaBearing,
                    distanceKm = uiState.distanceKm,
                    azimuthDeg = azimuthDeg
                )

                if (!hasSensor) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "يمكنك الاعتماد على زاوية القبلة (${uiState.qiblaBearing.roundToInt()}° شرق الشمال الحقيقي) عند استخدام بوصلة خارجية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QiblaLocationCard(
    cityName: String,
    goldColor: Color,
    primaryColor: Color,
    onSurfaceColor: Color,
    onGpsClick: () -> Unit
) {
    SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = goldColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        "الموقع المعتمد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        cityName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onGpsClick)
                    .testTag("qibla_gps_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "تحديد GPS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun QiblaAstrolabeDial(
    dialDiameter: androidx.compose.ui.unit.Dp,
    canvasDiameter: androidx.compose.ui.unit.Dp,
    ringColor: Color,
    isAligned: Boolean,
    surfaceColor: Color,
    outlineColor: Color,
    goldColor: Color,
    errorColor: Color,
    onSurfaceColor: Color,
    primaryColor: Color,
    hasSensor: Boolean,
    animatedDialRotation: Float,
    qiblaBearing: Float,
    cardinals: List<Pair<Float, String>>,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(dialDiameter)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isAligned) 0.28f else 0.14f),
                        Color.Transparent
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.size(canvasDiameter)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = surfaceColor,
                radius = radius - 8.dp.toPx()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isAligned) 0.14f else 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius - 8.dp.toPx()
            )

            drawCircle(
                color = outlineColor.copy(alpha = 0.28f),
                radius = radius - 48.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = goldColor.copy(alpha = 0.20f),
                radius = radius - 78.dp.toPx(),
                style = Stroke(width = 0.8.dp.toPx())
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        ringColor,
                        goldColor.copy(alpha = 0.65f),
                        ringColor
                    )
                ),
                radius = radius - 4.dp.toPx(),
                style = Stroke(width = if (isAligned) 4.2.dp.toPx() else 2.2.dp.toPx())
            )

            val notchPath = Path().apply {
                moveTo(center.x, 0f)
                lineTo(center.x - 6.dp.toPx(), 10.dp.toPx())
                lineTo(center.x + 6.dp.toPx(), 10.dp.toPx())
                close()
            }
            drawPath(path = notchPath, color = ringColor)

            rotate(degrees = if (hasSensor) animatedDialRotation else 0f, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 15 == 0
                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                    val outerR = radius - 12.dp.toPx()
                    val innerR = outerR - when {
                        isCardinal -> 14.dp.toPx()
                        isMajor -> 8.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    drawLine(
                        color = when {
                            deg == 0 -> errorColor
                            isCardinal -> goldColor
                            isMajor -> onSurfaceColor.copy(alpha = 0.45f)
                            else -> onSurfaceColor.copy(alpha = 0.16f)
                        },
                        start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerR * cos(rad)).toFloat(),
                            center.y + (outerR * sin(rad)).toFloat()
                        ),
                        strokeWidth = when {
                            isCardinal -> 2.6.dp.toPx()
                            isMajor -> 1.5.dp.toPx()
                            else -> 0.8.dp.toPx()
                        },
                        cap = StrokeCap.Round
                    )
                }

                cardinals.forEach { (deg, glyph) ->
                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                    val labelR = radius - 35.dp.toPx()
                    val lx = center.x + (labelR * cos(rad)).toFloat()
                    val ly = center.y + (labelR * sin(rad)).toFloat()
                    val layoutResult = textMeasurer.measure(
                        text = glyph,
                        style = TextStyle(
                            fontFamily = ReadexProFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (deg == 0f) errorColor else onSurfaceColor.copy(alpha = 0.72f)
                        )
                    )
                    drawText(
                        textLayoutResult = layoutResult,
                        topLeft = Offset(
                            lx - layoutResult.size.width / 2f,
                            ly - layoutResult.size.height / 2f
                        )
                    )
                }

                rotate(degrees = qiblaBearing, pivot = center) {
                    val needleTipY = center.y - radius + 24.dp.toPx()
                    val needlePath = Path().apply {
                        moveTo(center.x, needleTipY)
                        lineTo(center.x - 13.dp.toPx(), center.y - 2.dp.toPx())
                        lineTo(center.x, center.y - 14.dp.toPx())
                        lineTo(center.x + 13.dp.toPx(), center.y - 2.dp.toPx())
                        close()
                    }
                    drawPath(
                        path = needlePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                if (isAligned) primaryColor else goldColor,
                                if (isAligned) primaryColor.copy(alpha = 0.7f) else goldColor.copy(alpha = 0.55f)
                            )
                        )
                    )

                    val tailPath = Path().apply {
                        moveTo(center.x, center.y + radius - 48.dp.toPx())
                        lineTo(center.x - 8.dp.toPx(), center.y + 4.dp.toPx())
                        lineTo(center.x + 8.dp.toPx(), center.y + 4.dp.toPx())
                        close()
                    }
                    drawPath(
                        path = tailPath,
                        color = onSurfaceColor.copy(alpha = 0.20f)
                    )

                    val badgeCenterY = needleTipY + 22.dp.toPx()
                    drawCircle(
                        color = surfaceColor,
                        radius = 12.dp.toPx(),
                        center = Offset(center.x, badgeCenterY)
                    )
                    drawCircle(
                        color = goldColor,
                        radius = 12.dp.toPx(),
                        center = Offset(center.x, badgeCenterY),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val kaabaSize = 11.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFF1A1815),
                        topLeft = Offset(center.x - kaabaSize / 2f, badgeCenterY - kaabaSize / 2f),
                        size = Size(kaabaSize, kaabaSize),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawLine(
                        color = goldColor,
                        start = Offset(center.x - kaabaSize / 2f + 1.dp.toPx(), badgeCenterY - 2.dp.toPx()),
                        end = Offset(center.x + kaabaSize / 2f - 1.dp.toPx(), badgeCenterY - 2.dp.toPx()),
                        strokeWidth = 1.8.dp.toPx()
                    )
                }
            }

            drawCircle(color = surfaceColor, radius = 10.dp.toPx(), center = center)
            drawCircle(color = ringColor, radius = 6.5.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun QiblaTelemetryCard(
    isAligned: Boolean,
    hasSensor: Boolean,
    primaryColor: Color,
    goldColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    outlineColor: Color,
    qiblaBearing: Float,
    distanceKm: Int,
    azimuthDeg: Float
) {
    SanctuarySurfaceCard(
        cornerRadius = 24.dp,
        containerColor = if (isAligned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        else surfaceColor,
        emphasis = if (isAligned) 1.4f else 1f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .islamicGeometricWatermark(
                    accentColor = if (isAligned) primaryColor else goldColor,
                    lineAlpha = 0.07f
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isAligned) primaryColor.copy(alpha = 0.16f)
                            else goldColor.copy(alpha = 0.14f)
                        )
                ) {
                    Icon(
                        Icons.Default.Explore,
                        contentDescription = null,
                        tint = if (isAligned) primaryColor else goldColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when {
                        !hasSensor -> "مستشعر البوصلة غير متوفر على هذا الجهاز"
                        isAligned -> "أنت الآن باتجاه القبلة المشرفة ✓"
                        else -> "حرّك الهاتف أفقيًا لمحاذاة علامة الكعبة"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isAligned) primaryColor else onSurfaceColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = outlineColor.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QiblaMetricColumn("زاوية القبلة", "${qiblaBearing.roundToInt()}°")
                QiblaMetricColumn(
                    "المسافة لمكة",
                    if (distanceKm == 0) "في مكة" else "$distanceKm كم"
                )
                QiblaMetricColumn(
                    "اتجاه الهاتف",
                    if (hasSensor) "${azimuthDeg.roundToInt()}°" else "—"
                )
            }
        }
    }
}

@Composable
private fun QiblaMetricColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            fontFamily = AmiriFont,
            fontSize = 21.sp,
            lineHeight = 32.sp,
            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
