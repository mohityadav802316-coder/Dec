package com.peewee.block.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peewee.block.R
import com.peewee.block.core.FeatureState
import com.peewee.block.ui.theme.AppRadii
import com.peewee.block.ui.theme.AppSpacing
import com.peewee.block.ui.theme.AppTheme
import com.peewee.block.ui.theme.MonoFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TagTone {
    PRIMARY,
    ACCENT,
    SUCCESS,
    WARNING,
    ERROR,
    NEUTRAL
}

@Composable
fun AppScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = AppSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = AppSpacing.maxContentWidth),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            content = content
        )
    }
}

@Composable
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = AppTheme.tokens.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(AppSpacing.xxs))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = AppTheme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(AppSpacing.xs))
            trailing()
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppRadii.card),
        color = tokens.surface,
        border = BorderStroke(1.dp, if (highlighted) tokens.primary else tokens.border)
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            content = content
        )
    }
}

@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    isDestructive: Boolean = false
) {
    val tokens = AppTheme.tokens
    val container = if (isDestructive) tokens.error else tokens.accent
    val contentColor = if (isDestructive) tokens.background else tokens.onAccent
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(AppRadii.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = tokens.surfaceSubtle,
            disabledContentColor = tokens.textSecondary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppSpacing.buttonHeight)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(AppSpacing.xs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun AppOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    isDestructive: Boolean = false
) {
    val tokens = AppTheme.tokens
    val tint = if (isDestructive) tokens.error else tokens.primary
    val borderColor = if (!enabled) tokens.border else tint.copy(alpha = 0.65f)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(AppRadii.button),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = tint,
            disabledContentColor = tokens.textSecondary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppSpacing.touchMin)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = tint
            )
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(AppSpacing.xs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppStatusTag(
    text: String,
    tone: TagTone = TagTone.NEUTRAL
) {
    val tokens = AppTheme.tokens
    val (fg, bg) = when (tone) {
        TagTone.PRIMARY -> tokens.primary to tokens.primaryContainer
        TagTone.ACCENT -> tokens.accent to tokens.accentContainer
        TagTone.SUCCESS -> tokens.success to tokens.successBg
        TagTone.WARNING -> tokens.warning to tokens.warningBg
        TagTone.ERROR -> tokens.error to tokens.errorBg
        TagTone.NEUTRAL -> tokens.textSecondary to tokens.surfaceSubtle
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadii.pill))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppFeatureStateBadge(state: FeatureState) {
    val tone = when (state) {
        FeatureState.IMPLEMENTED -> TagTone.SUCCESS
        FeatureState.PARTIALLY_IMPLEMENTED -> TagTone.WARNING
        FeatureState.NOT_IMPLEMENTED -> TagTone.ERROR
    }
    AppStatusTag(text = state.label, tone = tone)
}

@Composable
fun AppRowItem(
    label: String,
    value: String,
    showDivider: Boolean = false,
    valueColor: Color = AppTheme.tokens.textPrimary,
    monospaceValue: Boolean = false
) {
    val tokens = AppTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(AppSpacing.sm))
            Text(
                text = value,
                style = if (monospaceValue) {
                    MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont)
                } else {
                    MaterialTheme.typography.titleSmall
                },
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showDivider) {
            HorizontalDivider(color = tokens.border, thickness = 1.dp)
        }
    }
}

@Composable
fun AppShieldMark(
    armed: Boolean,
    size: Dp = 84.dp
) {
    val tokens = AppTheme.tokens
    val fg = if (armed) tokens.primary else tokens.warning
    val bg = if (armed) tokens.primaryContainer else tokens.warningBg
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (armed) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
            contentDescription = stringResource(R.string.cd_shield_status),
            tint = fg,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun AppSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = AppTheme.tokens.textPrimary
    )
}

@Composable
fun appTextFieldColors(): TextFieldColors {
    val tokens = AppTheme.tokens
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedBorderColor = tokens.primary,
        unfocusedBorderColor = tokens.border,
        focusedLabelColor = tokens.primary,
        unfocusedLabelColor = tokens.textSecondary,
        focusedPlaceholderColor = tokens.textSecondary,
        unfocusedPlaceholderColor = tokens.textSecondary,
        focusedLeadingIconColor = tokens.primary,
        unfocusedLeadingIconColor = tokens.textSecondary,
        cursorColor = tokens.primary
    )
}

fun formatDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return "अभी तक नहीं"
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return fmt.format(Date(epochMs))
}
