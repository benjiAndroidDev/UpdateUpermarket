package com.Upermarket.upermarket

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import com.benjamin.upermarket.R

// Helper to find Activity from Context
fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AuthScreen(authManager: AuthManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authState = authManager.authState
    
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val primaryBlue = Color(0xFF3D6CFF)

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            Text(
                text = if (isSignUp) "Create Account" else "Sign In",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 35.sp,
                    color = Color(0xFF1F41BB)
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isSignUp) "" else ".",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Social Buttons (Following the image layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SocialButton(
                    icon = R.drawable.screenshot_2026_05_11_192720, // Replace with Facebook logo if available
                    text = "",
                    modifier = Modifier.weight(1f),
                    onClick = { /* Facebook Logic */ }
                )
                SocialButton(
                    icon = R.drawable.google__g__logo_svg,
                    text = "Google",
                    modifier = Modifier.weight(1f),
                        onClick = {
                        // LOG POUR RÉCUPÉRER LE SHA-1 RÉEL
                        try {
                            val info = context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNATURES)
                            info.signatures?.forEach { signature ->
                                val md = java.security.MessageDigest.getInstance("SHA1")
                                val digest = md.digest(signature.toByteArray())
                                val sha1 = digest.joinToString(":") { "%02x".format(it) }
                                android.util.Log.e("UPERMARKET_SHA1", "TON SHA-1 REEL EST: $sha1")
                            }
                        } catch (e: Exception) { e.printStackTrace() }

                        scope.launch {
                            try {
                                val activity = context.findActivity() ?: return@launch
                                val credentialManager = CredentialManager.create(context)
                                
                                // ID Client Web de google-services.json (type 3)
                                val serverClientId = "609518440764-10tpfadosn1am0fu170rvrttlvaiaghn.apps.googleusercontent.com"
                                
                                val googleIdOption = GetSignInWithGoogleOption.Builder(serverClientId)
                                    .build()
                                    
                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()
                                    
                                val result = credentialManager.getCredential(activity, request)
                                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                                
                                authManager.signInWithGoogle(googleIdTokenCredential.idToken)
                            } catch (e: Exception) {
                                e.printStackTrace()
                                val errorMsg = when(e) {
                                    is GetCredentialException -> "Erreur Credential (${e.type}): ${e.message}"
                                    else -> "Erreur Google: ${e.localizedMessage}"
                                }
                                authManager.setError(errorMsg)
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
                Text("Or", modifier = Modifier.padding(horizontal = 16.dp), color = Color.Gray)
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Email/Name Fields
            if (isSignUp) {
                ModernTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Full Name"
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            ModernTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email",
                keyboardType = KeyboardType.Email
            )

            Spacer(modifier = Modifier.height(20.dp))

            ModernTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Password",
                isPassword = true,
                passwordVisible = passwordVisible,
                onPasswordToggle = { passwordVisible = !passwordVisible }
            )

            if (!isSignUp) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Forget Password?",
                    modifier = Modifier.align(Alignment.End).clickable { },
                    color = Color.Gray,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Login/Register Button
            Button(
                onClick = {
                    if (isSignUp) {
                        authManager.signUpWithEmail(email, password, name)
                    } else {
                        authManager.signInWithEmail(email, password)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .shadow(15.dp, RoundedCornerShape(10.dp), spotColor = primaryBlue.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                enabled = authState !is AuthState.Loading
            ) {
                if (authState is AuthState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(if (isSignUp) "Sign Up" else "Log In", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                Text(
                    text = if (isSignUp) "Already have account? " else "Don't have account? ",
                    color = Color.DarkGray,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isSignUp) "Log In" else "Sign Up",
                    modifier = Modifier.clickable { isSignUp = !isSignUp },
                    color = primaryBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            if (authState is AuthState.Error) {
                Text(
                    text = authState.message,
                    color = Color.Red,
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun SocialButton(icon: Int, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(55.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF1F4FF),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = text, fontWeight = FontWeight.SemiBold, color = Color.Gray, fontSize = 16.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordToggle: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color.Gray.copy(alpha = 0.7f)) },
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(10.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color(0xFFF1F4FF),
            unfocusedContainerColor = Color(0xFFF1F4FF),
            disabledContainerColor = Color(0xFFF1F4FF),
            focusedIndicatorColor = Color(0xFF1F41BB),
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Color(0xFF1F41BB)
        ),
        visualTransformation = if (isPassword && !passwordVisible) 
            androidx.compose.ui.text.input.PasswordVisualTransformation() 
        else 
            androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = onPasswordToggle!!) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = Color.Gray
                    )
                }
            }
        } else null,
        singleLine = true
    )
}


@Composable
fun SocialIcon(icon: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(50.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFECECEC)
    ) {
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(
                model = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

