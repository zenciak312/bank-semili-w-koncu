package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun ObsLogo(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme()
) {
    // Elegant frame around the logo to integrate beautifully into both Light and Dark backgrounds.
    val containerBg = if (isDark) Color(0xFF000000) else Color(0xFF090A0F) // Maintain black backend colors for branding contrast
    val containerBorder = if (isDark) Color(0x33FFFFFF) else Color(0x77FFFFFF)

    Box(
        modifier = modifier
            .border(1.dp, containerBorder, RoundedCornerShape(20.dp))
            .background(containerBg, RoundedCornerShape(20.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_obs_logo),
            contentDescription = "OBS Logo (Lojalność, Bogactwo, Oddanie)",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        )
    }
}
