package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.isValidNicknameFormat
import com.example.model.sanitizeNickname
import com.example.ui.OrbitViewModel
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.OrbitCoral
import com.example.ui.theme.SoraFontFamily
import kotlinx.coroutines.delay

@Composable
fun NicknameSetupScreen(
    viewModel: OrbitViewModel,
    modifier: Modifier = Modifier
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val nicknameAvailable by viewModel.nicknameAvailable.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    var rawNickname by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("") }

    val cleanNickname = remember(rawNickname) { sanitizeNickname(rawNickname) }
    val validFormat = remember(cleanNickname) { isValidNicknameFormat(cleanNickname) }

    LaunchedEffect(cleanNickname) {
        if (validFormat) {
            delay(350L)
            viewModel.checkNicknameAvailability(cleanNickname)
        } else {
            viewModel.resetNicknameAvailability()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(OrbitCoral),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.nickname_title),
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.nickname_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            OutlinedTextField(
                value = rawNickname,
                onValueChange = { input ->
                    rawNickname = input.filter { it.isLetterOrDigit() || it == '_' || it == '@' }.take(25)
                    viewModel.clearActionError()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = OrbitCoral
                    )
                },
                placeholder = { Text(stringResource(R.string.nickname_hint)) },
                supportingText = { Text(stringResource(R.string.nickname_rule_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nickname_setup_input")
            )

            // Live availability feedback
            AnimatedVisibility(visible = cleanNickname.isNotEmpty()) {
                val (icon, tint, msg) = when {
                    !validFormat -> Triple(
                        Icons.Rounded.ErrorOutline,
                        MaterialTheme.colorScheme.error,
                        stringResource(R.string.nickname_invalid)
                    )
                    nicknameAvailable == true -> Triple(
                        Icons.Rounded.CheckCircle,
                        OnlineEmerald,
                        stringResource(R.string.nickname_available, cleanNickname)
                    )
                    nicknameAvailable == false -> Triple(
                        Icons.Rounded.ErrorOutline,
                        MaterialTheme.colorScheme.error,
                        stringResource(R.string.nickname_taken)
                    )
                    else -> Triple(null, MaterialTheme.colorScheme.onSurfaceVariant, "Checking availability…")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = tint)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 60) city = it },
                    label = { Text(stringResource(R.string.nickname_city_optional)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { if (it.length <= 2) countryCode = it.uppercase() },
                    label = { Text("ISO") },
                    placeholder = { Text("US") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.6f)
                )
            }

            actionError?.let { msg ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Button(
                onClick = {
                    viewModel.claimNickname(
                        rawHandle = cleanNickname,
                        city = city,
                        countryCode = countryCode
                    )
                },
                enabled = !isBusy && validFormat && nicknameAvailable != false,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrbitCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("nickname_claim_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.nickname_claim_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
