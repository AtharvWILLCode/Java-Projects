package com.example.ironwall.Screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.ironwall.InfoDB.UserTable
import com.example.ironwall.Screen
import com.example.ironwall.ViewModels.UserVM
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TokenEntryScreen(
    navController: NavController,
    httpClient: HttpClient,
    userViewModel: UserVM = viewModel(),
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var lastUser by remember { mutableStateOf<UserTable?>(null) }
    var totpSecret by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var authToken by remember { mutableStateOf("") }

    // Fetch last user safely
    LaunchedEffect(Unit) {
        val user = userViewModel.getLastUser()
        lastUser = user
        username = user?.username ?: ""
        totpSecret = user?.secret ?: ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusManager.clearFocus() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // TOTP Secret Card
            if (totpSecret.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clickable {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("TOTP Secret", totpSecret)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(
                                context,
                                "Authenticator code copied to clipboard!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E88E5)),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Click to copy your Authenticator Code",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = "Enter Auth Token",
                fontWeight = FontWeight.Bold,       // make it bold
                fontSize = 24.sp,                   // bigger size
                color = Color.White,
                textAlign = TextAlign.Center,       // center the text horizontally
                modifier = Modifier
                    .fillMaxWidth()                 // occupy full width so centering works
                    .padding(bottom = 16.dp)        // spacing below
            )


            // Username field
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.Gray,
                    unfocusedLabelColor = Color.Gray,
                    focusedLabelColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp)
            )

            // OTP Section Title
            Text(
                text = "Enter Auth Token",
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            // OTP Field
            OutlinedTextField(
                value = authToken,
                onValueChange = { if (it.length <= 6) authToken = it },
                label = { Text("Auth Token") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.Gray,
                    unfocusedLabelColor = Color.Gray,
                    focusedLabelColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Submit Button
            Button(
                onClick = {
                    scope.launch {
                        if (username.isEmpty()) {
                            Toast.makeText(context, "Enter your username", Toast.LENGTH_SHORT)
                                .show()
                            return@launch
                        }

                        val otpInt = authToken.toIntOrNull()
                        if (otpInt == null) {
                            Toast.makeText(context, "Enter a valid number", Toast.LENGTH_SHORT)
                                .show()
                            return@launch
                        }

                        val result = userViewModel.verifyOtp(httpClient, username, otpInt)
                        Toast.makeText(context, result, Toast.LENGTH_SHORT).show()

                        // Navigate safely on main thread
                        if (result == "Verification successful!") {
                            withContext(Dispatchers.Main) {
                                navController.navigate(Screen.Home.route + "/$username") { // pass username or userID
                                    popUpTo(Screen.TokenEntry.route) { inclusive = true }
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
            ) {
                Text("Submit", color = Color.White, fontSize = 20.sp)
            }
        }
    }
}



