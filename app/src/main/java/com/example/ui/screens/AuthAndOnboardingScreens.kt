package com.example.ui.screens

import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateUtils
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.core.registerWithEmail
import com.example.core.sendPasswordReset
import com.example.core.signInWithEmail
import com.example.data.DEFAULT_CATEGORIES
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizeCategory
import com.example.ui.components.BundledImage
import com.example.ui.components.LanguagePickerRow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender

@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUp by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
        )
    }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedBorderColor = SoftLavender,
        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
        focusedLabelColor = SoftLavender,
        unfocusedLabelColor = Color(0xFFCBD5E1),
        cursorColor = SoftLavender,
        focusedLeadingIconColor = SoftLavender,
        unfocusedLeadingIconColor = Color(0xFF94A3B8),
        focusedTrailingIconColor = SoftLavender,
        unfocusedTrailingIconColor = Color(0xFF94A3B8),
        focusedContainerColor = Color.White.copy(alpha = 0.04f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
    )

    val anyLoading = isLoading || isGoogleLoading

    fun submitEmailAuth() {
        errorMsg = null
        infoMsg = null
        val trimmedEmail = email.trim()
        if (isSignUp && fullName.trim().isEmpty()) {
            errorMsg = s.errNameRequired
            return
        }
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            errorMsg = s.errInvalidEmail
            return
        }
        if (password.length < 6) {
            errorMsg = s.errPasswordShort
            return
        }
        if (isSignUp && password != confirmPassword) {
            errorMsg = s.errPasswordMismatch
            return
        }
        isLoading = true
        if (isSignUp) {
            registerWithEmail(
                fullName = fullName,
                email = trimmedEmail,
                password = password,
                scope = scope,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    errorMsg = msg
                },
            )
        } else {
            signInWithEmail(
                email = trimmedEmail,
                password = password,
                scope = scope,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    errorMsg = msg
                },
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DeepNavy, Color(0xFF1A1E46), DeepNavy)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Language selector at top
            LanguagePickerRow(
                selected = selectedLanguage,
                onSelect = onLanguageChange,
            )

            // Compact Hero Artwork Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.28f)),
                color = Color(0xFF14193B),
            ) {
                Box {
                    BundledImage(
                        drawableRes = R.drawable.img_hero_auth_1798823952096,
                        contentDescription = "GoalTrack Pro ascending steps",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.5f),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, DeepNavy.copy(alpha = 0.85f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RoyalPurple),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = PureWhite)
                        }
                        Column {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                            )
                            Text(
                                text = s.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftLavender,
                            )
                        }
                    }
                }
            }

            // Auth Card with Sign In / Sign Up tabs + Google Sign-In
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Segmented tab switcher
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.25f),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (!isSignUp) RoyalPurple else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = !anyLoading) {
                                        isSignUp = false
                                        errorMsg = null
                                        infoMsg = null
                                    }
                                    .testTag("auth_tab_signin"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = s.signInTab,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (!isSignUp) PureWhite else Color(0xFFCBD5E1),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (isSignUp) RoyalPurple else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = !anyLoading) {
                                        isSignUp = true
                                        errorMsg = null
                                        infoMsg = null
                                    }
                                    .testTag("auth_tab_signup"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = s.signUpTab,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSignUp) PureWhite else Color(0xFFCBD5E1),
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = isSignUp) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(s.fullName) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            enabled = !anyLoading,
                            colors = darkFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input"),
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(s.emailLabel) },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        singleLine = true,
                        enabled = !anyLoading,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(s.passwordLabel) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) s.hidePassword else s.showPassword,
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !anyLoading,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isSignUp) ImeAction.Next else ImeAction.Done,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                    )

                    AnimatedVisibility(visible = isSignUp) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(s.confirmPasswordLabel) },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !anyLoading,
                            colors = darkFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_confirm_password_input"),
                        )
                    }

                    if (!isSignUp) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = {
                                    resetEmail = email.trim()
                                    errorMsg = null
                                    showResetDialog = true
                                },
                                enabled = !anyLoading,
                                modifier = Modifier.testTag("auth_forgot_password_button"),
                            ) {
                                Text(
                                    text = s.forgotPassword,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoftLavender,
                                )
                            }
                        }
                    }

                    if (errorMsg != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = Color(0xFFFCA5A5),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (infoMsg != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldSuccess.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldSuccess),
                        ) {
                            Text(
                                text = infoMsg.orEmpty(),
                                color = Color(0xFF6EE7B7),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        onClick = { submitEmailAuth() },
                        enabled = !anyLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalPurple,
                            contentColor = PureWhite,
                        ),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = PureWhite,
                            )
                        } else {
                            Text(
                                text = if (isSignUp) s.createAccountButton else s.signInButton,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.18f),
                        )
                        Text(
                            text = s.orDivider,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.18f),
                        )
                    }

                    Button(
                        onClick = {
                            errorMsg = null
                            infoMsg = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMsg = msg
                                },
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                    errorMsg = s.signInCancelled
                                },
                            )
                        },
                        enabled = !anyLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = DeepNavy,
                        ),
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = DeepNavy,
                            )
                        } else {
                            Text(
                                text = s.continueWithGoogle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(14.dp))
                Text(
                    text = s.authSecurityNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(s.resetPasswordTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.resetPasswordHint, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(s.emailLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = resetEmail.trim()
                        if (target.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(target).matches()) {
                            errorMsg = s.errInvalidEmail
                            showResetDialog = false
                            return@Button
                        }
                        showResetDialog = false
                        isLoading = true
                        sendPasswordReset(
                            email = target,
                            scope = scope,
                            onSuccess = {
                                isLoading = false
                                infoMsg = s.resetPasswordSent
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                        )
                    },
                ) {
                    Text(s.sendResetLink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(s.cancel)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    initialPhotoUrl: String,
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onComplete: (
        fullName: String,
        photoUrl: String,
        lang: AppLanguage,
        timezone: String,
        priorities: List<String>,
        shortTermGoal: String,
        longTermGoal: String,
        dailyMinutes: Int,
        planningStyle: String,
    ) -> Unit,
) {
    val s = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    var step by remember { mutableIntStateOf(0) }
    var fullName by remember { mutableStateOf(initialName) }
    var photoUri by remember { mutableStateOf(initialPhotoUrl) }
    var timezone by remember { mutableStateOf(DateUtils.defaultTimezone()) }
    val selectedPriorities = remember { mutableStateListOf("Education", "Health") }
    var shortTermGoal by remember { mutableStateOf("") }
    var longTermGoal by remember { mutableStateOf("") }
    var dailyMinutes by remember { mutableFloatStateOf(90f) }
    var planningStyle by remember { mutableStateOf("Time-blocked") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = s.onboardingTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                    onClick = {
                        onComplete(
                            fullName, photoUri, selectedLanguage, timezone,
                            selectedPriorities.toList(), shortTermGoal, longTermGoal,
                            dailyMinutes.toInt(), planningStyle,
                        )
                    }
                ) {
                    Text(s.skip)
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            Text(
                text = s.onboardingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step",
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (activeStep) {
                        0 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (photoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = photoUri,
                                            contentDescription = "Profile photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    } else {
                                        Icon(Icons.Filled.AddAPhoto, contentDescription = s.addPhotoOptional, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Column {
                                    Text(s.addPhotoOptional, style = MaterialTheme.typography.titleSmall)
                                    Text(timezone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text(s.fullName) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
                            )
                            Text(s.preferredLanguage, style = MaterialTheme.typography.labelLarge)
                            LanguagePickerRow(
                                selected = selectedLanguage,
                                onSelect = onLanguageChange,
                            )
                            OutlinedTextField(
                                value = timezone,
                                onValueChange = { timezone = it },
                                label = { Text(s.timezone) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        1 -> {
                            Text(s.lifePriorities, style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DEFAULT_CATEGORIES.forEach { preset ->
                                    val selected = preset.name in selectedPriorities
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) selectedPriorities.remove(preset.name)
                                            else if (selectedPriorities.size < 6) selectedPriorities.add(preset.name)
                                        },
                                        label = { Text(localizeCategory(preset.name, currentLang)) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = shortTermGoal,
                                onValueChange = { shortTermGoal = it },
                                label = { Text(s.shortTermGoal) },
                                placeholder = { Text("e.g. Complete IELTS 7.5 prep") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = longTermGoal,
                                onValueChange = { longTermGoal = it },
                                label = { Text(s.longTermGoal) },
                                placeholder = { Text("e.g. Build $10,000 savings fund") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        else -> {
                            Text(
                                text = "${s.dailyAvailableTime}: ${dailyMinutes.toInt()} ${s.minutesPerDay}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Slider(
                                value = dailyMinutes,
                                onValueChange = { dailyMinutes = it },
                                valueRange = 15f..360f,
                                steps = 22,
                            )
                            Text(s.planningStyle, style = MaterialTheme.typography.labelLarge)
                            val styles = listOf("Time-blocked", "Priority Top 3", "Flexible Checklist", "Pomodoro Sprints")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                styles.forEach { st ->
                                    FilterChip(
                                        selected = planningStyle == st,
                                        onClick = { planningStyle = st },
                                        label = { Text(st) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.back)
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step++
                        else onComplete(
                            fullName, photoUri, selectedLanguage, timezone,
                            selectedPriorities.toList(), shortTermGoal, longTermGoal,
                            dailyMinutes.toInt(), planningStyle,
                        )
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding_next_button"),
                ) {
                    Text(if (step < 2) s.next else s.finishSetup)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
