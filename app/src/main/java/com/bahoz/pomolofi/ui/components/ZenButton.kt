package com.bahoz.pomolofi.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun ZenButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    icon: (@Composable () -> Unit)? = null
) {
    // Determine internal padding based on text length (simple heuristic)
    // A more robust way would be measuring, but heuristic is faster for "compact" look
    val horizontalPadding = if (text.length > 12) 8.dp else 16.dp
    
    Button(
        onClick = onClick,
        modifier = modifier.height(IntrinsicSize.Min),
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isDestructive) MaterialTheme.colorScheme.error else containerColor,
            contentColor = if (isDestructive) MaterialTheme.colorScheme.onError else contentColor
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(8.dp))
            }
            
            AutoSizeText(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.None
                    )
                ),
                maxLines = 1,
                minFontSize = 12.sp,
                stepGranularity = 0.5.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
