package com.wgrou.mangareader.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Slider
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTapGestures
import com.wgrou.mangareader.reader.paperWarmthFilter
import com.wgrou.mangareader.reader.PaperTextureOverlay
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    pages: List<File>,
    textureStrength: Float,
    paperWarmth: Float,
    chapter: Float,
    startPage: Int,
    onPageChanged: (Int) -> Unit,
    onChapterCompleted: () -> Unit,
    hasNextChapter: Boolean,
    hasPreviousChapter: Boolean,
    continuousReading: Boolean,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onPreviousChapterFromStart: () -> Unit,
    onChapterList: () -> Unit,
    onLibrary: () -> Unit,
    initialOverlayVisible: Boolean,
    onChapterNavigationFromOverlay: () -> Unit,
    onOverlayHidden: () -> Unit
) {

    val previousPageOffset =
        if (
            continuousReading &&
            hasPreviousChapter
        ) {
            1
        } else {
            0
        }

    val pagerState = rememberPagerState(
        initialPage =
            startPage - 1 + previousPageOffset,
        pageCount = {
            pages.size +
                    previousPageOffset +
                    if (hasNextChapter) {
                        2
                    } else {
                        1
                    }
        }
    )

    var showOverlay by remember {
        mutableStateOf(initialOverlayVisible)
    }

    var overlayTimerReset by remember {
        mutableStateOf(0)
    }

    var sliderInUse by remember {
        mutableStateOf(false)
    }

    val sliderInteractionSource = remember {
        MutableInteractionSource()
    }

    LaunchedEffect(
        showOverlay,
        overlayTimerReset,
        sliderInUse
    ) {

        if (
            showOverlay &&
            !sliderInUse
        ) {

            delay(3000)

            showOverlay = false
            onOverlayHidden()

        }

    }

    var customPagerDragActive by remember {
        mutableStateOf(false)
    }

    val coroutineScope =
        rememberCoroutineScope()

    LaunchedEffect(
        pagerState.settledPage,
        customPagerDragActive
    ) {
        if (customPagerDragActive) {
            return@LaunchedEffect
        }

        val pageIndex =
            pagerState.settledPage -
                    previousPageOffset

        when {

            pageIndex < 0 -> {

                onPreviousChapter()

            }

            pageIndex < pages.size -> {

                onPageChanged(
                    pageIndex + 1
                )

            }

            pageIndex == pages.size -> {

                onChapterCompleted()

            }

            pageIndex > pages.size -> {

                onNextChapter()

            }

        }

    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                reverseLayout = true
            ) { pageIndex ->

                val actualPageIndex =
                    pageIndex - previousPageOffset

                when {

                    actualPageIndex < 0 -> {

                        Box(
                            modifier = Modifier.fillMaxSize()
                        )

                    }

                    actualPageIndex < pages.size -> {
                        val page = pages[actualPageIndex]

                        var scale by remember(page) {
                            mutableStateOf(1f)
                        }

                        var offsetX by remember(page) {
                            mutableStateOf(0f)
                        }

                        var offsetY by remember(page) {
                            mutableStateOf(0f)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(page) {
                                    awaitEachGesture {

                                        var gestureStartDistance: Float? = null
                                        var gestureStartScale = scale
                                        var smoothedDistance: Float? = null

                                        var panStartCenter: Offset? = null
                                        var panStartOffsetX = offsetX
                                        var panStartOffsetY = offsetY

                                        var transformGestureStarted = false
                                        var singleFingerPanStarted = false
                                        var accumulatedMovement = Offset.Zero

                                        var pagerDragStarted = false

                                        val pagerVelocityTracker = VelocityTracker()
                                        var pagerDragPosition = 0f
                                        val pagerStartPage = pagerState.currentPage

                                        do {
                                            val event = awaitPointerEvent()

                                            val pressedPointers =
                                                event.changes.filter {
                                                    it.pressed
                                                }

                                            if (pressedPointers.size >= 2) {

                                                transformGestureStarted = true

                                                val first =
                                                    pressedPointers[0].position

                                                val second =
                                                    pressedPointers[1].position

                                                val distance =
                                                    (first - second).getDistance()

                                                val center =
                                                    Offset(
                                                        x = (first.x + second.x) / 2f,
                                                        y = (first.y + second.y) / 2f
                                                    )

                                                val startDistance =
                                                    gestureStartDistance

                                                if (startDistance == null) {

                                                    // Capture stable references when the
                                                    // two-finger gesture begins.
                                                    gestureStartDistance = distance
                                                    gestureStartScale = scale
                                                    smoothedDistance = distance

                                                } else if (startDistance > 0f) {

                                                    val previousSmoothedDistance =
                                                        smoothedDistance ?: distance

                                                    // Low-pass filter the raw touchscreen measurement.
                                                    // Smaller values are steadier but respond more slowly.
                                                    val smoothingFactor = 0.25f

                                                    val newSmoothedDistance =
                                                        previousSmoothedDistance +
                                                                (distance - previousSmoothedDistance) *
                                                                smoothingFactor

                                                    smoothedDistance =
                                                        newSmoothedDistance

                                                    val zoomRatio =
                                                        newSmoothedDistance / startDistance

                                                    val newScale =
                                                        (gestureStartScale * zoomRatio)
                                                            .coerceIn(
                                                                1f,
                                                                4f
                                                            )

                                                    if (
                                                        kotlin.math.abs(
                                                            newScale - scale
                                                        ) >= 0.01f
                                                    ) {
                                                        scale = newScale

                                                        if (scale == 1f) {
                                                            offsetX = 0f
                                                            offsetY = 0f
                                                        }
                                                    }
                                                }

                                                val startCenter =
                                                    panStartCenter

                                                if (startCenter == null) {

                                                    // Anchor this two-finger pan to where the
                                                    // fingers and image were when it began.
                                                    panStartCenter = center
                                                    panStartOffsetX = offsetX
                                                    panStartOffsetY = offsetY

                                                } else if (scale > 1f) {

                                                    val totalMovement =
                                                        center - startCenter

                                                    val maxOffsetX =
                                                        (size.width * (scale - 1f)) / 2f

                                                    val maxOffsetY =
                                                        (size.height * (scale - 1f)) / 2f

                                                    /*
                                                     * The complete pan range at a given scale is
                                                     * (scale - 1) viewport lengths.
                                                     *
                                                     * Therefore one viewport-length of finger travel
                                                     * should be capable of traversing that entire range.
                                                     */
                                                    val panMultiplier =
                                                        scale - 1f

                                                    offsetX =
                                                        (
                                                                panStartOffsetX +
                                                                        totalMovement.x * panMultiplier
                                                                ).coerceIn(
                                                                -maxOffsetX,
                                                                maxOffsetX
                                                            )

                                                    offsetY =
                                                        (
                                                                panStartOffsetY +
                                                                        totalMovement.y * panMultiplier
                                                                ).coerceIn(
                                                                -maxOffsetY,
                                                                maxOffsetY
                                                            )
                                                }

                                                // Consume only once this becomes
                                                // a two-finger gesture.
                                                pressedPointers.forEach {
                                                    it.consume()
                                                }

                                            } else {

                                                gestureStartDistance = null
                                                smoothedDistance = null

                                                if (transformGestureStarted) {
                                                    event.changes.forEach {
                                                        it.consume()
                                                    }
                                                } else if (scale > 1f && pressedPointers.size == 1) {
                                                    val pointer = pressedPointers.first()

                                                    val movement =
                                                        pointer.position - pointer.previousPosition

                                                    accumulatedMovement += movement

                                                    if (!singleFingerPanStarted &&
                                                        accumulatedMovement.getDistance() > viewConfiguration.touchSlop
                                                    ) {
                                                        singleFingerPanStarted = true
                                                    }

                                                    if (!singleFingerPanStarted) {
                                                        continue
                                                    }

                                                    val maxOffsetX =
                                                        (size.width * (scale - 1f)) / 2f

                                                    val maxOffsetY =
                                                        (size.height * (scale - 1f)) / 2f

                                                    val panMultiplier = scale - 1f
                                                    var remainingDragX = movement.x

// Give the pager priority while a page transition is underway.
                                                    if (kotlin.math.abs(pagerDragPosition) > 0.01f) {
                                                        val pagerMovement = if (pagerDragPosition > 0f) {
                                                            remainingDragX.coerceAtLeast(-pagerDragPosition)
                                                        } else {
                                                            remainingDragX.coerceAtMost(-pagerDragPosition)
                                                        }

                                                        val consumedPagerX =
                                                            pagerState.dispatchRawDelta(pagerMovement)

                                                        pagerDragPosition += consumedPagerX
                                                        remainingDragX -= consumedPagerX

                                                        if (kotlin.math.abs(pagerDragPosition) <= 0.01f) {
                                                            pagerDragPosition = 0f
                                                            pagerDragStarted = false
                                                            pagerVelocityTracker.resetTracking()
                                                        } else {
                                                            remainingDragX = 0f
                                                        }
                                                    }

// Pan the image when the pager is in its original position.
                                                    val previousOffsetX = offsetX

                                                    offsetX = (offsetX + remainingDragX * panMultiplier)
                                                        .coerceIn(-maxOffsetX, maxOffsetX)

                                                    val consumedPanX =
                                                        (offsetX - previousOffsetX) / panMultiplier

                                                    remainingDragX -= consumedPanX

// Pass any movement beyond the image boundary to the pager.
                                                    if (kotlin.math.abs(remainingDragX) > 0.01f) {
                                                        customPagerDragActive = true

                                                        if (!pagerDragStarted) {
                                                            pagerVelocityTracker.addPosition(
                                                                pointer.previousUptimeMillis,
                                                                Offset.Zero
                                                            )
                                                        }

                                                        val consumedPagerX =
                                                            pagerState.dispatchRawDelta(remainingDragX)

                                                        pagerDragPosition += consumedPagerX
                                                        pagerDragStarted =
                                                            kotlin.math.abs(pagerDragPosition) > 0.01f
                                                    }

                                                    if (pagerDragStarted) {
                                                        pagerVelocityTracker.addPosition(
                                                            pointer.uptimeMillis,
                                                            Offset(pagerDragPosition, 0f)
                                                        )
                                                    }

                                                    offsetY = (offsetY + movement.y * panMultiplier)
                                                        .coerceIn(-maxOffsetY, maxOffsetY)

                                                    if (movement != Offset.Zero) {
                                                        pointer.consume()
                                                    }
                                                }
                                            }

                                        } while (
                                            event.changes.any {
                                                it.pressed
                                            }
                                        )

                                        if (pagerDragStarted) {
                                            val velocityX = pagerVelocityTracker.calculateVelocity().x
                                            val velocityThreshold = 400f * density

                                            val targetPage = when {
                                                velocityX > velocityThreshold -> pagerStartPage + 1
                                                velocityX < -velocityThreshold -> pagerStartPage - 1
                                                else -> pagerState.currentPage
                                            }.coerceIn(
                                                maxOf(0, pagerStartPage - 1),
                                                minOf(pagerState.pageCount - 1, pagerStartPage + 1)
                                            )

                                            coroutineScope.launch {
                                                try {
                                                    pagerState.animateScrollToPage(targetPage)
                                                } finally {
                                                    customPagerDragActive = false
                                                }
                                            }
                                        } else {
                                            customPagerDragActive = false
                                        }
                                    }
                                }
                                .pointerInput(page) {
                                    detectTapGestures(
                                        onTap = {

                                            if (showOverlay) {

                                                showOverlay = false
                                                onOverlayHidden()

                                            } else {

                                                showOverlay = true

                                            }

                                        },
                                        onDoubleTap = {
                                            scale = 1f
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                    )
                                }
                        ) {
                            AsyncImage(
                                model = page,
                                contentDescription = "Manga page ${actualPageIndex + 1}",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    },
                                colorFilter = paperWarmthFilter(paperWarmth),
                                contentScale = ContentScale.Fit
                            )
                            PaperTextureOverlay(
                                textureStrength = textureStrength,
                                grainSeed = page.name.hashCode(),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                            )
                        }
                    }

                    actualPageIndex == pages.size -> {

                        EndOfChapterScreen(
                            onNextChapter =
                                if (hasNextChapter) {
                                    onNextChapter
                                } else {
                                    null
                                },
                            onChapterList = onChapterList,
                            onLibrary = onLibrary
                        )

                    }

                    else -> {

                        Box(
                            modifier = Modifier.fillMaxSize()
                        )

                    }

                }

            }

            val currentActualPageIndex =
                pagerState.currentPage - previousPageOffset

            if (currentActualPageIndex in pages.indices) {

                AnimatedVisibility(
                    visible = showOverlay,
                    modifier = Modifier.align(Alignment.TopCenter),
                    enter = EnterTransition.None,
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = 500
                        )
                    )
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // Return to the chapter list.
                        IconButton(
                            onClick = onChapterList
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDescription = "Chapter list"
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            // In our right-to-left reader, left means next chapter.
                            if (hasNextChapter) {
                                IconButton(
                                    onClick = {
                                        onChapterNavigationFromOverlay()
                                        onNextChapter()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = "Next chapter"
                                    )
                                }
                            }

                            // Right means previous chapter.
                            if (hasPreviousChapter) {
                                IconButton(
                                    onClick = {
                                        onChapterNavigationFromOverlay()
                                        onPreviousChapterFromStart()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Previous chapter"
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showOverlay,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = EnterTransition.None,
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = 500
                        )
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surface
                            )
                            .padding(
                                horizontal = 16.dp,
                                vertical = 12.dp
                            )
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                text = "Chapter $chapter",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                text = "${currentActualPageIndex + 1} / ${pages.size}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )

                        }

                        Slider(
                            interactionSource = sliderInteractionSource,
                            thumb = {
                                Surface(
                                    modifier = Modifier.size(23.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(
                                        3.dp,
                                        MaterialTheme.colorScheme.onBackground
                                    )
                                ) {}
                            },
                            value = currentActualPageIndex.toFloat(),
                            onValueChange = { value ->

                                sliderInUse = true

                                coroutineScope.launch {

                                    pagerState.scrollToPage(
                                        value.toInt() + previousPageOffset
                                    )

                                }

                            },

                            onValueChangeFinished = {
                                sliderInUse = false
                                overlayTimerReset++
                            },
                            valueRange =
                                0f..(pages.size - 1).toFloat(),
                            steps =
                                (pages.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline,
                                activeTickColor = MaterialTheme.colorScheme.onBackground
                            )
                        )

                    }

                }

            }

        }

    }

}