/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

@file:OptIn(ExperimentalEncodingApi::class)

package me.kavishdevar.librepods.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.theme.DesignSystem
import me.kavishdevar.librepods.presentation.theme.LibrePodsTheme
import me.kavishdevar.librepods.presentation.theme.LocalDesignSystem
import me.kavishdevar.librepods.presentation.theme.sectionHeader
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Listening mode values used by the AirPods (LISTENING_MODE control command)
private const val MODE_OFF = 1
private const val MODE_NOISE_CANCELLATION = 2
private const val MODE_TRANSPARENCY = 3
private const val MODE_ADAPTIVE = 4

/**
 * Listening mode selector with the adaptive strength control
 * (AUTO_ANC_STRENGTH, 0 = towards transparency, 100 = towards noise cancellation).
 *
 * - Material: the original connected toggle buttons; when Adaptive is selected its button
 *   expands into a rounded strength slider and the Off button is hidden.
 * - Apple: the Liquid Glass selector ported from android/rewrite, whose thumb can be dragged
 *   between the modes and inside the expanded adaptive segment.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NoiseControlSettings(
    showOffListeningMode: Boolean,
    noiseControlModeValue: Int,
    onNoiseControlModeChanged: (Int) -> Unit,
    adaptiveStrength: Int = 50,
    onAdaptiveStrengthChanged: (Int) -> Unit = {}
) {
    when (LocalDesignSystem.current) {
        DesignSystem.Material -> {
            Column {
                Text(
                    text = stringResource(R.string.listening_mode),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 12.dp)
                )
                MaterialListeningModeSelector(
                    showOffListeningMode = showOffListeningMode,
                    noiseControlModeValue = noiseControlModeValue,
                    onNoiseControlModeChanged = onNoiseControlModeChanged,
                    adaptiveStrength = adaptiveStrength,
                    onAdaptiveStrengthChanged = onAdaptiveStrengthChanged
                )
            }
        }

        DesignSystem.Apple -> {
            Column {
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.listening_mode),
                        color = MaterialTheme.colorScheme.sectionHeader,
                        style = MaterialTheme.typography.labelSmallEmphasized
                    )
                }
                AppleListeningModeSelector(
                    showOffListeningMode = showOffListeningMode,
                    noiseControlModeValue = noiseControlModeValue,
                    onNoiseControlModeChanged = onNoiseControlModeChanged,
                    adaptiveStrength = adaptiveStrength,
                    onAdaptiveStrengthChanged = onAdaptiveStrengthChanged
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaterialListeningModeSelector(
    showOffListeningMode: Boolean,
    noiseControlModeValue: Int,
    onNoiseControlModeChanged: (Int) -> Unit,
    adaptiveStrength: Int,
    onAdaptiveStrengthChanged: (Int) -> Unit
) {
    val adaptive = noiseControlModeValue == MODE_ADAPTIVE
    val offVisible = showOffListeningMode && !adaptive
    val gap = ButtonGroupDefaults.ConnectedSpaceBetween

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // Off (if visible), Transparency, Adaptive (3 units wide when selected), Noise cancellation
        val units = (if (offVisible) 1 else 0) + 1 + (if (adaptive) 3 else 1) + 1
        val gaps = if (offVisible) 3 else 2
        val unitWidth = ((maxWidth - gap * gaps) / units).coerceAtLeast(0.dp)

        val modeWidth by animateDpAsState(unitWidth, label = "modeWidth")
        val adaptiveWidth by animateDpAsState(if (adaptive) unitWidth * 3 else unitWidth, label = "adaptiveWidth")
        val offWidth by animateDpAsState(if (offVisible) unitWidth else 0.dp, label = "offWidth")
        val offGap by animateDpAsState(if (offVisible) gap else 0.dp, label = "offGap")
        val offFraction = if (modeWidth > 0.dp) (offWidth / modeWidth).coerceIn(0f, 1f) else 0f

        val colors = ToggleButtonDefaults.toggleButtonColors()
            .copy(containerColor = MaterialTheme.colorScheme.surface)

        @Composable
        fun ModeButton(
            mode: Int,
            iconRes: Int,
            shapes: ToggleButtonShapes,
            modifier: Modifier
        ) {
            ToggleButton(
                checked = noiseControlModeValue == mode,
                onCheckedChange = { if (it) onNoiseControlModeChanged(mode) },
                shapes = shapes,
                colors = colors,
                modifier = modifier.fillMaxHeight()
            ) {
                Icon(
                    bitmap = ImageBitmap.imageResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                if (showOffListeningMode) {
                    Box(
                        modifier = Modifier
                            .width(offWidth)
                            .fillMaxHeight()
                            .clipToBounds()
                            .alpha(offFraction),
                        contentAlignment = Alignment.Center
                    ) {
                        ModeButton(
                            mode = MODE_OFF,
                            iconRes = R.drawable.noise_cancellation,
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            modifier = Modifier.requiredWidth(modeWidth)
                        )
                    }
                    Spacer(modifier = Modifier.width(offGap))
                }
                ModeButton(
                    mode = MODE_TRANSPARENCY,
                    iconRes = R.drawable.transparency,
                    shapes = if (offVisible) ButtonGroupDefaults.connectedMiddleButtonShapes()
                    else ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    modifier = Modifier.width(modeWidth)
                )
                Spacer(modifier = Modifier.width(gap))
                Box(
                    modifier = Modifier
                        .width(adaptiveWidth)
                        .fillMaxHeight()
                ) {
                    Crossfade(targetState = adaptive, label = "adaptive") { expanded ->
                        if (expanded) {
                            AdaptiveStrengthTrack(
                                strength = adaptiveStrength,
                                thumbWidth = modeWidth,
                                onStrengthChanged = onAdaptiveStrengthChanged
                            )
                        } else {
                            ModeButton(
                                mode = MODE_ADAPTIVE,
                                iconRes = R.drawable.adaptive,
                                shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(gap))
                ModeButton(
                    mode = MODE_NOISE_CANCELLATION,
                    iconRes = R.drawable.noise_cancellation,
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier.width(modeWidth)
                )
            }

            val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
            Row(modifier = Modifier.padding(top = 4.dp)) {
                if (showOffListeningMode) {
                    Box(
                        modifier = Modifier
                            .width(offWidth)
                            .clipToBounds()
                            .alpha(offFraction),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ModeLabel(stringResource(R.string.off), labelStyle, Modifier.requiredWidth(modeWidth))
                    }
                    Spacer(modifier = Modifier.width(offGap))
                }
                ModeLabel(stringResource(R.string.transparency), labelStyle, Modifier.width(modeWidth))
                Spacer(modifier = Modifier.width(gap))
                ModeLabel(stringResource(R.string.adaptive), labelStyle, Modifier.width(adaptiveWidth))
                Spacer(modifier = Modifier.width(gap))
                ModeLabel(stringResource(R.string.noise_cancellation), labelStyle, Modifier.width(modeWidth))
            }
        }
    }
}

/**
 * Rounded adaptive strength slider shown in place of the Adaptive button while it is selected.
 * The thumb follows the finger (or jumps to a tapped position) without any press effect.
 */
