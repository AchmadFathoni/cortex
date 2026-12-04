package com.cortex.ui.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cortex.core.Counter
import com.cortex.core.ElapsedBreakdown
import com.cortex.core.WIDGET_MAX_ZOOM
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetTextPosition
import com.cortex.core.cropRect
import com.cortex.core.elapsedBreakdown
import com.cortex.core.nowMillis
import com.cortex.core.panBy
import com.cortex.core.resizeBy
import com.cortex.ui.CounterAction
import com.cortex.ui.CounterUiState
import com.cortex.ui.CounterViewModel
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainApp() {
    val viewModel = koinViewModel<CounterViewModel>()
    val state by viewModel.state.collectAsState()
    CortexTheme {
        CounterScreen(state = state, onAction = viewModel::onAction)
    }
}

@Composable
private fun CounterScreen(
    state: CounterUiState,
    onAction: (CounterAction) -> Unit,
) {
    val counter = state.counter
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(color = CortexAccent)
                counter == null -> StartCounter(
                    onStart = { title, startMillis ->
                        onAction(CounterAction.Start(title, startMillis))
                    },
                )
                else -> ActiveCounter(
                    counter = counter,
                    nowMillis = state.nowMillis,
                    backgroundMode = state.backgroundMode,
                    backgroundCrop = state.backgroundCrop,
                    backgroundImage = state.backgroundImage,
                    backgroundAspect = state.backgroundAspect,
                    textPosition = state.textPosition,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun StartCounter(onStart: (String, Long) -> Unit) {
    var title by rememberSaveable { mutableStateOf("My recovery") }
    var startMillis by rememberSaveable { mutableStateOf(nowMinuteMillis()) }
    val isFuture = startMillis > nowMillis()

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "CORTEX",
            color = CortexAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
        )
        Text(
            text = "Recovery Counter",
            color = CortexText,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Give this chapter a name. Start from now or backdate it to the exact minute.",
            color = CortexMuted,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Start date and time",
            color = CortexMuted,
            fontSize = 13.sp,
        )
        StartTimeControls(
            startMillis = startMillis,
            onStartMillisChange = { startMillis = it },
        )
        Text(
            text = "Started ${formatTimestamp(startMillis)}",
            color = CortexMuted,
            fontSize = 13.sp,
        )
        if (isFuture) {
            Text(
                text = "Start time cannot be in the future.",
                color = CortexDanger,
                fontSize = 13.sp,
            )
        }
        Button(
            onClick = { onStart(title.trim(), startMillis) },
            enabled = title.isNotBlank() && !isFuture,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Start counting", fontWeight = FontWeight.Bold)
        }
        Text(
            text = "Everything stays on this device.",
            color = CortexMuted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ActiveCounter(
    counter: Counter,
    nowMillis: Long,
    backgroundMode: WidgetBackgroundMode,
    backgroundCrop: WidgetCrop,
    backgroundImage: ByteArray?,
    backgroundAspect: Float,
    textPosition: WidgetTextPosition,
    onAction: (CounterAction) -> Unit,
) {
    val breakdown = elapsedBreakdown(counter.startEpochMillis, nowMillis)
    val startedAt = remember(counter.startEpochMillis) {
        formatTimestamp(counter.startEpochMillis)
    }
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showChangeStart by rememberSaveable { mutableStateOf(false) }
    var showWidgetSettings by rememberSaveable { mutableStateOf(false) }
    var showTarget by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "RECOVERY COUNTER",
                color = CortexAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = counter.title,
                color = CortexText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Started $startedAt",
                color = CortexMuted,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(34.dp))
            CounterDigits(breakdown)
            Spacer(Modifier.height(22.dp))
            SecondProgress(breakdown)
            Spacer(Modifier.height(36.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { showEdit = true }) {
                    Text("Edit title")
                }
                TextButton(onClick = { showChangeStart = true }) {
                    Text("Change start")
                }
                TextButton(onClick = { showWidgetSettings = true }) {
                    Text("Widget")
                }
            }
        }
        TallySection(
            targetDays = counter.targetDays,
            elapsedDays = breakdown.days,
            onClick = { showTarget = true },
        )
    }

    if (showEdit) {
        EditTitleDialog(
            initialTitle = counter.title,
            onDismiss = { showEdit = false },
            onSave = {
                onAction(CounterAction.UpdateTitle(it))
                showEdit = false
            },
        )
    }

    if (showChangeStart) {
        ChangeStartDialog(
            currentStartMillis = counter.startEpochMillis,
            onDismiss = { showChangeStart = false },
            onSave = {
                onAction(CounterAction.Reset(it))
                showChangeStart = false
            },
        )
    }

    if (showWidgetSettings) {
        WidgetBackgroundDialog(
            backgroundMode = backgroundMode,
            backgroundCrop = backgroundCrop,
            backgroundImage = backgroundImage,
            backgroundAspect = backgroundAspect,
            textPosition = textPosition,
            onDismiss = { showWidgetSettings = false },
            onChooseImage = {
                showWidgetSettings = false
                onAction(CounterAction.ChooseBackground)
            },
            onClear = {
                showWidgetSettings = false
                onAction(CounterAction.ClearBackground)
            },
            onModeChange = { onAction(CounterAction.SetBackgroundMode(it)) },
            onCropChange = { onAction(CounterAction.SetBackgroundCrop(it)) },
            onTextPositionChange = { onAction(CounterAction.SetTextPosition(it)) },
        )
    }

    if (showTarget) {
        SetTargetDialog(
            initialTargetDays = counter.targetDays,
            onDismiss = { showTarget = false },
            onSave = {
                onAction(CounterAction.SetTarget(it))
                showTarget = false
            },
            onClear = {
                onAction(CounterAction.SetTarget(null))
                showTarget = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TallySection(
    targetDays: Long?,
    elapsedDays: Long,
    onClick: () -> Unit,
) {
    if (targetDays == null) {
        Text(
            text = "SET A TARGET",
            color = CortexMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(12.dp)
                .semantics { contentDescription = "Set a target" },
        )
        return
    }

    val reached = elapsedDays.coerceIn(0L, targetDays)
    // shortcut: render at most 60 groups (300 days); past that a text line takes over
    val shownGroups = minOf((targetDays + 4) / 5, 60)
    val description = if (reached >= targetDays) {
        "Target reached: $targetDays days. Tap to change target."
    } else {
        "$reached of $targetDays days. Tap to change target."
    }
    val transition = rememberInfiniteTransition(label = "tallyGlow")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tallyGlowAlpha",
    )
    // steady full glow once the target is reached
    val glow = if (reached >= targetDays) 1f else pulse

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clickable(onClick = onClick)
            .padding(8.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(shownGroups.toInt()) { group ->
                val groupReached = (reached - group * 5L).coerceIn(0L, 5L).toInt()
                TallyGroup(reached = groupReached, glow = glow)
            }
        }
        if (targetDays > shownGroups * 5L) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Day $reached of $targetDays",
                color = CortexMuted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun TallyGroup(reached: Int, glow: Float) {
    val strokeWidth = 2.dp
    val spacing = 6.dp
    val pad = 4.dp
    val groupWidth = strokeWidth * 4 + spacing * 3
    Canvas(
        modifier = Modifier.size(
            width = groupWidth + pad * 2,
            height = 16.dp + pad * 2,
        ),
    ) {
        val strokePx = strokeWidth.toPx()
        val gapPx = spacing.toPx()
        val padPx = pad.toPx()
        val markHeight = size.height - 2 * padPx

        // crisp stroke with two soft underlayers = fake neon glow, intensity breathes
        fun drawGlowingMark(x: Float) {
            drawRect(
                color = CortexAccent.copy(alpha = 0.08f * glow),
                topLeft = Offset(x - 2 * strokePx, padPx - 2 * strokePx),
                size = Size(5 * strokePx, markHeight + 4 * strokePx),
            )
            drawRect(
                color = CortexAccent.copy(alpha = 0.18f * glow),
                topLeft = Offset(x - strokePx, padPx - strokePx),
                size = Size(3 * strokePx, markHeight + 2 * strokePx),
            )
            drawRect(
                color = CortexAccent,
                topLeft = Offset(x, padPx),
                size = Size(strokePx, markHeight),
            )
        }

        repeat(4) { i ->
            val x = padPx + i * (strokePx + gapPx)
            if (i < reached) {
                drawGlowingMark(x)
            } else {
                drawRect(
                    color = CortexAccent.copy(alpha = 0.25f),
                    topLeft = Offset(x, padPx),
                    size = Size(strokePx, markHeight),
                )
            }
        }
        if (reached >= 5) {
            val startX = padPx
            val endX = size.width - padPx
            val topY = padPx
            val bottomY = size.height - padPx
            drawLine(
                color = CortexAccent.copy(alpha = 0.10f * glow),
                start = Offset(startX - strokePx, bottomY + strokePx),
                end = Offset(endX + strokePx, topY - strokePx),
                strokeWidth = 5 * strokePx,
            )
            drawLine(
                color = CortexAccent.copy(alpha = 0.22f * glow),
                start = Offset(startX, bottomY),
                end = Offset(endX, topY),
                strokeWidth = 2 * strokePx,
            )
            drawLine(
                color = CortexAccent,
                start = Offset(startX, bottomY),
                end = Offset(endX, topY),
                strokeWidth = strokePx,
            )
        }
    }
}

@Composable
private fun SetTargetDialog(
    initialTargetDays: Long?,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onClear: () -> Unit,
) {
    var days by rememberSaveable(initialTargetDays) {
        mutableStateOf(initialTargetDays?.toString() ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it.filter(Char::isDigit).take(4) },
                    label = { Text("Target in days") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "e.g. 100 days",
                    color = CortexMuted,
                    fontSize = 12.sp,
                )
                if (initialTargetDays != null) {
                    TextButton(onClick = onClear) {
                        Text("Clear target", color = CortexMuted)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { days.toLongOrNull()?.let(onSave) },
                enabled = (days.toLongOrNull() ?: 0L) > 0L,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun StartTimeControls(
    startMillis: Long,
    onStartMillisChange: (Long) -> Unit,
) {
    val dateTime = Instant.fromEpochMilliseconds(startMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { showDatePicker = true }) {
            Text(formatDate(dateTime.date))
        }
        OutlinedButton(onClick = { showTimePicker = true }) {
            Text(formatTime(dateTime.time))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateTime.date
                .atStartOfDayIn(TimeZone.UTC)
                .toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.fromEpochMilliseconds(millis)
                                .toLocalDateTime(TimeZone.UTC)
                                .date
                            onStartMillisChange(
                                combineDateTime(date, dateTime.time.hour, dateTime.time.minute),
                            )
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = dateTime.time.hour,
            initialMinute = dateTime.time.minute,
            is24Hour = true,
        )
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStartMillisChange(
                            combineDateTime(
                                dateTime.date,
                                timePickerState.hour,
                                timePickerState.minute,
                            ),
                        )
                        showTimePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Set start time") },
        ) {
            TimePicker(state = timePickerState)
        }
    }
}

@Composable
private fun CounterDigits(breakdown: ElapsedBreakdown) {
    val description =
        "${breakdown.days} days, ${breakdown.hours} hours, " +
            "${breakdown.minutes} minutes, ${breakdown.seconds} seconds, " +
            "${breakdown.centiseconds} centiseconds"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = breakdown.days.toString(),
                color = CortexAccent,
                fontSize = 72.sp,
                lineHeight = 72.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (breakdown.days == 1L) "DAY" else "DAYS",
                color = CortexMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(start = 10.dp, bottom = 12.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${breakdown.hours.pad2()}:${breakdown.minutes.pad2()}:${breakdown.seconds.pad2()}",
                color = CortexText,
                fontSize = 44.sp,
                lineHeight = 48.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Text(
                text = ".${breakdown.centiseconds.pad2()}",
                color = CortexAccent,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun SecondProgress(breakdown: ElapsedBreakdown) {
    val fraction = breakdown.milliseconds / 1_000f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .background(CortexAccent),
        )
    }
}

@Composable
private fun BackgroundModeButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        border = BorderStroke(
            1.dp,
            if (selected) CortexAccent else MaterialTheme.colorScheme.outline,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (selected) CortexAccent else CortexMuted,
        ),
    ) {
        Text(label, maxLines = 1)
    }
}

@Composable
private fun CropSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(
            text = label,
            color = CortexMuted,
            fontSize = 12.sp,
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
        )
    }
}

private val CROP_HANDLE_SIDES = listOf(-1, 1)

@Composable
private fun CropPreview(
    bytes: ByteArray,
    crop: WidgetCrop,
    aspect: Float,
    onCropChange: (WidgetCrop) -> Unit,
) {
    val image = remember(bytes) {
        runCatching { bytes.decodeToImageBitmap() }.getOrNull()
    } ?: return
    var draft by remember(crop) { mutableStateOf(crop) }
    var canvasWidth by remember { mutableStateOf(0) }
    var canvasHeight by remember { mutableStateOf(0) }
    val scale = if (canvasWidth == 0 || canvasHeight == 0) {
        0f
    } else {
        minOf(canvasWidth.toFloat() / image.width, canvasHeight.toFloat() / image.height)
    }
    val rect = cropRect(image.width, image.height, aspect, draft)
    val density = LocalDensity.current
    val left = (canvasWidth - image.width * scale) / 2f + rect.left * scale
    val top = (canvasHeight - image.height * scale) / 2f + rect.top * scale
    val selectionWidth = rect.width * scale
    val selectionHeight = rect.height * scale
    val slackX = (image.width - rect.width).coerceAtLeast(1) * 0.1f
    val slackY = (image.height - rect.height).coerceAtLeast(1) * 0.1f

    fun nudge(deltaX: Float, deltaY: Float) {
        draft = panBy(
            crop = draft,
            imageWidth = image.width,
            imageHeight = image.height,
            aspect = aspect,
            deltaX = deltaX,
            deltaY = deltaY,
        )
        onCropChange(draft)
    }

    fun resize(fraction: Float) {
        draft = resizeBy(
            crop = draft,
            imageWidth = image.width,
            imageHeight = image.height,
            aspect = aspect,
            handleX = 1,
            handleY = 1,
            deltaX = rect.width * fraction,
            deltaY = rect.height * fraction,
        )
        onCropChange(draft)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics {
                contentDescription = "Widget background crop area"
                customActions = listOf(
                    CustomAccessibilityAction("Move left") { nudge(-slackX, 0f); true },
                    CustomAccessibilityAction("Move right") { nudge(slackX, 0f); true },
                    CustomAccessibilityAction("Move up") { nudge(0f, -slackY); true },
                    CustomAccessibilityAction("Move down") { nudge(0f, slackY); true },
                    CustomAccessibilityAction("Enlarge selection") { resize(0.1f); true },
                    CustomAccessibilityAction("Shrink selection") { resize(-0.1f); true },
                )
            }
            .onSizeChanged {
                canvasWidth = it.width
                canvasHeight = it.height
            },
        contentAlignment = Alignment.TopStart,
    ) {
        if (scale > 0f) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(
                        width = with(density) { selectionWidth.toDp() },
                        height = with(density) { selectionHeight.toDp() },
                    )
                    .border(2.dp, CortexAccent)
                    .pointerInput(image, crop, aspect, scale) {
                        detectDragGestures(
                            onDrag = { change, amount ->
                                change.consume()
                                draft = panBy(
                                    crop = draft,
                                    imageWidth = image.width,
                                    imageHeight = image.height,
                                    aspect = aspect,
                                    deltaX = amount.x / scale,
                                    deltaY = amount.y / scale,
                                )
                            },
                            onDragEnd = { onCropChange(draft) },
                            onDragCancel = { draft = crop },
                        )
                    },
            )
            val handleRadius = with(density) { 12.dp.toPx() }
            for (handleX in CROP_HANDLE_SIDES) {
                for (handleY in CROP_HANDLE_SIDES) {
                    val cornerX = if (handleX > 0) left + selectionWidth else left
                    val cornerY = if (handleY > 0) top + selectionHeight else top
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cornerX - handleRadius).roundToInt(),
                                    (cornerY - handleRadius).roundToInt(),
                                )
                            }
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(CortexAccent)
                            .pointerInput(image, crop, aspect, scale, handleX, handleY) {
                                detectDragGestures(
                                    onDrag = { change, amount ->
                                        change.consume()
                                        draft = resizeBy(
                                            crop = draft,
                                            imageWidth = image.width,
                                            imageHeight = image.height,
                                            aspect = aspect,
                                            handleX = handleX,
                                            handleY = handleY,
                                            deltaX = amount.x / scale,
                                            deltaY = amount.y / scale,
                                        )
                                    },
                                    onDragEnd = { onCropChange(draft) },
                                    onDragCancel = { draft = crop },
                                )
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetBackgroundDialog(
    backgroundMode: WidgetBackgroundMode,
    backgroundCrop: WidgetCrop,
    backgroundImage: ByteArray?,
    backgroundAspect: Float,
    textPosition: WidgetTextPosition,
    onDismiss: () -> Unit,
    onChooseImage: () -> Unit,
    onClear: () -> Unit,
    onModeChange: (WidgetBackgroundMode) -> Unit,
    onCropChange: (WidgetCrop) -> Unit,
    onTextPositionChange: (WidgetTextPosition) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Widget settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onChooseImage,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Pick image")
                    }
                    OutlinedButton(
                        onClick = onClear,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Clear")
                    }
                }
                Text(
                    text = "Background mode",
                    color = CortexMuted,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackgroundModeButton(
                        label = "Fit edges",
                        selected = backgroundMode == WidgetBackgroundMode.FIT_CENTER,
                        modifier = Modifier.weight(1f),
                        onClick = { onModeChange(WidgetBackgroundMode.FIT_CENTER) },
                    )
                    BackgroundModeButton(
                        label = "Center crop",
                        selected = backgroundMode == WidgetBackgroundMode.CENTER_CROP,
                        modifier = Modifier.weight(1f),
                        onClick = { onModeChange(WidgetBackgroundMode.CENTER_CROP) },
                    )
                }
                if (backgroundMode == WidgetBackgroundMode.CENTER_CROP) {
                    if (backgroundImage != null) {
                        CropPreview(
                            bytes = backgroundImage,
                            crop = backgroundCrop,
                            aspect = backgroundAspect,
                            onCropChange = onCropChange,
                        )
                        Text(
                            text = "Drag the area to move it, corners to resize.",
                            color = CortexMuted,
                            fontSize = 12.sp,
                        )
                    }
                    CropSlider(
                        label = "Zoom",
                        value = backgroundCrop.zoom,
                        range = 1f..WIDGET_MAX_ZOOM,
                        onChange = { onCropChange(backgroundCrop.copy(zoom = it)) },
                    )
                }
                Text(
                    text = "Text position",
                    color = CortexMuted,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (position in WidgetTextPosition.entries) {
                        BackgroundModeButton(
                            label = when (position) {
                                WidgetTextPosition.TOP -> "Top"
                                WidgetTextPosition.MIDDLE -> "Middle"
                                WidgetTextPosition.BOTTOM -> "Bottom"
                            },
                            selected = textPosition == position,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            onClick = { onTextPositionChange(position) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun EditTitleDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit title") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim()) },
                enabled = title.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun ChangeStartDialog(
    currentStartMillis: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var startMillis by rememberSaveable(currentStartMillis) {
        mutableStateOf(currentStartMillis)
    }
    val isFuture = startMillis > nowMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change start time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StartTimeControls(
                    startMillis = startMillis,
                    onStartMillisChange = { startMillis = it },
                )
                TextButton(onClick = { startMillis = nowMinuteMillis() }) {
                    Text("Use now")
                }
                Text(
                    text = "Started ${formatTimestamp(startMillis)}",
                    color = CortexMuted,
                    fontSize = 13.sp,
                )
                if (isFuture) {
                    Text(
                        text = "Start time cannot be in the future.",
                        color = CortexDanger,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(startMillis) },
                enabled = !isFuture,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun nowMinuteMillis(): Long = (nowMillis() / 60_000L) * 60_000L

private fun combineDateTime(date: LocalDate, hour: Int, minute: Int): Long =
    LocalDateTime(date.year, date.month, date.day, hour, minute)
        .toInstant(TimeZone.currentSystemDefault())
        .toEpochMilliseconds()

private fun formatTimestamp(epochMillis: Long): String {
    val dateTime = Instant.fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    return "${formatDate(dateTime.date)} ${formatTime(dateTime.time)}"
}

private fun formatDate(date: LocalDate): String {
    val month = (date.month.ordinal + 1).pad2()
    return "${date.year}-$month-${date.day.pad2()}"
}

private fun formatTime(time: LocalTime): String =
    "${time.hour.pad2()}:${time.minute.pad2()}"

private fun Int.pad2(): String = toString().padStart(2, '0')
