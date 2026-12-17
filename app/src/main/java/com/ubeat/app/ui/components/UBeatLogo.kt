package com.ubeat.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ubeat.app.R

@Composable
fun UBeatLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_ubeat_logo),
        contentDescription = stringResource(id = R.string.cd_ubeat_logo),
        modifier = modifier.size(size)
    )
}

@Composable
fun UBeatWordmark(
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UBeatLogoMark(size = 34.dp)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.ExtraBold)) {
                    append("u")
                }
                withStyle(SpanStyle(color = secondaryColor, fontWeight = FontWeight.ExtraBold)) {
                    append("b")
                }
                withStyle(SpanStyle(color = onSurfaceColor, fontWeight = FontWeight.Bold)) {
                    append("eat")
                }
            },
            fontSize = 22.sp,
            letterSpacing = (-0.4).sp
        )
    }
}
