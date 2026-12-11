package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.field_required_description
import org.tlife.electronicpolicy.core.resources.field_required_mark

private const val FOCUS_RING_ALPHA = 0.14f
private const val FOCUS_RING_DP = 4
private const val FIELD_RADIUS_DP = 14

/**
 * V6 field: label (medium) above, 50dp box with a 1.5dp border (#ECE7E2), hint or error below.
 * Focus = orange border plus a 4dp soft ring; error = red border, but a focused field always shows orange
 * (as in the demo, where the focus rule wins over the error rule).
 */
@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    var focused by remember { mutableStateOf(false) }
    val borderColor =
        when {
            focused -> colors.brand
            error != null -> colors.bad
            else -> colors.fieldLine
        }
    val ring by animateColorAsState(
        if (focused) colors.brand.copy(alpha = FOCUS_RING_ALPHA) else Color.Transparent,
        animationSpec = tween(TLifeMotion.FIELD_FOCUS_MS),
        label = "fieldRing",
    )
    val requiredDescription = stringResource(Res.string.field_required_description)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row {
            Text(text = label, style = typography.label, color = colors.text)
            if (required) {
                Text(
                    text = " " + stringResource(Res.string.field_required_mark),
                    style = typography.label,
                    color = colors.brand,
                    modifier = Modifier.semantics { contentDescription = requiredDescription },
                )
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = typography.input.copy(color = colors.text),
            cursorBrush = SolidColor(colors.brand),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged {
                        if (focused != it.isFocused) {
                            focused = it.isFocused
                            onFocusChanged(it.isFocused)
                        }
                    }.semantics {
                        contentDescription = label
                        if (error != null) error(error)
                    },
            decorationBox = { innerTextField ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val spread = FOCUS_RING_DP.dp.toPx()
                                drawRoundRect(
                                    color = ring,
                                    topLeft = Offset(-spread / 2f, -spread / 2f),
                                    size = Size(size.width + spread, size.height + spread),
                                    cornerRadius = CornerRadius(FIELD_RADIUS_DP.dp.toPx() + spread / 2f),
                                    style = Stroke(width = spread),
                                )
                            }.heightIn(min = 50.dp)
                            .background(colors.field, TLifeTheme.shapes.input)
                            .border(width = 1.5.dp, color = borderColor, shape = TLifeTheme.shapes.input)
                            .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { innerTextField() }
            },
        )
        when {
            error != null -> Text(text = error, style = typography.caption.copy(fontSize = 12.5.sp), color = colors.bad)
            helper != null -> Text(text = helper, style = typography.caption, color = colors.textMuted)
        }
    }
}

/**
 * Shows raw digits through a pattern, e.g. `#-####-#####-##-#` for a citizen id or `###-###-####`
 * for a mobile number. The field value itself stays digits only.
 */
class DigitMaskTransformation(private val pattern: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val out = StringBuilder()
        val originalToTransformed = IntArray(raw.length + 1)
        var rawIndex = 0
        var patternIndex = 0
        while (rawIndex < raw.length) {
            if (patternIndex < pattern.length && pattern[patternIndex] != DIGIT) {
                out.append(pattern[patternIndex])
                patternIndex++
                continue
            }
            originalToTransformed[rawIndex] = out.length
            out.append(raw[rawIndex])
            rawIndex++
            patternIndex++
        }
        originalToTransformed[raw.length] = out.length
        val transformed = out.toString()
        val transformedToOriginal = IntArray(transformed.length + 1)
        var count = 0
        for (t in 0..transformed.length) {
            while (count < raw.length && originalToTransformed[count] < t) count++
            transformedToOriginal[t] = count
        }
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    originalToTransformed[offset.coerceIn(0, raw.length)]

                override fun transformedToOriginal(offset: Int): Int =
                    transformedToOriginal[offset.coerceIn(0, transformed.length)]
            }
        return TransformedText(AnnotatedString(transformed), mapping)
    }

    private companion object {
        const val DIGIT = '#'
    }
}
