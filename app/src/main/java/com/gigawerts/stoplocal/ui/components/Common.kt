package com.gigawerts.stoplocal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.initialsFor
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.CoralDark
import com.gigawerts.stoplocal.ui.theme.CoralSoft
import com.gigawerts.stoplocal.ui.theme.Cream
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.Teal
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.onPlayerColor
import com.gigawerts.stoplocal.ui.theme.playerColor
import kotlin.math.cos
import kotlin.math.sin

/** Warm cream background with soft decorative circles. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Cream)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = Yellow.copy(alpha = 0.34f),
                    radius = w * 0.44f,
                    center = Offset(w * 1.03f, h * 0.02f)
                )
                drawCircle(
                    color = Teal.copy(alpha = 0.09f),
                    radius = w * 0.55f,
                    center = Offset(w * -0.08f, h * 0.93f)
                )
                drawCircle(
                    color = Coral.copy(alpha = 0.06f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.98f, h * 0.60f)
                )
            },
        content = content
    )
}

/** Octagonal stop sign drawn with Compose primitives. */
@Composable
fun StopSign(
    modifier: Modifier = Modifier,
    fill: Color = Coral,
    label: String = "STOP"
) {
    BoxWithConstraints(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        val labelSize = (maxWidth.value * 0.235f).sp
        Canvas(modifier = Modifier.matchParentSize()) {
            val side = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = side * 0.46f

            fun octagonPath(r: Float): Path {
                val path = Path()
                for (index in 0 until 8) {
                    val angle = Math.toRadians(22.5 + index * 45.0)
                    val x = center.x + (r * cos(angle)).toFloat()
                    val y = center.y + (r * sin(angle)).toFloat()
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                return path
            }

            val outer = octagonPath(radius)
            translate(left = side * 0.012f, top = side * 0.035f) {
                drawPath(outer, color = Ink.copy(alpha = 0.18f))
            }
            drawPath(outer, color = fill)
            drawPath(
                octagonPath(radius * 0.86f),
                color = Color.White,
                style = Stroke(width = side * 0.028f, join = StrokeJoin.Round)
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = labelSize,
            letterSpacing = (-0.4).sp,
            maxLines = 1
        )
    }
}

@Composable
fun Pill(
    text: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    leading: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = background,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                maxLines = 1,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(playerColor(colorIndex)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialsFor(name),
            color = onPlayerColor(colorIndex),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.36f).sp,
            maxLines = 1
        )
    }
}

@Composable
fun PlayerAvatar(
    player: Player,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    InitialsAvatar(name = player.name, colorIndex = player.colorIndex, modifier = modifier, size = size)
}

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Coral,
    contentColor: Color = Color.White,
    loading: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFFE7DBC9),
            disabledContentColor = InkSoft.copy(alpha = 0.75f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (enabled && !loading) 2.dp else 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.4.dp
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(imageVector = trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SoftIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Ink,
    background: Color = SurfaceWhite,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, CardBorder, CircleShape),
        enabled = enabled
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun StopTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingEmoji: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        color = Ink
    )
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle,
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 15.sp,
                color = InkSoft.copy(alpha = 0.55f),
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        },
        leadingIcon = when {
            leadingEmoji != null -> {
                { Text(text = leadingEmoji, fontSize = 18.sp) }
            }
            leadingIcon != null -> {
                { Icon(imageVector = leadingIcon, contentDescription = null, tint = Ink.copy(alpha = 0.6f)) }
            }
            else -> null
        },
        trailingIcon = trailing,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Coral,
            unfocusedBorderColor = Ink.copy(alpha = 0.12f),
            disabledBorderColor = Ink.copy(alpha = 0.06f),
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            disabledContainerColor = Color(0xFFF1EADF),
            cursorColor = Coral,
            focusedTextColor = Ink,
            unfocusedTextColor = Ink,
            disabledTextColor = Ink,
            focusedPlaceholderColor = InkSoft.copy(alpha = 0.55f),
            unfocusedPlaceholderColor = InkSoft.copy(alpha = 0.55f),
            disabledPlaceholderColor = InkSoft.copy(alpha = 0.5f),
            focusedLeadingIconColor = Ink,
            unfocusedLeadingIconColor = Ink,
            focusedTrailingIconColor = InkSoft,
            unfocusedTrailingIconColor = InkSoft
        )
    )
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    color: Color = SurfaceWhite,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    border: BorderStroke = BorderStroke(1.dp, CardBorder),
    elevation: Dp = 2.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
        shadowElevation = elevation
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CoralSoft
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = CoralDark,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                color = CoralDark,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            content = content
        )
    }
}
