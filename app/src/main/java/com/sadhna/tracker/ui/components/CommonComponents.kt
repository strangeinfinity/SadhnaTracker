package com.sadhna.tracker.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sadhna.tracker.data.local.SadhnaStatus
import com.sadhna.tracker.ui.theme.SadhnaTheme
import java.text.NumberFormat
import java.util.Locale

fun formatInt(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatLong(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatDecimal(value: Float, decimals: Int = 1): String =
    String.format(Locale.US, "%.${decimals}f", value)

fun formatMalaCount(count: Int): String =
    "${formatInt(count)} ${if (count == 1) "mala" else "malas"}"

fun formatMantrasCount(count: Int): String =
    "${formatInt(count)} ${if (count == 1) "mantra" else "mantras"}"

/**
 * Tactile layered paper sheet adapting seamlessly to Light Cotton Parchment and Dark Ink Parchment.
 */
@Composable
fun SadhnaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SadhnaTheme.colors.paperSheet,
    borderColor: Color = SadhnaTheme.colors.paperBorder,
    accentStripColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = SadhnaTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(modifier = modifier) {
        // Under-sheet stacked paper lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 3.dp, start = 1.dp, end = 1.dp)
                .clip(shape)
                .background(colors.paperUnderSheet)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp),
            shape = shape,
            color = containerColor,
            contentColor = colors.inkPrimary,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.dp
        ) {
            if (accentStripColor != null) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .background(accentStripColor)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(contentPadding),
                        content = content
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(contentPadding),
                    content = content
                )
            }
        }
    }
}

@Composable
fun PaperIconBadge(
    @DrawableRes iconRes: Int,
    tint: Color = SadhnaTheme.colors.primaryAccent,
    containerColor: Color = SadhnaTheme.colors.paperStampBg,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, colors.paperBorder, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    val isMet = status == SadhnaStatus.TARGET_MET
    val bgColor = if (isMet) colors.kumkumContainer else colors.amberContainer
    val dotColor = if (isMet) colors.kumkumMet else colors.warmAmber
    val textColor = if (isMet) colors.onKumkumContainer else colors.onAmberContainer

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditableDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primaryAccent,
                unfocusedBorderColor = colors.paperBorder,
                focusedLabelColor = colors.primaryAccent,
                unfocusedLabelColor = colors.inkSecondary,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary,
                cursorColor = colors.primaryAccent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
        )

        val uniqueOptions = remember(options) { options.distinct() }
        if (uniqueOptions.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.paperSheet
            ) {
                uniqueOptions.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkPrimary
                            )
                        },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
