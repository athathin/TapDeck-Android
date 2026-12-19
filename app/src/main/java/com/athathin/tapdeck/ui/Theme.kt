package com.athathin.tapdeck.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.athathin.tapdeck.updates.FollowLook
import com.athathin.tapdeck.updates.Look

/** TapDeck's colors: the PC app's dark look, or its light one (Settings › Appearance). */
object Tap {
    val Background get() = Look.pick(Color(0xFF15161C), Color(0xFFF3F4F7))
    val Panel get() = Look.pick(Color(0xFF1D1F28), Color(0xFFFFFFFF))
    val Key get() = Look.pick(Color(0xFF262935), Color(0xFFEBEDF2))
    val KeyHover get() = Look.pick(Color(0xFF30344A), Color(0xFFDFE2EB))
    val KeyEmpty get() = Look.pick(Color(0xFF1B1D25), Color(0xFFE8EAF0))
    val Line get() = Look.pick(Color(0xFF353948), Color(0xFFD0D4DE))
    val Text get() = Look.pick(Color(0xFFF2F2F7), Color(0xFF1B1D24))
    val Muted get() = Look.pick(Color(0xFF9A9DB0), Color(0xFF5E6272))
    val Accent = Color(0xFF7C5CFF)
    val Good get() = Look.pick(Color(0xFF3DD68C), Color(0xFF16935A))
    val Bad get() = Look.pick(Color(0xFFFF6B6B), Color(0xFFC9343A))
    val Danger = Color(0xFFE5484D)
    val Gradient = Brush.linearGradient(listOf(Color(0xFF7C5CFF), Color(0xFF2096F3)))

    /** The PC app's corners: 8 for buttons, menus and tabs, 6 for text boxes, 14 for dialogs. */
    val ButtonShape = RoundedCornerShape(8.dp)
}

@Composable
fun TapDeckTheme(content: @Composable () -> Unit) {
    FollowLook()
    val scheme = if (Look.dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = scheme.copy(
            primary = Tap.Accent,
            onPrimary = Color.White,
            background = Tap.Background,
            onBackground = Tap.Text,
            surface = Tap.Panel,
            onSurface = Tap.Text,
            surfaceVariant = Tap.Key,
            onSurfaceVariant = Tap.Muted,
            // menus are cards like the PC's right-click menus; dialogs are panels
            surfaceContainer = Tap.Key,
            surfaceContainerHigh = Tap.Panel,
            surfaceContainerHighest = Tap.Key,
            // messages at the bottom (snackbars) in the app's own colors, not Android's
            inverseSurface = Tap.Key,
            inverseOnSurface = Tap.Text,
            inversePrimary = Tap.Accent,
            outline = Tap.Line,
            outlineVariant = Tap.Line,
            error = Tap.Bad,
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(14.dp),
        ),
        content = content,
    )
}

enum class TapButtonKind { Accent, Plain, Danger }

/** A button like the PC app's: rounded corners (not a pill), purple for the main answer, red for removing something. */
@Composable
fun TapButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: TapButtonKind = TapButtonKind.Plain,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    big: Boolean = false,
) {
    val container = when (kind) {
        TapButtonKind.Accent -> Tap.Accent
        TapButtonKind.Plain -> Tap.Key
        TapButtonKind.Danger -> Tap.Danger
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Tap.ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = if (kind == TapButtonKind.Plain) Tap.Text else Color.White,
            disabledContainerColor = container.copy(alpha = 0.45f),
            disabledContentColor = Tap.Text.copy(alpha = 0.6f),
        ),
        contentPadding = if (big) PaddingValues(horizontal = 22.dp, vertical = 14.dp) else PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (big) 22.dp else 18.dp))
            Spacer(Modifier.size(10.dp))
        }
        Text(text, fontSize = if (big) 16.sp else 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** An on/off switch like the PC app's: purple with a white knob when on. Drawn only: the row around it takes the tap. */
@Composable
fun TapSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val track by animateColorAsState(if (checked) Tap.Accent else Tap.Key, label = "track")
    val edge by animateColorAsState(if (checked) Tap.Accent else Tap.Line, label = "edge")
    val knob by animateColorAsState(if (checked) Color.White else Tap.Muted, label = "knob")
    val x by animateDpAsState(if (checked) 21.dp else 4.dp, label = "x")
    Box(
        modifier.size(42.dp, 24.dp).alpha(if (enabled) 1f else 0.45f).clip(CircleShape).background(track).border(1.dp, edge, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(x = x).size(if (checked) 18.dp else 14.dp).clip(CircleShape).background(knob))
    }
}

/** One of several choices, like the PC app's: a dark ring that fills purple with a white dot when chosen. */
@Composable
fun TapRadio(selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val fill by animateColorAsState(if (selected) Tap.Accent else Tap.Key, label = "fill")
    val edge by animateColorAsState(if (selected) Tap.Accent else Tap.Line, label = "edge")
    Box(
        modifier.size(22.dp).alpha(if (enabled) 1f else 0.45f).clip(CircleShape).background(fill).border(1.5.dp, edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(9.dp).clip(CircleShape).background(Color.White))
    }
}

/** A drop-down menu like the PC app's right-click menus: a card with a thin edge and rounded corners. */
@Composable
fun TapMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = Tap.ButtonShape,
        containerColor = Tap.Key,
        border = BorderStroke(1.dp, Tap.Line),
        content = content,
    )
}

/** Text boxes like the PC app's: the background color inside, a thin edge that turns purple while typing. */
@Composable
fun tapFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Tap.Accent,
    unfocusedBorderColor = Tap.Line,
    focusedContainerColor = Tap.Background,
    unfocusedContainerColor = Tap.Background,
    cursorColor = Tap.Text,
    focusedLabelColor = Tap.Accent,
    unfocusedLabelColor = Tap.Muted,
    focusedTextColor = Tap.Text,
    unfocusedTextColor = Tap.Text,
)

val TapFieldShape = RoundedCornerShape(8.dp)
