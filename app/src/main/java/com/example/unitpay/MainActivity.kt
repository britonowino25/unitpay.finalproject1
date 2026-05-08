package com.example.unitpay

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.unitpay.ui.theme.UNITPAYTheme
import com.example.unitpay.ui.theme.PrimaryBlue
import com.example.unitpay.ui.theme.SecondaryCyan
import com.example.unitpay.ui.theme.AccentAmber
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email as EmailProvider
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

val supabase = createSupabaseClient(
    supabaseUrl = "https://kzwmupkydgbbqiuppzrd.supabase.co",
    supabaseKey = "sb_publishable_wBDKtpVeLqtmxHQBNwbSHQ_KlnUsvxd"
) {
    install(Postgrest)
    install(Auth)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UNITPAYTheme(darkTheme = true) {
                MainNavigation()
            }
        }
    }
}

@Composable
fun AppBackground(bgAlpha: Float = 0.15f, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF000814), Color(0xFF001D3D))
                )
            )
    ) {
        AsyncImage(
            model = "https://images.unsplash.com/photo-1621905251189-08b45d6a269e?q=80&w=1200",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = bgAlpha
        )
        content()
    }
}

@Composable
fun MainNavigation() {
    var showSplash by remember { mutableStateOf(true) }
    var isLoggedIn by remember { mutableStateOf(false) }
    var isSignUpMode by remember { mutableStateOf(false) }
    var isNewAccount by remember { mutableStateOf(false) }
    var meterNumber by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val session = try { supabase.auth.currentSessionOrNull() } catch (e: Exception) { null }
        if (session != null) {
            try {
                val profile = supabase.from("profiles").select {
                    filter { eq("id", session.user?.id ?: "") }
                }.decodeSingle<Profile>()
                meterNumber = profile.meterNumber
                accountNumber = profile.accountNumber
                userEmail = profile.email
                isLoggedIn = true
            } catch (e: Exception) {
                supabase.auth.signOut()
            }
        }
    }

    if (showSplash) {
        SplashScreen(onTimeout = { showSplash = false })
    } else {
        AppBackground {
            AnimatedContent(
                targetState = isLoggedIn to isSignUpMode,
                transitionSpec = {
                    fadeIn(animationSpec = tween(700)) togetherWith fadeOut(animationSpec = tween(700))
                },
                label = "ScreenTransition"
            ) { (loggedIn, signUpMode) ->
                when {
                    loggedIn -> {
                        TokenApp(
                            userEmail = userEmail,
                            meterNumber = meterNumber,
                            accountNumber = accountNumber,
                            isNewAccount = isNewAccount,
                            onLogout = { 
                                coroutineScope.launch {
                                    supabase.auth.signOut()
                                    isLoggedIn = false 
                                }
                            }
                        )
                    }
                    signUpMode -> {
                        SignUpScreen(
                            onSignUp = { meter, acc, email ->
                                meterNumber = meter
                                accountNumber = acc
                                userEmail = email
                                isNewAccount = true
                                isLoggedIn = true
                                isSignUpMode = false
                            },
                            onNavigateToSignIn = { isSignUpMode = false }
                        )
                    }
                    else -> {
                        SignInScreen(
                            onSignIn = { email, _, mNum, aNum ->
                                userEmail = email
                                meterNumber = mNum
                                accountNumber = aNum
                                isNewAccount = false
                                isLoggedIn = true
                            },
                            onNavigateToSignUp = { isSignUpMode = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    LaunchedEffect(Unit) {
        delay(3000)
        onTimeout()
    }

    AppBackground(bgAlpha = 0.2f) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .graphicsLayer(scaleX = scale, scaleY = scale),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        SecondaryCyan.copy(alpha = 0.3f * alphaAnim),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    
                    Surface(
                        modifier = Modifier
                            .size(180.dp)
                            .border(2.dp, SecondaryCyan.copy(alpha = alphaAnim), CircleShape),
                        shape = CircleShape,
                        color = Color.Black,
                        tonalElevation = 12.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Power,
                                contentDescription = null,
                                modifier = Modifier.size(100.dp),
                                tint = SecondaryCyan.copy(alpha = alphaAnim)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(30.dp))
                
                Text(
                    text = "UnitPay",
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(
                            color = SecondaryCyan.copy(alpha = alphaAnim),
                            offset = Offset(0f, 0f),
                            blurRadius = 30f
                        )
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 8.sp
                )
                
                Text(
                    text = "LIGHTING YOUR FUTURE",
                    style = MaterialTheme.typography.labelLarge,
                    color = SecondaryCyan.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 5.sp
                )
                
                Spacer(modifier = Modifier.height(100.dp))

                CircularProgressIndicator(
                    color = SecondaryCyan,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        contentPadding = PaddingValues(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        enabled = !isLoading
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PrimaryBlue, SecondaryCyan)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = SecondaryCyan) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SecondaryCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
            focusedLabelColor = SecondaryCyan,
            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
            cursorColor = SecondaryCyan,
            focusedContainerColor = Color.White.copy(alpha = 0.05f)
        )
    )
}

@Composable
fun SignInScreen(onSignIn: (String, String, String, String) -> Unit, onNavigateToSignUp: () -> Unit) {
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.height(300.dp)) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1473341304170-971dccb5ac1e?q=80&w=800",
                contentDescription = "Electricity Hero Image",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                            startY = 400f
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Welcome Back",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Sign in to manage your tokens",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryCyan
                )
            }
        }

        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CustomTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                label = "Email Address",
                leadingIcon = Icons.Default.Email
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = "Password",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(32.dp))

            GradientButton(
                text = "Sign In",
                isLoading = isLoading,
                onClick = { 
                    coroutineScope.launch {
                        isLoading = true
                        try {
                            supabase.auth.signInWith(EmailProvider) {
                                email = emailInput
                                password = passwordInput
                            }
                            val user = supabase.auth.currentUserOrNull()
                            if (user != null) {
                                val profile = supabase.from("profiles").select {
                                    filter { eq("id", user.id) }
                                }.decodeSingle<Profile>()
                                onSignIn(emailInput, passwordInput, profile.meterNumber, profile.accountNumber)
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            isLoading = false
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New here? ", color = Color.White.copy(alpha = 0.6f))
                TextButton(onClick = onNavigateToSignUp) {
                    Text("Create an Account", color = SecondaryCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SignUpScreen(onSignUp: (String, String, String) -> Unit, onNavigateToSignIn: () -> Unit) {
    var meterInput by remember { mutableStateOf("") }
    var accountInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.height(250.dp)) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?q=80&w=800",
                contentDescription = "Tech Network",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                            startY = 300f
                        )
                    )
            )
            Text(
                text = "Join UnitPay",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp)
            )
        }

        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CustomTextField(nameInput, { nameInput = it }, "Full Name", Icons.Default.Person)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(emailInput, { emailInput = it }, "Email Address", Icons.Default.Email)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(meterInput, { meterInput = it }, "Meter Number", Icons.Default.Info, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(accountInput, { accountInput = it }, "Account Number", Icons.Default.Add)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(passwordInput, { passwordInput = it }, "Password", Icons.Default.Lock, visualTransformation = PasswordVisualTransformation())

            Spacer(modifier = Modifier.height(32.dp))

            GradientButton(
                text = "Create Account",
                isLoading = isLoading,
                onClick = { 
                    coroutineScope.launch {
                        isLoading = true
                        try {
                            supabase.auth.signUpWith(EmailProvider) {
                                email = emailInput
                                password = passwordInput
                            }
                            val user = supabase.auth.currentUserOrNull()
                            if (user != null) {
                                val profile = Profile(
                                    id = user.id,
                                    fullName = nameInput,
                                    email = emailInput,
                                    meterNumber = meterInput,
                                    accountNumber = accountInput
                                )
                                supabase.from("profiles").insert(profile)
                                onSignUp(meterInput, accountInput, emailInput)
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            isLoading = false
                        }
                    }
                }
            )

            TextButton(
                onClick = onNavigateToSignIn,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Already have an account? ", color = Color.White.copy(alpha = 0.6f))
                Text("Sign In", color = SecondaryCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenApp(
    userEmail: String,
    meterNumber: String, 
    accountNumber: String, 
    isNewAccount: Boolean = false,
    onLogout: () -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("M-Pesa") }
    var paymentExpanded by remember { mutableStateOf(false) }
    
    val paymentMethods = listOf("M-Pesa", "Airtel Money", "Equity Bank", "T-Kash", "Credit Card")
    
    var currentUnits by remember(isNewAccount) { 
        mutableDoubleStateOf(if (isNewAccount) 0.0 else 45.8) 
    }
    var transactions by remember(isNewAccount) { 
        mutableStateOf<List<UnitTransaction>>(
            if (isNewAccount) emptyList()
            else listOf(
                UnitTransaction("KSh 1,000", "2023-10-25", "1234-5678-9012-3456", 52.4, 120.5, 172.9),
                UnitTransaction("KSh 500", "2023-10-15", "9876-5432-1098-7654", 26.2, 94.3, 120.5)
            )
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Power, contentDescription = null, tint = SecondaryCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("UNITPAY", fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    }
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = Color.Red.copy(alpha = 0.7f))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF000814),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF000814)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            item {
                HeaderCard(userEmail, meterNumber, accountNumber, currentUnits)
            }

            item {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    QuickActionCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Payments,
                        label = "Buy Units",
                        color = PrimaryBlue
                    )
                    QuickActionCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.QrCodeScanner,
                        label = "Scan QR",
                        color = SecondaryCyan
                    )
                }
            }

            item {
                SectionHeader("Top Up Account")
                Card(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF001D3D)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it },
                            label = { Text("Enter Amount") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            prefix = { Text("KES ", color = AccentAmber, fontWeight = FontWeight.Bold) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SecondaryCyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            )
                        )

                        if (amountInput.isNotEmpty()) {
                            Text(
                                text = "≈ ${String.format(Locale.US, "%.2f", (amountInput.toDoubleOrNull() ?: 0.0) * 0.045)} Units",
                                color = AccentAmber,
                                modifier = Modifier.padding(top = 8.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        ExposedDropdownMenuBox(
                            expanded = paymentExpanded,
                            onExpandedChange = { paymentExpanded = !paymentExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedPaymentMethod,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Payment Method") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SecondaryCyan,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = paymentExpanded,
                                onDismissRequest = { paymentExpanded = false },
                                modifier = Modifier.background(Color(0xFF001D3D))
                            ) {
                                paymentMethods.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method, color = Color.White) },
                                        onClick = {
                                            selectedPaymentMethod = method
                                            paymentExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        GradientButton(
                            text = "Initiate Payment",
                            onClick = {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Payment request sent to phone")
                                    amountInput = ""
                                }
                            }
                        )
                    }
                }
            }

            item {
                SectionHeader("Load Token Manually")
                Card(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF001D3D)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { if (it.length <= 20) tokenInput = it },
                            placeholder = { Text("20-digit token") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SecondaryCyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (tokenInput.length == 20) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Token successful!")
                                        currentUnits += 32.0
                                        transactions = listOf(
                                            UnitTransaction("KSh 700", "Today", tokenInput, 32.0, currentUnits - 32.0, currentUnits)
                                        ) + transactions
                                        tokenInput = ""
                                    }
                                }
                            },
                            modifier = Modifier.background(SecondaryCyan, RoundedCornerShape(12.dp)),
                            enabled = tokenInput.length == 20
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                        }
                    }
                }
            }

            item {
                SectionHeader("Transaction History", icon = Icons.Default.History)
            }

            if (transactions.isEmpty()) {
                item {
                    Text(
                        "No history available.",
                        modifier = Modifier.padding(40.dp).fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = Color.White.copy(alpha = 0.3f)
                    )
                }
            } else {
                items(transactions) { tx ->
                    UnitTransactionItem(tx)
                }
            }
            
            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(
        modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = SecondaryCyan.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.6f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun QuickActionCard(modifier: Modifier = Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color) {
    Card(
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
    }
}

@Composable
fun HeaderCard(email: String, meter: String, account: String, units: Double) {
    Box(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(260.dp)
            .shadow(24.dp, RoundedCornerShape(32.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(PrimaryBlue, Color(0xFF00B8D4)),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 1000f)
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .clip(RoundedCornerShape(32.dp))
    ) {
        // Aesthetic patterns
        Box(modifier = Modifier.size(200.dp).offset(x = 220.dp, y = (-80).dp).background(Color.White.copy(alpha = 0.05f), CircleShape))
        Box(modifier = Modifier.size(120.dp).offset(x = (-40).dp, y = 160.dp).background(Color.White.copy(alpha = 0.03f), CircleShape))
        
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column {
                    Text(email, color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Current Units", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = String.format(Locale.US, "%.1f", units),
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Icon(Icons.Default.Power, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(40.dp))
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InfoItem("METER NO.", meter)
                InfoItem("ACCOUNT NO.", account)
            }
        }
    }
}

@Composable
fun InfoItem(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun UnitTransactionItem(tx: UnitTransaction) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF001D3D)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = SecondaryCyan.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = SecondaryCyan)
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.amount, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Token: ${tx.tokenCode.take(12)}...", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.4f))
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text("+${tx.unitsBought}", fontWeight = FontWeight.ExtraBold, color = SecondaryCyan, fontSize = 18.sp)
                Text(tx.date, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.3f))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    UNITPAYTheme(darkTheme = true) {
        MainNavigation()
    }
}