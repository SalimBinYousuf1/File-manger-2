package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.ConflictDecision
import com.example.domain.model.ConflictPrompt
import com.example.domain.model.ConflictResolution
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.OperationProgress
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.Formatters
import java.io.File

@Composable
fun Modifier.specCardElevation(
    shape: Shape = RoundedCornerShape(20.dp),
    halfStrength: Boolean = false,
    strokeAlpha: Float = 1f
): Modifier {
    val colors = FileManagerThemeTokens.colors
    return if (colors.isDark) {
        this.border(0.5.dp, colors.divider.copy(alpha = strokeAlpha), shape)
    } else {
        this.shadow(
            elevation = if (halfStrength) 3.dp else 6.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0xFF141428).copy(alpha = if (halfStrength) 0.14f else 0.24f),
            spotColor = Color(0xFF141428).copy(alpha = if (halfStrength) 0.14f else 0.24f)
        )
    }
}

@Composable
fun RoundActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    tint: Color = FileManagerThemeTokens.colors.textPrimary,
    containerColor: Color = FileManagerThemeTokens.colors.surface
) {
    val colors = FileManagerThemeTokens.colors
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .clickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .specCardElevation(shape = CircleShape, halfStrength = true, strokeAlpha = 0.4f)
                .clip(CircleShape)
                .background(containerColor)
                .border(0.5.dp, colors.divider.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PrimaryOrangeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else if (pressed) 120 else 160),
        label = "primaryBtnScale"
    )
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .height(56.dp)
            .scale(scale)
            .then(
                if (enabled && !colors.isDark) {
                    Modifier.shadow(
                        elevation = if (pressed) 3.dp else 8.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.accentGradientEnd.copy(alpha = 0.45f),
                        spotColor = colors.accentGradientEnd.copy(alpha = 0.45f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(
                if (enabled) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(colors.accentGradientStart, colors.accentGradientEnd)
                        )
                    )
                } else {
                    Modifier.background(colors.searchFieldFill)
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        val labelColor = if (enabled) Color.White else colors.textTertiary
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = textStyles.buttonLabel,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SecondaryGreyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else if (pressed) 120 else 160),
        label = "secondaryBtnScale"
    )
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .height(56.dp)
            .scale(scale)
            .clip(shape)
            .background(colors.searchFieldFill)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = textStyles.buttonLabel,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IosStyleToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = FileManagerThemeTokens.colors
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.toggleOff,
        animationSpec = tween(if (reduceMotion) 0 else 200, easing = FastOutSlowInEasing),
        label = "toggleTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(if (reduceMotion) 0 else 200, easing = FastOutSlowInEasing),
        label = "toggleThumb"
    )
    val stateLabel = if (checked) "On" else "Off"

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateLabel
            }
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(51.dp)
                .height(31.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(27.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun SelectionCheckCircle(
    selected: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 24.dp
) {
    val colors = FileManagerThemeTokens.colors
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected && !reduceMotion) {
            scale.snapTo(0.6f)
            scale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            )
        } else {
            scale.snapTo(1f)
        }
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .scale(scale.value)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(colors.accent)
                } else {
                    Modifier.border(1.6.dp, colors.textTertiary, CircleShape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun StorageDonut(
    fraction: Float,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 88.dp,
    strokeWidth: Dp = 10.dp,
    isLoading: Boolean = false,
    centerContent: @Composable () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val animatedFraction = remember { Animatable(0f) }

    LaunchedEffect(fraction) {
        if (reduceMotion) {
            animatedFraction.snapTo(fraction.coerceIn(0f, 1f))
        } else {
            animatedFraction.animateTo(
                targetValue = fraction.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
    }

    val pulseAlpha = if (isLoading) {
        val transition = rememberInfiniteTransition(label = "donutPulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "donutAlpha"
        )
        a
    } else 1f

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = colors.searchFieldFill.copy(alpha = pulseAlpha),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val sweep = 360f * animatedFraction.value
            if (sweep > 0f && !isLoading) {
                drawArc(
                    color = colors.accent,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun SearchPillField(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Dp = 44.dp,
    testTag: String? = null
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .height(heightDp)
            .clip(RoundedCornerShape(heightDp / 2))
            .background(colors.searchFieldFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = placeholder,
            style = textStyles.rowTitle,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterChipRow(
    chips: List<String>,
    selectedChip: String,
    onChipSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale >= 1.5f) {
        FlowRow(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chips.forEach { chip ->
                FilterChipPill(
                    label = chip,
                    selected = chip == selectedChip,
                    onClick = { onChipSelected(chip) }
                )
            }
        }
    } else {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chips) { chip ->
                FilterChipPill(
                    label = chip,
                    selected = chip == selectedChip,
                    onClick = { onChipSelected(chip) }
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val bgStart by animateColorAsState(
        targetValue = if (selected) colors.accentGradientStart else colors.searchFieldFill,
        animationSpec = tween(if (reduceMotion) 0 else 200),
        label = "chipBgStart"
    )
    val bgEnd by animateColorAsState(
        targetValue = if (selected) colors.accentGradientEnd else colors.searchFieldFill,
        animationSpec = tween(if (reduceMotion) 0 else 200),
        label = "chipBgEnd"
    )
    val txtColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textPrimary,
        animationSpec = tween(if (reduceMotion) 0 else 200),
        label = "chipText"
    )
    Box(
        modifier = Modifier
            .testTag("filter_chip_${label.lowercase()}")
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(bgStart, bgEnd)))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = textStyles.chipLabel.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = txtColor,
            maxLines = 1
        )
    }
}

enum class MainTab(val route: String, val label: String) {
    HOME("home", "Home"),
    FILES("files", "Files"),
    RECENT("recent", "Recent"),
    ME("me", "Me")
}

@Composable
fun MainBottomTabBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val shape = RoundedCornerShape(26.dp)
    val barColor = if (colors.isDark) colors.surface else colors.surface.copy(alpha = 0.92f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(64.dp)
                .then(
                    if (colors.isDark) {
                        Modifier.border(0.5.dp, colors.divider, shape)
                    } else {
                        Modifier
                            .shadow(
                                elevation = 12.dp,
                                shape = shape,
                                ambientColor = Color(0xFF141428).copy(alpha = 0.35f),
                                spotColor = Color(0xFF141428).copy(alpha = 0.35f)
                            )
                            .border(0.5.dp, colors.divider.copy(alpha = 0.6f), shape)
                    }
                )
                .clip(shape)
                .background(barColor)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textSecondary,
                        animationSpec = tween(if (reduceMotion) 0 else 200),
                        label = "tabTint"
                    )
                    val icon = when (tab) {
                        MainTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                        MainTab.FILES -> if (isSelected) Icons.Filled.Folder else Icons.Outlined.Folder
                        MainTab.RECENT -> if (isSelected) Icons.Filled.Schedule else Icons.Outlined.Schedule
                        MainTab.ME -> Icons.Outlined.Person
                    }
                    val iconScale = remember { Animatable(1f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected && !reduceMotion) {
                            iconScale.snapTo(1f)
                            iconScale.animateTo(1.08f, tween(110))
                            iconScale.animateTo(1.0f, tween(110))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .testTag("tab_${tab.route}")
                            .weight(1f)
                            .height(64.dp)
                            .clickable { onTabSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(iconScale.value)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = textStyles.tabLabel,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

data class BottomBarAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun FloatingActionBar(
    actions: List<BottomBarAction>,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val shape = RoundedCornerShape(26.dp)
    val barColor = if (colors.isDark) colors.surface else colors.surface.copy(alpha = 0.92f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(64.dp)
                .then(
                    if (colors.isDark) {
                        Modifier.border(0.5.dp, colors.divider, shape)
                    } else {
                        Modifier
                            .shadow(
                                elevation = 12.dp,
                                shape = shape,
                                ambientColor = Color(0xFF141428).copy(alpha = 0.35f),
                                spotColor = Color(0xFF141428).copy(alpha = 0.35f)
                            )
                            .border(0.5.dp, colors.divider.copy(alpha = 0.6f), shape)
                    }
                )
                .clip(shape)
                .background(barColor)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { action ->
                    val iconTint = when {
                        !action.enabled -> colors.textTertiary
                        else -> colors.textPrimary
                    }
                    val labelTint = when {
                        !action.enabled -> colors.textTertiary
                        action.isDestructive -> colors.destructive
                        else -> colors.textPrimary
                    }
                    Column(
                        modifier = Modifier
                            .testTag("bottom_action_${action.id}")
                            .weight(1f)
                            .height(64.dp)
                            .clickable(enabled = action.enabled, onClick = action.onClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = if (action.isDestructive && action.enabled) colors.destructive else iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = action.label,
                            style = textStyles.caption,
                            color = labelTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FileThumbnailOrBadge(
    file: FileNode,
    showThumbnails: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 56.dp,
    useDetailsVioletBadge: Boolean = false
) {
    val colors = FileManagerThemeTokens.colors
    val context = LocalContext.current

    if (file.isDirectory) {
        FolderVectorIcon(modifier = modifier, sizeDp = sizeDp)
        return
    }

    if (useDetailsVioletBadge && file.category == FileCategory.IMAGES) {
        Box(
            modifier = modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.typeVideo),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(sizeDp * 0.54f)
            )
        }
        return
    }

    val ext = file.extension
    val canShowPhotoThumb = showThumbnails && (file.category == FileCategory.IMAGES)

    if (canShowPhotoThumb) {
        val model: Any = if (file.isSafUri) Uri.parse(file.path) else File(file.path)
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .size(168)
                .build(),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.searchFieldFill)
        )
        return
    }

    if (ext == "pdf") {
        Box(
            modifier = modifier.size(sizeDp),
            contentAlignment = Alignment.Center
        ) {
            PdfSheetIcon(sizeDp = sizeDp)
            Text(
                text = "PDF",
                style = FileManagerThemeTokens.typography.caption.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (sizeDp.value * 0.24f).sp
                ),
                color = Color.White,
                modifier = Modifier.padding(top = sizeDp * 0.14f)
            )
        }
        return
    }

    if (file.category == FileCategory.DOCUMENTS) {
        DocxFileIcon(modifier = modifier, sizeDp = sizeDp)
        return
    }

    // Audio file icon (Section 4.9): 56x56 no fill, purple note glyph at 40dp centered
    if (file.category == FileCategory.AUDIO) {
        Box(
            modifier = modifier.size(sizeDp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = colors.typeAudio,
                modifier = Modifier.size(sizeDp * 0.72f)
            )
        }
        return
    }

    val (bgColor, icon, iconTint) = when (file.category) {
        FileCategory.VIDEOS -> Triple(colors.typeVideoRed, Icons.Filled.PlayArrow, Color.White)
        FileCategory.APPS -> Triple(colors.typeApps.copy(alpha = 0.14f), Icons.Outlined.ViewInAr, colors.typeApps)
        FileCategory.ARCHIVES -> Triple(colors.typeArchive.copy(alpha = 0.16f), Icons.Outlined.FolderZip, colors.typeArchive)
        FileCategory.IMAGES -> Triple(colors.typeImage.copy(alpha = 0.16f), Icons.Outlined.Image, colors.typeImage)
        else -> Triple(colors.searchFieldFill, Icons.Outlined.InsertDriveFile, colors.textSecondary)
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(sizeDp * 0.50f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRowItem(
    file: FileNode,
    subtitle: String,
    showThumbnails: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    highlightQuery: String = "",
    showChevron: Boolean = false,
    useStrongFolderName: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    val rowBg = if (selectionMode && isSelected) colors.selectedRow else Color.Transparent
    val titleStyle = if (!file.isDirectory || useStrongFolderName) {
        textStyles.rowTitleStrong
    } else {
        textStyles.rowTitle
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(rowBg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnailOrBadge(
            file = file,
            showThumbnails = showThumbnails,
            sizeDp = 56.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (highlightQuery.isNotBlank()) {
                val annotated = buildHighlightedText(file.name, highlightQuery, colors.accent)
                Text(
                    text = annotated,
                    style = titleStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = file.name,
                    style = titleStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = textStyles.rowCaption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        when {
            selectionMode -> {
                SelectionCheckCircle(selected = isSelected)
            }
            onMoreClick != null -> {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            showChevron -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun buildHighlightedText(
    fullText: String,
    query: String,
    highlightColor: Color
) = buildAnnotatedString {
    val idx = fullText.indexOf(query, ignoreCase = true)
    if (idx < 0) {
        append(fullText)
    } else {
        append(fullText.substring(0, idx))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold)) {
            append(fullText.substring(idx, idx + query.length))
        }
        append(fullText.substring(idx + query.length))
    }
}

@Composable
fun InsetRowDivider(
    startInset: Dp = 84.dp,
    endInset: Dp = 16.dp
) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startInset, end = endInset),
        thickness = 0.5.dp,
        color = FileManagerThemeTokens.colors.divider
    )
}

@Composable
fun SkeletonFileRow(modifier: Modifier = Modifier) {
    val colors = FileManagerThemeTokens.colors
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val shift = if (reduceMotion) 0.5f else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
            label = "skeletonShift"
        )
        value
    }
    val base = colors.searchFieldFill
    val highlight = Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.45f)
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset((shift * 600f) - 200f, 0f),
        end = Offset((shift * 600f) + 200f, 100f)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    illustration: EmptyIllustrationType? = null,
    actionLabel: String? = null,
    useSecondaryAction: Boolean = false,
    onAction: (() -> Unit)? = null
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (illustration != null) {
            EmptyStateVectorIllustration(type = illustration, sizeDp = 160.dp)
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
        Text(
            text = title,
            style = textStyles.heroTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = textStyles.rowMetaBody,
            color = colors.textSecondaryAccessible,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 260.dp)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            if (useSecondaryAction) {
                SecondaryGreyButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.width(220.dp)
                )
            } else {
                PrimaryOrangeButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.width(220.dp)
                )
            }
        }
    }
}

@Composable
fun LimitedAccessBanner(
    onTurnOnClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("limited_access_banner"),
        shape = RoundedCornerShape(16.dp),
        color = colors.accentTint
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Turn on All Files Access to manage all files.",
                style = textStyles.rowCaption,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onTurnOnClick) {
                Text(
                    text = "Turn on",
                    style = textStyles.cardTitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent
                )
            }
        }
    }
}

@Composable
fun OperationProgressCard(
    progress: OperationProgress,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .specCardElevation(shape = shape),
        shape = shape,
        color = colors.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${progress.type.displayName}: ${progress.filesDone}/${progress.totalFiles}",
                    style = textStyles.cardTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(progress.fraction * 100).toInt()}%",
                    style = textStyles.rowCaption,
                    color = colors.accent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = progress.insufficientSpaceVolume?.let {
                    "Not enough space on $it. The operation is paused. Free up space to continue."
                } ?: progress.currentFileName,
                style = textStyles.rowCaption,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = colors.accent,
                trackColor = colors.searchFieldFill
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onPauseResume) {
                    Text(
                        text = if (progress.isPaused) "Resume" else "Pause",
                        color = colors.accent
                    )
                }
                TextButton(onClick = onCancel) {
                    Text(text = "Cancel", color = colors.destructive)
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val shape = RoundedCornerShape(20.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .specCardElevation(shape = shape),
            shape = shape,
            color = colors.surface
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = textStyles.rowTitleStrong,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = message,
                        style = textStyles.rowCaption,
                        color = colors.textSecondaryAccessible,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            style = textStyles.rowTitle,
                            color = colors.textPrimary
                        )
                    }
                    VerticalDivider(thickness = 0.5.dp, color = colors.divider)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmLabel,
                            style = textStyles.buttonLabel,
                            color = if (isDestructive) colors.destructive else colors.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConflictResolutionDialog(
    conflict: ConflictPrompt,
    onResolve: (ConflictDecision) -> Unit,
    onCancel: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    var applyToAll by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = colors.surface,
        title = {
            Text(
                text = "File already exists",
                style = textStyles.screenTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "\"${conflict.existingName}\" already exists in this folder.",
                    style = textStyles.rowCaption,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.searchFieldFill
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("New", style = textStyles.caption, color = colors.accent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                Formatters.formatBytesBinary(conflict.sourceSize),
                                style = textStyles.rowCaption,
                                color = colors.textPrimary
                            )
                            Text(
                                Formatters.formatShortDateTime(conflict.sourceModifiedAt),
                                style = textStyles.caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.searchFieldFill
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Existing", style = textStyles.caption, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                Formatters.formatBytesBinary(conflict.existingSize),
                                style = textStyles.rowCaption,
                                color = colors.textPrimary
                            )
                            Text(
                                Formatters.formatShortDateTime(conflict.existingModifiedAt),
                                style = textStyles.caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { applyToAll = !applyToAll },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = applyToAll,
                        onCheckedChange = { applyToAll = it }
                    )
                    Text(
                        text = "Apply to all",
                        style = textStyles.rowCaption,
                        color = colors.textPrimary
                    )
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onResolve(ConflictDecision(ConflictResolution.SKIP, applyToAll)) }) {
                        Text("Skip", color = colors.textSecondary)
                    }
                    TextButton(onClick = { onResolve(ConflictDecision(ConflictResolution.KEEP_BOTH, applyToAll)) }) {
                        Text("Keep both", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onResolve(ConflictDecision(ConflictResolution.REPLACE, applyToAll)) }) {
                        Text("Replace", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel operation", color = colors.textSecondary)
                }
            }
        }
    )
}