@Composable
private fun AdaptiveStrengthTrack(
    strength: Int,
    thumbWidth: Dp,
    onStrengthChanged: (Int) -> Unit
) {
    val density = LocalDensity.current
    val currentOnStrengthChanged by rememberUpdatedState(onStrengthChanged)

    // measured without BoxWithConstraints, which doesn't support intrinsic measurements
    var trackWidthPx by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { trackWidthPx = it.width }
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.secondaryContainer)
    ) {
        val travelPx = (trackWidthPx - with(density) { thumbWidth.toPx() }).coerceAtLeast(0f)
        val thumbWidthPx = with(density) { thumbWidth.toPx() }

        // strength while dragging, null otherwise
        var dragStrength by remember { mutableStateOf<Float?>(null) }
        val animatedStrength by animateFloatAsState(strength.toFloat(), label = "strength")
        val shownStrength = dragStrength ?: animatedStrength

        fun strengthAt(x: Float): Float =
            if (travelPx <= 0f) 0f else ((x - thumbWidthPx / 2f) / travelPx * 100f).coerceIn(0f, 100f)

        fun update(value: Float) {
            val previous = dragStrength?.roundToInt()
            dragStrength = value
            if (value.roundToInt() != previous) currentOnStrengthChanged(value.roundToInt())
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StrengthEndIcon(dotted = true, color = MaterialTheme.colorScheme.onSecondaryContainer)
            StrengthEndIcon(dotted = false, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(travelPx, thumbWidthPx) {
                    detectTapGestures { position ->
                        currentOnStrengthChanged(strengthAt(position.x).roundToInt())
                    }
                }
                .pointerInput(travelPx, thumbWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { position -> update(strengthAt(position.x)) },
                        onDragEnd = { dragStrength = null },
                        onDragCancel = { dragStrength = null }
                    ) { change, dragAmount ->
                        change.consume()
                        if (travelPx > 0f) {
                            val current = dragStrength ?: strength.toFloat()
                            update((current + dragAmount / travelPx * 100f).coerceIn(0f, 100f))
                        }
                    }
                }
        )

        Box(
            modifier = Modifier
                .offset { IntOffset((shownStrength / 100f * travelPx).roundToInt(), 0) }
                .width(thumbWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                bitmap = ImageBitmap.imageResource(R.drawable.adaptive),
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

/**
 * Liquid Glass selector ported from android/rewrite: the thumb can be dragged between the modes
 * and, in Adaptive mode, inside the expanded adaptive segment to set the strength.
 */
@Composable
private fun AppleListeningModeSelector(
    showOffListeningMode: Boolean,
    noiseControlModeValue: Int,
    onNoiseControlModeChanged: (Int) -> Unit,
    adaptiveStrength: Int,
    onAdaptiveStrengthChanged: (Int) -> Unit
) {
    val isDarkTheme = isSystemInDarkTheme()
    val textColor = if (isDarkTheme) Color.White else Color.Black
    val selectedBackground = if (isDarkTheme) Color(0xBF5C5A5F) else Color(0xFFFFFFFF)
    val trackColor = if (isDarkTheme) Color(0xFF1C1C1E) else Color(0xFFE3E3E8)
    val labelStyle = TextStyle(fontSize = 12.sp, color = textColor)

    val density = LocalDensity.current
    val backdrop = rememberLayerBackdrop()

    val width = remember { mutableStateOf(0.dp) }

    val currentMode by rememberUpdatedState(noiseControlModeValue)
    val currentStrength by rememberUpdatedState(adaptiveStrength)
    val currentShowOff by rememberUpdatedState(showOffListeningMode)
    val currentWidth by rememberUpdatedState(width.value.value)

    // all positions and widths are in dp
    val offset = remember { Animatable(-1f) }
    var isInitialized by remember { mutableStateOf(false) }

    val offOffset = if (currentShowOff && currentMode != MODE_ADAPTIVE) 1f else 0f

    val targetModeWidth = currentWidth / if (currentMode == MODE_ADAPTIVE) (5f + offOffset) else (3f + offOffset)
    val targetAdaptiveWidth = targetModeWidth * if (currentMode == MODE_ADAPTIVE) 3f else 1f
    val targetOffWidth = if (currentShowOff && currentMode != MODE_ADAPTIVE) targetModeWidth else 0f

    val modeWidth by animateFloatAsState(
        targetValue = targetModeWidth,
        animationSpec = if (!isInitialized) snap() else spring(),
        label = "modeWidth"
    )
    val adaptiveWidth by animateFloatAsState(
        targetValue = targetAdaptiveWidth,
        animationSpec = if (!isInitialized) snap() else spring(),
        label = "adaptiveWidth"
    )
    val offWidth by animateFloatAsState(
        targetValue = targetOffWidth,
        animationSpec = if (!isInitialized) snap() else spring(),
        label = "offWidth"
    )

    val currentModeWidth by rememberUpdatedState(modeWidth)
    val currentTransparencyStart by rememberUpdatedState(offWidth)
    val currentAdaptiveStart by rememberUpdatedState(offWidth + modeWidth)
    val currentAncStart by rememberUpdatedState(offWidth + modeWidth * if (currentMode == MODE_ADAPTIVE) 4f else 2f)

    val targetTransparencyStart by rememberUpdatedState(targetOffWidth)
    val targetAdaptiveStart by rememberUpdatedState(targetOffWidth + targetModeWidth)
    val targetAncStart by rememberUpdatedState(targetOffWidth + targetModeWidth * if (currentMode == MODE_ADAPTIVE) 4f else 2f)
    val currentTargetModeWidth by rememberUpdatedState(targetModeWidth)

    fun restingOffset(mode: Int, strength: Int): Float = when (mode) {
        MODE_OFF -> 0f
        MODE_TRANSPARENCY -> targetTransparencyStart
        MODE_ADAPTIVE -> targetAdaptiveStart + strength * (targetAncStart - targetAdaptiveStart - currentTargetModeWidth) / 100f
        MODE_NOISE_CANCELLATION -> targetAncStart
        else -> 0f
    }

    val velocityTracker = remember { VelocityTracker() }
    val tapProgress = remember { Animatable(0f) }
    val stretch = remember { Animatable(0f) }

    val animationCoroutineScope = rememberCoroutineScope()

    var isDragging by remember { mutableStateOf(false) }
    val currentIsDragging by rememberUpdatedState(isDragging)

    LaunchedEffect(width.value, noiseControlModeValue, adaptiveStrength, showOffListeningMode) {
        if (!isDragging && width.value > 0.dp) {
            val targetOffset = restingOffset(noiseControlModeValue, adaptiveStrength)
            if (!isInitialized) offset.snapTo(targetOffset) else offset.animateTo(targetOffset)
        }
    }

    LaunchedEffect(width.value) {
        if (width.value > 0.dp && !isInitialized) {
            delay(50)
            isInitialized = true
        }
    }

    LaunchedEffect(Unit) {
        launch {
            snapshotFlow { offset.value }
                .map { currentOffset ->
                    if (currentWidth == 0f) return@map null
                    val thumbCenter = currentOffset + (currentModeWidth / 2f)

                    if (currentShowOff) {
                        when {
                            thumbCenter < currentTransparencyStart -> MODE_OFF
                            thumbCenter < currentAdaptiveStart -> MODE_TRANSPARENCY
                            thumbCenter < currentAncStart -> MODE_ADAPTIVE
                            else -> MODE_NOISE_CANCELLATION
                        }
                    } else {
                        when {
                            thumbCenter < currentAdaptiveStart -> MODE_TRANSPARENCY
                            thumbCenter < currentAncStart -> MODE_ADAPTIVE
                            else -> MODE_NOISE_CANCELLATION
                        }
                    }
                }
                .distinctUntilChanged()
                .collect { mode ->
                    if (mode != null && currentIsDragging) onNoiseControlModeChanged(mode)
                }
        }

        launch {
            snapshotFlow { offset.value }
                .map { currentOffset ->
                    if (currentMode == MODE_ADAPTIVE) {
                        val maxTravel = currentAncStart - currentAdaptiveStart - currentModeWidth
                        if (maxTravel <= 0f) 0 else {
                            ((currentOffset - currentAdaptiveStart) / maxTravel * 100f)
                                .roundToInt()
                                .coerceIn(0, 100)
                        }
                    } else null
                }
                .distinctUntilChanged()
                .collect { strength ->
                    if (currentIsDragging && strength != null) onAdaptiveStrengthChanged(strength)
                }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .alpha(if (width.value > 0.dp) 1f else 0f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .layerBackdrop(backdrop)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(60.dp)
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        with(density) { width.value = it.size.width.toDp() }
                    }
            ) {
                // Off
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(offWidth.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { onNoiseControlModeChanged(MODE_OFF) }
                        }
                        .background(trackColor, RoundedCornerShape(topStartPercent = 100, bottomStartPercent = 100)),
                    contentAlignment = Alignment.Center
                ) {
                    this@Row.AnimatedVisibility(
                        visible = noiseControlModeValue != MODE_OFF,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ModeIcon(R.drawable.noise_cancellation, textColor)
                    }
                }
                // Transparency
                val transparencyRoundStart = !(showOffListeningMode && currentMode != MODE_ADAPTIVE)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(modeWidth.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { onNoiseControlModeChanged(MODE_TRANSPARENCY) }
                        }
                        .background(
                            trackColor,
                            RoundedCornerShape(
                                topStartPercent = if (transparencyRoundStart) 100 else 0,
                                bottomStartPercent = if (transparencyRoundStart) 100 else 0
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    this@Row.AnimatedVisibility(
                        visible = noiseControlModeValue != MODE_TRANSPARENCY,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ModeIcon(R.drawable.transparency, textColor)
                    }
                }
                // Adaptive: expands in adaptive mode into the strength track
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(adaptiveWidth.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { tapOffset ->
                                if (currentMode != MODE_ADAPTIVE) {
                                    onNoiseControlModeChanged(MODE_ADAPTIVE)
                                } else {
                                    val tapXInDp = with(density) { tapOffset.x.toDp().value }
                                    val maxTravel = targetAncStart - targetAdaptiveStart - currentTargetModeWidth
                                    if (maxTravel > 0f) {
                                        val thumbLeftEdge = tapXInDp - (currentTargetModeWidth / 2f)
                                        val newStrength = ((thumbLeftEdge / maxTravel) * 100f)
                                            .roundToInt()
                                            .coerceIn(0, 100)
                                        onAdaptiveStrengthChanged(newStrength)
                                    }
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(trackColor)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(
                                if (noiseControlModeValue == MODE_ADAPTIVE) selectedBackground.copy(alpha = 0.5f) else Color.Transparent,
                                RoundedCornerShape(percent = 100)
                            )
                            .zIndex(999f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = noiseControlModeValue == MODE_ADAPTIVE,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.padding(start = 16.dp)
                        ) {
                            StrengthEndIcon(dotted = true, color = textColor)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        AnimatedVisibility(
                            visible = noiseControlModeValue != MODE_ADAPTIVE,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            ModeIcon(R.drawable.adaptive, textColor)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        AnimatedVisibility(
                            visible = noiseControlModeValue == MODE_ADAPTIVE,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.padding(end = 16.dp)
                        ) {
                            StrengthEndIcon(dotted = false, color = textColor)
                        }
                    }
                }
                // Noise cancellation
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(modeWidth.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { onNoiseControlModeChanged(MODE_NOISE_CANCELLATION) }
                        }
                        .background(trackColor, RoundedCornerShape(topEndPercent = 100, bottomEndPercent = 100)),
                    contentAlignment = Alignment.Center
                ) {
                    this@Row.AnimatedVisibility(
                        visible = noiseControlModeValue != MODE_NOISE_CANCELLATION,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ModeIcon(R.drawable.noise_cancellation, textColor)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainer) // else backdrop doesn't work
                    .padding(top = 4.dp)
            ) {
                if (showOffListeningMode) {
                    ModeLabel(stringResource(R.string.off), labelStyle, Modifier.width(offWidth.dp), maxLines = 1)
                }
                ModeLabel(stringResource(R.string.transparency), labelStyle, Modifier.width(modeWidth.dp), maxLines = 1)
                ModeLabel(stringResource(R.string.adaptive), labelStyle, Modifier.width(adaptiveWidth.dp), maxLines = 1)
                ModeLabel(stringResource(R.string.noise_cancellation), labelStyle, Modifier.width(modeWidth.dp), minLines = 2)
            }
        }

        // Draggable Liquid Glass thumb
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = with(density) { offset.value.coerceAtLeast(0f).dp.toPx() }
                    scaleX = 1f + tapProgress.value * 0.3f + (stretch.value * 0.6f)
                    scaleY = 1f + tapProgress.value * 0.3f - (stretch.value * 0.3f)
                }
                .width(modeWidth.dp)
                .height(60.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            velocityTracker.resetTracking()
                            animationCoroutineScope.launch { tapProgress.animateTo(1f) }
                        },
                        onDragEnd = {
                            isDragging = false
                            val finalTarget = restingOffset(currentMode, currentStrength)
                            animationCoroutineScope.launch {
                                stretch.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioHighBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            animationCoroutineScope.launch { tapProgress.animateTo(0f) }
                            animationCoroutineScope.launch { offset.animateTo(finalTarget) }
                            velocityTracker.resetTracking()
                        },
                        onDragCancel = {
                            isDragging = false
                            val finalTarget = restingOffset(currentMode, currentStrength)
                            animationCoroutineScope.launch {
                                stretch.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioHighBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            animationCoroutineScope.launch { tapProgress.animateTo(0f) }
                            animationCoroutineScope.launch { offset.animateTo(finalTarget) }
                            velocityTracker.resetTracking()
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val velocityPx = velocityTracker.calculateVelocity().x
                        val rawSensitivity = sqrt(abs(velocityPx) / 50f)
                        val targetStretch = (rawSensitivity / 10f).coerceIn(0f, 1f)

                        animationCoroutineScope.launch {
                            stretch.animateTo(
                                targetValue = targetStretch,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }

                        val newOffset = offset.value + dragAmount.toDp().value
                        val maxTravel = (currentWidth - currentModeWidth).coerceAtLeast(0f)
                        val safeOffset = newOffset.coerceIn(0f, maxTravel)

                        animationCoroutineScope.launch { offset.snapTo(safeOffset) }
                    }
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(percent = 100) },
                    effects = {
                        lens(
                            refractionHeight = 12.dp.toPx(),
                            refractionAmount = 36.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = { drawRect(selectedBackground.copy(alpha = 0.35f)) }
                ),
            contentAlignment = Alignment.Center
        ) {
            val imageBitmap = ImageBitmap.imageResource(
                when (noiseControlModeValue) {
                    MODE_OFF, MODE_NOISE_CANCELLATION -> R.drawable.noise_cancellation
                    MODE_TRANSPARENCY -> R.drawable.transparency
                    else -> R.drawable.adaptive
                }
            )
            AnimatedContent(imageBitmap, label = "thumbIcon") {
                Icon(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = textColor
                )
            }
        }
    }
}

@Composable
private fun ModeIcon(iconRes: Int, tint: Color) {
    Icon(
        bitmap = ImageBitmap.imageResource(iconRes),
        contentDescription = null,
        modifier = Modifier.size(36.dp),
        tint = tint
    )
}

/** Mode label that shrinks its text when the segment gets narrow instead of cutting it. */
@Composable
private fun ModeLabel(
    text: String,
    style: TextStyle,
    modifier: Modifier,
    minLines: Int = 1,
    // single words are shrunk to fit on one line instead of being split
    maxLines: Int = if (text.trim().contains(' ')) 2 else 1
) {
    val maxFontSize = if (style.fontSize.isSpecified) style.fontSize else 12.sp
    BasicText(
        text = text,
        style = style.copy(textAlign = TextAlign.Center),
        modifier = modifier,
        minLines = minLines,
        maxLines = maxLines.coerceAtLeast(minLines),
        autoSize = TextAutoSize.StepBased(
            minFontSize = 8.sp,
            maxFontSize = maxFontSize,
            stepSize = 0.5.sp
        )
    )
}

/**
 * Small circle shown at the ends of the adaptive strength track:
 * dotted = towards transparency, solid = towards noise cancellation.
 */
@Composable
private fun StrengthEndIcon(dotted: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val strokeWidth = 1.5.dp.toPx()
        drawCircle(
            color = color,
            radius = (size.minDimension - strokeWidth) / 2f,
            style = Stroke(
                width = strokeWidth,
                pathEffect = if (dotted) PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())) else null
            )
        )
    }
}

@Preview
@Composable
fun NoiseControlSettingsPreview() {
    LibrePodsTheme(
        m3eEnabled = true
    ) {
        Box(
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            NoiseControlSettings(
                showOffListeningMode = true,
                noiseControlModeValue = MODE_ADAPTIVE,
                onNoiseControlModeChanged = { },
                adaptiveStrength = 30
            )
        }
    }
}
