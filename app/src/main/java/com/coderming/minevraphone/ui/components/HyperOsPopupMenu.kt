package com.coderming.minevraphone.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.RecentsFilter
import com.coderming.minevraphone.ui.theme.HyperBlueCheck

@Composable
fun recentsFilterLabel(filter: RecentsFilter): String = when (filter) {
    RecentsFilter.ALL -> stringResource(R.string.filter_all)
    RecentsFilter.MISSED -> stringResource(R.string.filter_missed)
    RecentsFilter.OUTGOING -> stringResource(R.string.filter_outgoing)
    RecentsFilter.ANSWERED -> stringResource(R.string.filter_answered)
    RecentsFilter.UNKNOWN_NUMBERS -> stringResource(R.string.filter_unknown)
}

@Composable
fun HyperOsOverflowPopup(
    visible: Boolean,
    showFilterOption: Boolean,
    selectedFilter: RecentsFilter,
    identifyNumbersEnabled: Boolean,
    onSelectFilter: (RecentsFilter) -> Unit,
    onOpenBlocklist: () -> Unit,
    onToggleIdentifyNumbers: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var filterExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible) filterExpanded = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle blurred/dimmed backdrop scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Top-Right Anchored Scale + Fade HyperOS Popup Card
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(
                initialScale = 0.84f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 500f
                )
            ) + fadeIn(animationSpec = tween(170)),
            exit = scaleOut(
                targetScale = 0.88f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(140)
            ) + fadeOut(animationSpec = tween(130)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 52.dp, end = 14.dp)
        ) {
            LuminousTactileSurface(
                modifier = Modifier.width(264.dp),
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                ambientOrbit = true,
                darkFillTop = Color(0xFF232329),
                darkFillBottom = Color(0xFF17171C),
                elevation = 18.dp
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    if (showFilterOption) {
                        val arrowRotation by animateFloatAsState(
                            targetValue = if (filterExpanded) 90f else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "FilterArrowRotation"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filterExpanded = !filterExpanded }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.menu_filter),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = recentsFilterLabel(selectedFilter),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(arrowRotation)
                            )
                        }

                        // Inline Expandable Filter Sub-Menu
                        AnimatedVisibility(
                            visible = filterExpanded,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = 460f
                                )
                            ) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(vertical = 4.dp)
                            ) {
                                RecentsFilter.entries.forEach { option ->
                                    val isSelected = option == selectedFilter
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectFilter(option)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = recentsFilterLabel(option),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                HyperBlueCheck
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = HyperBlueCheck,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 0.6.dp
                        )
                    }

                    PopupMenuRow(
                        title = stringResource(R.string.menu_call_blocklist),
                        onClick = {
                            onDismiss()
                            onOpenBlocklist()
                        }
                    )

                    PopupMenuRow(
                        title = stringResource(R.string.menu_identify_numbers),
                        trailingText = stringResource(
                            if (identifyNumbersEnabled) R.string.settings_on else R.string.settings_off
                        ),
                        onClick = {
                            onToggleIdentifyNumbers()
                            onDismiss()
                        }
                    )

                    PopupMenuRow(
                        title = stringResource(R.string.menu_settings),
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupMenuRow(
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
