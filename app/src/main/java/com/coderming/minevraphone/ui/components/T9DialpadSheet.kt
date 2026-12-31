package com.coderming.minevraphone.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.SimAccount
import com.coderming.minevraphone.ui.theme.HyperGreen
import com.coderming.minevraphone.ui.theme.HyperGreenDark
import com.coderming.minevraphone.ui.theme.TabularDialpadDigitStyle
import com.coderming.minevraphone.ui.theme.TabularDialpadInputStyle

private data class DialKey(
    val digit: Char,
    val letters: String,
    val longPressChar: Char? = null
)

private val DialpadRows = listOf(
    listOf(DialKey('1', "∞"), DialKey('2', "ABC"), DialKey('3', "DEF")),
    listOf(DialKey('4', "GHI"), DialKey('5', "JKL"), DialKey('6', "MNO")),
    listOf(DialKey('7', "PQRS"), DialKey('8', "TUV"), DialKey('9', "WXYZ")),
    listOf(DialKey('*', ""), DialKey('0', "+", longPressChar = '+'), DialKey('#', ""))
)

@Composable
fun T9DialpadSheet(
    input: String,
    availableSims: List<SimAccount>,
    selectedSimHandleId: String?,
    onDigitPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCall: (String?) -> Unit,
    onSelectSim: (String) -> Unit,
    onAddContact: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var cardPulse by remember { mutableIntStateOf(0) }

    // Sculpted tactile dialpad card with fixed header height (zero vertical jumping when typing/clearing!)
    LuminousTactileSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        shape = RoundedCornerShape(30.dp),
        cornerRadius = 30.dp,
        ambientOrbit = true,
        pulseTrigger = cardPulse,
        darkFillTop = Color(0xFF1D1D22),
        darkFillBottom = Color(0xFF121216),
        elevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // FIXED-HEIGHT Number Display & Quick Actions area (78.dp constant -> NEVER shifts keypad!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = input.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(stiffness = 500f)),
                    exit = fadeOut() + scaleOut(targetScale = 0.94f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = input,
                            style = TabularDialpadInputStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickNumberChip(
                                icon = Icons.Rounded.PersonAdd,
                                label = stringResource(R.string.dialpad_add_contact),
                                onClick = { onAddContact(input) }
                            )
                            QuickNumberChip(
                                icon = Icons.Rounded.Sms,
                                label = stringResource(R.string.dialpad_send_message),
                                onClick = { onSendMessage(input) }
                            )
                        }
                    }
                }
            }

            // Dual SIM Selector Pills (shown when device has 2+ SIMs)
            if (availableSims.size >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    availableSims.take(2).forEach { sim ->
                        val isSelected = sim.handleId == selectedSimHandleId
                        LuminousTactileButton(
                            onClick = { onSelectSim(sim.handleId) },
                            modifier = Modifier.padding(horizontal = 5.dp),
                            shape = RoundedCornerShape(20.dp),
                            cornerRadius = 20.dp,
                            isActive = isSelected,
                            elevation = if (isSelected) 6.dp else 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.sim_slot_format, sim.slotIndex + 1) +
                                        " · ${sim.carrierName.take(10)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4x3 Luminous Tactile Keys — each click fires an orbiting rim sparkle around the key!
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                DialpadRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            LuminousTactileButton(
                                onClick = {
                                    cardPulse++
                                    onDigitPress(key.digit)
                                },
                                onLongClick = key.longPressChar?.let { ch ->
                                    {
                                        cardPulse++
                                        onDigitPress(ch)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(20.dp),
                                cornerRadius = 20.dp,
                                pressedScale = 0.91f,
                                darkFillTop = Color(0xFF26262C),
                                darkFillBottom = Color(0xFF1A1A1F),
                                elevation = 4.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = key.digit.toString(),
                                        style = TabularDialpadDigitStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (key.letters.isNotEmpty()) {
                                        Text(
                                            text = key.letters,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Action Row: Symmetric Spacer | Centered Luminous Green Call Button | Tactile Backspace
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(52.dp))

                LuminousTactileButton(
                    onClick = { onCall(selectedSimHandleId) },
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    cornerRadius = 32.dp,
                    isActive = true,
                    pressedScale = 0.90f,
                    glowCoreColor = LuminousMintCore,
                    glowAccentColor = LuminousMintMid,
                    glowOuterColor = HyperGreen,
                    darkFillTop = HyperGreen,
                    darkFillBottom = HyperGreenDark,
                    lightFillTop = HyperGreen,
                    lightFillBottom = HyperGreenDark,
                    elevation = 10.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.dialpad_call),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                LuminousTactileButton(
                    onClick = onBackspace,
                    onLongClick = onClear,
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    cornerRadius = 26.dp,
                    pressedScale = 0.90f,
                    darkFillTop = Color(0xFF232329),
                    darkFillBottom = Color(0xFF18181D),
                    elevation = 3.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = null,
                            tint = if (input.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNumberChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    LuminousTactileButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp,
        pressedScale = 0.93f,
        darkFillTop = Color(0xFF2A2A31),
        darkFillBottom = Color(0xFF1E1E24),
        elevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
