package com.Upermarket.upermarket

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import com.benjamin.upermarket.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.io.File
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

data class Recipe(
    val title: String,
    val description: String,
    val time: String,
    val difficulty: String,
    val imageRes: Int,
    val rating: String = "4.9",
    val ingredients: List<String> = emptyList()
)

data class ChefMessage(
    val text: String,
    val isUser: Boolean,
    val recipes: List<Recipe> = emptyList(),
    val isTyping: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun ChefScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // --- GESTION PERMISSION AUDIO ---
    var hasAudioPermission by remember { 
        mutableStateOf(android.content.pm.PackageManager.PERMISSION_GRANTED == 
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)) 
    }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted -> hasAudioPermission = isGranted }
    
    val audioRecorder = remember { AudioRecorder(context) }
    val openAIApi = remember { OpenAIApi.create() }
    val apiKey = ""

    // --- MOTEUR VOCAL AMÉLIORÉ ---
    val tts = remember { mutableStateOf<TextToSpeech?>(null) }
    val isIAParlant = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.value?.let { 
                    it.language = Locale.FRENCH
                    it.setPitch(1.0f)
                    it.setSpeechRate(1.0f)
                }
            }
        }
        // Détecter la fin de la parole pour arrêter l'animation
        ttsInstance.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { scope.launch { isIAParlant.value = true } }
            override fun onDone(utteranceId: String?) { scope.launch { isIAParlant.value = false } }
            override fun onError(utteranceId: String?) { scope.launch { isIAParlant.value = false } }
        })
        tts.value = ttsInstance
    }

    // Fonction pour faire parler l'IA proprement
    val parler: (String) -> Unit = { texte ->
        tts.value?.let {
            isIAParlant.value = true
            it.speak(texte, TextToSpeech.QUEUE_FLUSH, null, "UtteranceID")
            // On peut détecter quand elle a fini de parler si besoin
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.value?.stop()
            tts.value?.shutdown()
        }
    }

    var isVocalMode by remember { mutableStateOf(true) } 
    var isListening by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }

    var messages by remember { 
        mutableStateOf(listOf(
            ChefMessage(
                "Bonjour ! Je suis UperChef AI. Comment puis-je vous aider aujourd'hui ?",
                false
            )
        )) 
    }
    var inputText by remember { mutableStateOf("") }
    var selectedRecipeForIngredients by remember { mutableStateOf<Recipe?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) { 
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(50.dp))
            
            // --- TOP NAVIGATION SWITCHER ---
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp)
                    .width(240.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color.Black.copy(alpha = 0.05f),
                shadowElevation = 0.dp
            ) {
                Row(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight().clickable { isVocalMode = true },
                        shape = RoundedCornerShape(22.dp),
                        color = if (isVocalMode) Color.White else Color.Transparent,
                        shadowElevation = if (isVocalMode) 4.dp else 0.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Mic, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Vocal", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight().clickable { isVocalMode = false },
                        shape = RoundedCornerShape(22.dp),
                        color = if (!isVocalMode) Color.White else Color.Transparent,
                        shadowElevation = if (!isVocalMode) 4.dp else 0.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            AsyncImage(
                                model = R.drawable.chat,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                error = rememberVectorPainter(Icons.Rounded.Chat),
                                fallback = rememberVectorPainter(Icons.Rounded.Chat)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Chat", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                        }
                    }
                }
            }

            // --- ANIMATED PAGES ---
            AnimatedContent(
                targetState = isVocalMode,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (targetState) {
                        slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                    } else {
                        slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                    }
                }, label = ""
            ) { vocal ->
                if (vocal) {
                    VocalPage(isListening, isThinking, isIAParlant.value)
                } else {
                    ChatPage(messages, listState, onRecipeClick = { selectedRecipeForIngredients = it })
                }
            }
        }

        // --- BOTTOM ACTION BAR ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .navigationBarsPadding()
        ) {
            if (isVocalMode) {
                Surface(
                    onClick = { 
                        if (!hasAudioPermission) {
                            permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (!isListening) {
                                isListening = true
                                val file = File(context.cacheDir, "audio_record.m4a")
                                try {
                                    audioRecorder.startRecording(file)
                                } catch (e: Exception) {
                                    isListening = false
                                    messages = messages + ChefMessage("Erreur micro : ${e.localizedMessage}", false)
                                }
                            } else {
                                isListening = false
                                audioRecorder.stopRecording()
                                scope.launch {
                                    isThinking = true
                                    try {
                                        val file = File(context.cacheDir, "audio_record.m4a")
                                        val requestFile = file.asRequestBody("audio/mpeg".toMediaType())
                                        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
                                        val model = "whisper-1".toRequestBody("text/plain".toMediaType())
                                        
                                        val transcription = openAIApi.transcribe(body, model, "Bearer $apiKey")
                                        val userText = transcription.text
                                        
                                        messages = messages + ChefMessage(userText, true)
                                        
                                        // --- CONSTRUCTION DE LA MÉMOIRE ---
                                        val history = messages.takeLast(10).map { 
                                            ChatMessage(role = if(it.isUser) "user" else "assistant", content = it.text)
                                        }
                                        val chatRequest = ChatRequest(
                                            messages = listOf(
                                                ChatMessage("system", "Tu es UperChef, un expert culinaire Cali. Réponds de manière concise et amicale. Tu te souviens de la discussion précédente.")
                                            ) + history
                                        )
                                        // ----------------------------------

                                        val response = openAIApi.getChatCompletion(chatRequest, "Bearer $apiKey")
                                        val botText = response.choices.first().message.content
                                        
                                        // Faire parler l'IA avec la nouvelle fonction
                                        parler(botText)

                                        messages = messages + simulateChefResponse(userText).copy(text = botText)
                                    } catch (e: Exception) {
                                        val errorMsg = when {
                                            e.message?.contains("401") == true -> "Ton accès OpenAI n'est pas autorisé. Vérifie ta clé."
                                            e.message?.contains("429") == true -> "Je n'ai plus de jetons pour parler. Il faut recharger mon compte OpenAI."
                                            else -> "J'ai un petit problème de connexion, réessaie dans un instant."
                                        }
                                        // On fait parler l'IA même pour l'erreur !
                                        parler(errorMsg)
                                        messages = messages + ChefMessage(errorMsg, false)
                                    } finally {
                                        isThinking = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.size(80.dp).align(Alignment.Center).shadow(12.dp, CircleShape),
                    shape = CircleShape,
                    color = if(isListening) Color(0xFFFF5252) else Color.Black
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if(isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, modifier = Modifier.size(36.dp), tint = Color.White)
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Black,
                    shadowElevation = 8.dp
                ) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                            decorationBox = { innerTextField ->
                                if (inputText.isEmpty()) Text("Demandez une recette...", color = Color.White.copy(alpha = 0.5f))
                                innerTextField()
                            }
                        )
                        IconButton(onClick = {
                            if (inputText.isNotBlank()) {
                                val userMsg = inputText
                                messages = messages + ChefMessage(userMsg, true)
                                inputText = ""
                                scope.launch { 
                                    isThinking = true
                                    try {
                                        // --- MÉMOIRE POUR LE CHAT ---
                                        val history = messages.takeLast(10).map { 
                                            ChatMessage(role = if(it.isUser) "user" else "assistant", content = it.text)
                                        }
                                        val chatRequest = ChatRequest(
                                            messages = listOf(
                                                ChatMessage("system", "Tu es UperChef, un expert culinaire Cali. Réponds de manière concise et amicale. Tu te souviens de la discussion précédente.")
                                            ) + history
                                        )
                                        // ----------------------------

                                        val response = openAIApi.getChatCompletion(chatRequest, "Bearer $apiKey")
                                        val botText = response.choices.first().message.content
                                        
                                        // Faire parler l'IA
                                        parler(botText)

                                        messages = messages + simulateChefResponse(userMsg).copy(text = botText)
                                    } catch(e: Exception) {
                                        messages = messages + ChefMessage("Erreur de connexion.", false)
                                    } finally {
                                        isThinking = false
                                    }
                                }
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, null, tint = Color.White)
                        }
                    }
                }
            }
        }

        if (selectedRecipeForIngredients != null) {
            ModalBottomSheet(onDismissRequest = { selectedRecipeForIngredients = null }, containerColor = Color.White, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
                IngredientsDetailSheet(recipe = selectedRecipeForIngredients!!)
            }
        }
    }
}

@Composable
fun VocalPage(isListening: Boolean, isThinking: Boolean, isIAParlant: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "")
    
    // Pulsation plus rapide et forte quand ça s'active
    val pulseDuration = if (isListening || isThinking || isIAParlant) 800 else 2500
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening || isThinking || isIAParlant) 1.2f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = ""
    )

    val opacity by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = ""
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .graphicsLayer(
                    scaleX = pulseScale,
                    scaleY = pulseScale,
                    alpha = opacity
                ),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = R.drawable.capture_d__cran_2026_04_08_065157,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                error = rememberVectorPainter(Icons.Rounded.Face),
                fallback = rememberVectorPainter(Icons.Rounded.Face)
            )
            
            Box(
                modifier = Modifier
                    .size(500.dp, 150.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF).copy(alpha = if(isListening || isThinking) 0.4f else 0.1f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun ChatPage(messages: List<ChefMessage>, listState: androidx.compose.foundation.lazy.LazyListState, onRecipeClick: (Recipe) -> Unit) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 120.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(messages) { message -> ChefChatBubble(message, onRecipeClick) }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun IngredientsDetailSheet(recipe: Recipe) {
    var isAdding by remember { mutableStateOf(false) }
    var isDone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(64.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFFF8F9FA)) {
                AsyncImage(
                    model = recipe.imageRes,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = rememberVectorPainter(Icons.Rounded.Restaurant),
                    fallback = rememberVectorPainter(Icons.Rounded.Restaurant)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(recipe.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("${recipe.time} • ${recipe.difficulty}", color = Color(0xFF00C853), fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Ingrédients nécessaires", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.weight(weight = 1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recipe.ingredients) { ingredient ->
                Surface(modifier = Modifier.fillMaxWidth(), color = Color(0xFFF1F3F4), shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF00C853), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(ingredient, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { if (!isAdding && !isDone) { scope.launch { isAdding = true; delay(1200); isAdding = false; isDone = true; delay(2000); isDone = false } } },
            modifier = Modifier.fillMaxWidth().height(64.dp).shadow(12.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (isDone) Color(0xFF00C853) else Color.Black, contentColor = Color.White)
        ) {
            AnimatedContent(targetState = if (isAdding) "adding" else if (isDone) "done" else "idle", label = "") { state ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when(state) {
                        "adding" -> { CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 3.dp); Spacer(Modifier.width(12.dp)); Text("Ajout...", fontWeight = FontWeight.Bold) }
                        "done" -> { Icon(Icons.Rounded.Done, null, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(12.dp)); Text("Ajouté !", fontWeight = FontWeight.Bold) }
                        else -> { Icon(Icons.Rounded.ShoppingBag, null, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp)); Text("Tout ajouter", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ChefChatBubble(message: ChefMessage, onRecipeClick: (Recipe) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start) {
        if (message.text.isNotEmpty()) {
            Surface(
                color = if (message.isUser) Color.Black else Color.White,
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (message.isUser) 18.dp else 2.dp, bottomEnd = if (message.isUser) 2.dp else 18.dp),
                modifier = Modifier.widthIn(max = 300.dp).shadow(2.dp, RoundedCornerShape(18.dp))
            ) {
                Text(text = message.text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = if (message.isUser) Color.White else Color.Black, fontSize = 15.sp)
            }
        }
        if (message.recipes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                items(message.recipes) { recipe -> RecipeMiniCard(recipe, onCuisinerClick = { onRecipeClick(recipe) }) }
            }
        }
    }
}

@Composable
fun RecipeMiniCard(recipe: Recipe, onCuisinerClick: () -> Unit) {
    Card(modifier = Modifier.width(280.dp).shadow(8.dp, RoundedCornerShape(24.dp)), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column {
            Box(modifier = Modifier.height(160.dp).fillMaxWidth()) {
                AsyncImage(
                    model = recipe.imageRes,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    error = rememberVectorPainter(Icons.Rounded.Restaurant),
                    fallback = rememberVectorPainter(Icons.Rounded.Restaurant)
                )
                Surface(modifier = Modifier.padding(12.dp).align(Alignment.TopEnd), color = Color.White.copy(alpha = 0.9f), shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                        Text(" ${recipe.rating}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(recipe.title, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Text(" ${recipe.time} • ", color = Color.Gray, fontSize = 13.sp)
                    Text(recipe.difficulty, color = Color(0xFF00C853), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onCuisinerClick, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Black)) {
                    Text("Cuisiner", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun simulateChefResponse(input: String): ChefMessage {
    val low = input.lowercase()
    return when {
        low.contains("hot dog") || low.contains("hotdog") || low.contains("dog") -> ChefMessage(
            "Le Hot Dog, un classique Cali ! Voici mes versions préférées :",
            false,
            listOf(
                Recipe("Hot Dog New York", "Saucisse pur bœuf.", "10 min", "Facile", R.drawable.i30919_hot_dog_new_yorkais, ingredients = listOf("Pains Hot Dog", "Saucisses Francfort", "Oignons frits")),
                Recipe("Hot Dog Cali Style", "Version gourmande.", "12 min", "Moyen", R.drawable.screenshot_from_2026_03_16_18_47_23, ingredients = listOf("Pains artisanaux", "Avocat", "Piments")),
                Recipe("Hot Dog Bacon", "Enroulé de bacon.", "15 min", "Gourmet", R.drawable.tk_photo_2025_05_2025_2025_05_la_bacon_wrapped_hot_dogs_la_bacon_wrapped_hot_dogs_455, ingredients = listOf("Pains briochés", "Bacon fumé", "Cheddar"))
            )
        )
        low.contains("poulet") -> ChefMessage(
            "Le poulet Cali ! Voici mes meilleures idées :",
            false,
            listOf(
                Recipe("Poulet Curry Coco", "Crémeux.", "20 min", "Facile", R.drawable.pouletcurrycoco_4, ingredients = listOf("Blancs de poulet", "Lait de coco", "Curry")),
                Recipe("Suprême au Basilic", "Frais.", "35 min", "Moyen", R.drawable.chiken_tomate_basil, ingredients = listOf("Filets de poulet", "Tomates cerises", "Basilic")),
                Recipe("Wok de Poulet", "Express.", "15 min", "Express", R.drawable.wokdepoulet, ingredients = listOf("Aiguillettes", "Poivrons", "Sauce soja"))
            )
        )
        low.contains("boisson") || low.contains("soif") || low.contains("boire") -> ChefMessage(
            "Besoin de vous rafraîchir ? Voici quelques suggestions :",
            false,
            listOf(
                Recipe("Smoothie Tropical", "Frais et fruité.", "5 min", "Facile", R.drawable.smoothie_bowl_16df176, ingredients = listOf("Banane", "Mangue", "Jus d'orange")),
                Recipe("Café Glacé", "Énergisant.", "5 min", "Très facile", R.drawable.white_coffee_drink_coffee_tea_coffee_thumbnail, ingredients = listOf("Café", "Lait", "Glaçons")),
                Recipe("Thé Glacé Maison", "Désaltérant.", "10 min", "Facile", R.drawable.th__glac_, ingredients = listOf("Thé noir", "Citron", "Menthe"))
            )
        )
        else -> ChefMessage("Je connais des milliers de recettes ! Essayez de dire 'Hot dog' ou 'Poulet'.", false)
    }
}
