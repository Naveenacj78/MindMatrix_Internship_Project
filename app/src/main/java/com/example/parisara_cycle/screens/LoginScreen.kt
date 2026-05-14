package com.example.parisara_cycle.screens

import android.content.Context
import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.parisara_cycle.Screen
import com.example.parisara_cycle.ui.theme.PrimaryGreen

@Composable
fun LoginScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )
            Text(
                text = "Login to continue your green journey",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { 
                    email = it
                    emailError = null
                },
                label = { Text("Email Address") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                isError = emailError != null,
                supportingText = { emailError?.let { Text(it) } },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { 
                    password = it
                    passwordError = null
                },
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = null)
                    }
                },
                isError = passwordError != null,
                supportingText = { passwordError?.let { Text(it) } },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = { navController.navigate(Screen.ForgotPassword.route) }) {
                    Text("Forgot Password?", color = PrimaryGreen)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    var isValid = true
                    if (email.isEmpty()) {
                        emailError = "Email is required"
                        isValid = false
                    } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        emailError = "Invalid email format"
                        isValid = false
                    }
                    
                    if (password.isEmpty()) {
                        passwordError = "Password is required"
                        isValid = false
                    }

                    if (isValid) {
                        // Check user in "database" (SharedPreferences)
                        val authPref = context.getSharedPreferences("auth_db", Context.MODE_PRIVATE)
                        
                        if (!authPref.contains(email)) {
                            emailError = "User not found. Please register."
                        } else {
                            val savedPassword = authPref.getString(email, "")
                            if (savedPassword == password) {
                                // Login successful, save session
                                val name = authPref.getString("${email}_name", "Rider")
                                val mobile = authPref.getString("${email}_mobile", "")
                                
                                val sessionPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
                                with(sessionPref.edit()) {
                                    putString("user_name", name)
                                    putString("user_email", email)
                                    putString("user_mobile", mobile)
                                    apply()
                                }

                                Toast.makeText(context, "Login Successful", Toast.LENGTH_SHORT).show()
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            } else {
                                passwordError = "Incorrect password"
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Login", fontSize = 18.sp, modifier = Modifier.padding(8.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text(" or continue with ", modifier = Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedIconButton(
                    onClick = { Toast.makeText(context, "Google Login coming soon", Toast.LENGTH_SHORT).show() },
                    modifier = Modifier.size(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(imageVector = Icons.Default.Email, contentDescription = "Google", tint = PrimaryGreen)
                }
                OutlinedIconButton(
                    onClick = { 
                        if (email.isNotEmpty() && email.all { it.isDigit() }) {
                            navController.navigate(Screen.Otp.createRoute(email))
                        } else {
                            navController.navigate(Screen.Otp.createRoute("User")) 
                        }
                    },
                    modifier = Modifier.size(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(imageVector = Icons.Default.Phone, contentDescription = "OTP", tint = PrimaryGreen)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row {
                Text("Don't have an account? ")
                TextButton(onClick = { navController.navigate(Screen.Register.route) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Register", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
