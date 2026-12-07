package com.acnesia.styleverse.ui

import android.content.Context
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acnesia.styleverse.ai.OutfitResult
import com.acnesia.styleverse.ai.ProviderConfig
import com.acnesia.styleverse.ai.ProviderKind
import com.acnesia.styleverse.ai.ProviderSettingsStore
import com.acnesia.styleverse.ai.RecommendationEngine
import com.acnesia.styleverse.ai.RemoteStylistClient
import com.acnesia.styleverse.data.BackupManager
import com.acnesia.styleverse.data.CollageExporter
import com.acnesia.styleverse.data.CollageLook
import com.acnesia.styleverse.data.ClothingEntity
import com.acnesia.styleverse.data.LookEntity
import com.acnesia.styleverse.data.StyleverseDatabase
import com.acnesia.styleverse.data.StyleverseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import androidx.core.content.FileProvider

private data class StyleRequest(val style: String, val occasion: String, val detail: String, val requiredId: Long?)

@Composable
fun StyleVerseApp(context: Context) {
    val settings = remember { context.getSharedPreferences("styleverse_settings", Context.MODE_PRIVATE) }
    var appearance by remember { mutableStateOf(settings.getString("appearance", "AUTO") ?: "AUTO") }
    StyleVerseTheme(appearance) {
        StyleVerseContent(context, settings, appearance, onAppearance = { value ->
            appearance = value
            settings.edit().putString("appearance", value).apply()
        })
    }
}

@Composable
private fun StyleVerseContent(
    context: Context,
    settings: android.content.SharedPreferences,
    appearance: String,
    onAppearance: (String) -> Unit
) {
    val db = remember { StyleverseDatabase.get(context) }
    val repository = remember { StyleverseRepository(db.dao()) }
    val providerStore = remember { ProviderSettingsStore(context) }
    val remoteClient = remember { RemoteStylistClient() }
    val backupManager = remember { BackupManager(context, repository) }
    val clothes by repository.clothing.collectAsStateWithLifecycle(initialValue = emptyList())
    val looks by repository.looks.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var tabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    val tab = runCatching { MainTab.valueOf(tabName) }.getOrDefault(MainTab.HOME)
    var mode by remember { mutableStateOf(settings.getString("mode", "") ?: "") }
    var providerConfig by remember { mutableStateOf(providerStore.load()) }
    var status by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<GeneratedPreview?>(null) }
    var previewSaved by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showProviderSettings by remember { mutableStateOf(false) }
    var showConsent by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showFirstRun by remember { mutableStateOf(mode.isBlank()) }
    var selectedClothingId by remember { mutableStateOf<Long?>(null) }
    var pendingPhotoPath by remember { mutableStateOf("") }
    var pendingRequest by remember { mutableStateOf<StyleRequest?>(null) }
    var modelList by remember { mutableStateOf(emptyList<String>()) }
    var modelListProvider by remember { mutableStateOf<ProviderKind?>(null) }
    var loadingModels by remember { mutableStateOf(false) }
    var secretRevision by remember { mutableIntStateOf(0) }
    val configuredProviders = remember(secretRevision) { providerStore.configuredProviders() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { copyPhoto(context, uri) }
            pendingPhotoPath = path ?: ""
            if (path == null) status = "La photo n'a pas pu être importée."
        }
    }
    var cameraPhotoPath by rememberSaveable { mutableStateOf("") }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraPhotoPath.isNotBlank() && File(cameraPhotoPath).length() > 0L) {
            pendingPhotoPath = cameraPhotoPath
        } else {
            cameraPhotoPath.takeIf(String::isNotBlank)?.let(::File)?.delete()
            status = "La photo n'a pas pu être enregistrée."
        }
        cameraPhotoPath = ""
    }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            status = "Création de la sauvegarde…"
            runCatching { withContext(Dispatchers.IO) { backupManager.export(uri) } }
                .onSuccess { status = "Sauvegarde créée. Photos incluses, clé API exclue." }
                .onFailure { status = "Échec de la sauvegarde : ${it.message ?: "erreur inconnue"}" }
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            status = "Restauration en cours…"
            runCatching { withContext(Dispatchers.IO) { backupManager.restore(uri) } }
                .onSuccess { status = "Restauration terminée : ${it.clothing} vêtements et ${it.looks} looks." }
                .onFailure { status = "Sauvegarde non restaurée : ${it.message ?: "fichier invalide"}" }
        }
    }

    LaunchedEffect(status) { if (status.isNotBlank()) snackbar.showSnackbar(status) }

    fun chooseMode(value: String) {
        mode = value
        settings.edit().putString("mode", value).apply()
        showFirstRun = false
        if (value == "REMOTE") showProviderSettings = true
    }

    fun finishLocal(request: StyleRequest) {
        scope.launch {
            isGenerating = true
            preview = null
            previewSaved = false
            status = ""
            val recentlyUsed = looks.take(4).flatMap { it.ids() }.toSet()
            val preferenceWeights = mutableMapOf<Long, Float>()
            looks.filter { it.rating != 0 }.forEach { look ->
                look.ids().forEach { id -> preferenceWeights[id] = (preferenceWeights[id] ?: 0f) + look.rating * 2f }
            }
            val result = withContext(Dispatchers.Default) {
                RecommendationEngine.create(clothes, request.style, request.occasion, recentlyUsed, request.requiredId, preferenceWeights)
            }
            when (result) {
                is OutfitResult.Ready -> {
                    preview = GeneratedPreview(result.plan, request.style, request.occasion, "OFFLINE")
                    status = "Proposition hors ligne calculée à partir de ton dressing."
                }
                is OutfitResult.Missing -> status = result.message
                is OutfitResult.Invalid -> status = result.message
            }
            isGenerating = false
        }
    }

    fun finishRemote(request: StyleRequest) {
        scope.launch {
            isGenerating = true
            preview = null
            previewSaved = false
            status = ""
            val key = providerStore.apiKey(providerConfig.provider)
            if (key.isNullOrBlank() && providerConfig.provider != ProviderKind.OLLAMA) {
                isGenerating = false
                status = "Aucune clé API enregistrée. Configure ton fournisseur dans Profil."
                return@launch
            }
            try {
                val recentIds = looks.take(4).flatMap { it.ids() }.toSet()
                val response = withContext(Dispatchers.IO) {
                    remoteClient.createLook(providerConfig, key.orEmpty(), clothes, request.style, request.occasion, recentIds, request.detail)
                }
                val validated = withContext(Dispatchers.Default) {
                    val weights = mutableMapOf<Long, Float>()
                    looks.filter { it.rating != 0 }.forEach { look -> look.ids().forEach { id -> weights[id] = (weights[id] ?: 0f) + look.rating * 2f } }
                    RecommendationEngine.validateRemote(response.ids, clothes, request.style, request.occasion, response.explanation, weights)
                }
                when (validated) {
                    is OutfitResult.Ready -> {
                        if (request.requiredId != null && request.requiredId !in validated.plan.itemIds) {
                            status = "Le modèle n'a pas respecté la pièce imposée. Aucune tenue n'a été enregistrée."
                        } else {
                            preview = GeneratedPreview(validated.plan, request.style, request.occasion, "DISTANT")
                            status = "Tenue reçue et vérifiée contre les vêtements disponibles."
                        }
                    }
                    is OutfitResult.Invalid -> status = "Réponse refusée : ${validated.message}"
                    is OutfitResult.Missing -> status = validated.message
                }
            } catch (error: Exception) {
                status = remoteClient.userFacingError(error)
            } finally {
                isGenerating = false
            }
        }
    }

    fun shareCollage(collage: CollageLook) {
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) { CollageExporter.create(context, collage) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "StyleVerse · ${collage.style} / ${collage.occasion}\n${collage.clothes.joinToString(" + ") { it.name }}")
                    clipData = ClipData.newUri(context.contentResolver, "StyleVerse look", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Partager ce look").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { status = "Image non exportée : ${it.message?.take(160) ?: "erreur inconnue"}" }
        }
    }

    val tabs = listOf(
        Triple(MainTab.HOME, Icons.Outlined.Home, "Accueil"),
        Triple(MainTab.CLOSET, Icons.Outlined.Checkroom, "Dressing"),
        Triple(MainTab.STYLIST, Icons.Outlined.AutoAwesome, "Styliste"),
        Triple(MainTab.LOOKS, Icons.Outlined.BookmarkBorder, "Looks"),
        Triple(MainTab.PROFILE, Icons.Outlined.Person, "Profil")
    )

    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0), containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                tabs.forEach { (destination, icon, label) ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { tabName = destination.name },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                MainTab.HOME -> HomeScreen(
                    clothes = clothes,
                    recent = looks.firstOrNull(),
                    lookCount = looks.size,
                    onOpenCloset = { tabName = MainTab.CLOSET.name },
                    onOpenStylist = { tabName = MainTab.STYLIST.name },
                    onOpenLooks = { tabName = MainTab.LOOKS.name }
                )
                MainTab.CLOSET -> DressingScreen(clothes, onAdd = { pendingPhotoPath = ""; showAdd = true }) { item -> selectedClothingId = item.id }
                MainTab.STYLIST -> StylistScreen(
                    clothes = clothes,
                    mode = mode.ifBlank { "OFFLINE" },
                    providerLabel = providerConfig.provider.label,
                    isConfigured = (providerConfig.provider in configuredProviders || providerConfig.provider == ProviderKind.OLLAMA) && providerConfig.model.isNotBlank() && providerConfig.endpoint.isNotBlank(),
                    preview = preview,
                    savedPreview = previewSaved,
                    isGenerating = isGenerating,
                    notice = status,
                    onModeChange = ::chooseMode,
                    onGenerate = { style, occasion, detail, required ->
                        val request = StyleRequest(style, occasion, detail, required)
                        if (mode == "REMOTE") {
                            if (!(providerConfig.provider in configuredProviders || providerConfig.provider == ProviderKind.OLLAMA) || providerConfig.model.isBlank()) {
                                status = "Configure un fournisseur et choisis un modèle dans Profil."
                                tabName = MainTab.PROFILE.name
                                showProviderSettings = true
                            } else {
                                pendingRequest = request
                                showConsent = true
                            }
                        } else if (mode == "MANUAL") {
                            status = "Choisis le mode hors ligne ou configure une IA distante pour composer un look."
                        } else finishLocal(request)
                    },
                    onSave = {
                        val current = preview
                        if (current != null) {
                            scope.launch {
                                repository.saveLook(
                                    LookEntity(
                                        title = "${current.style} · ${current.occasion}",
                                        style = current.style,
                                        occasion = current.occasion,
                                        itemIds = current.plan.itemIds.joinToString(","),
                                        score = current.plan.score,
                                        explanation = current.plan.explanation,
                                        source = current.source
                                    )
                                )
                                previewSaved = true
                                status = "Look enregistré dans ta galerie."
                            }
                        }
                    },
                    onOpenSettings = { tabName = MainTab.PROFILE.name; showProviderSettings = true },
                    onShare = {
                        val current = preview
                        if (current != null) {
                            val items = current.plan.itemIds.mapNotNull { id -> clothes.firstOrNull { it.id == id } }
                            shareCollage(CollageLook(current.style, current.occasion, current.plan.score, items))
                        }
                    }
                )
                MainTab.LOOKS -> LooksScreen(
                    looks = looks,
                    clothes = clothes,
                    onRate = { id, rating -> scope.launch { repository.rateLook(id, rating) } },
                    onWorn = { id -> scope.launch { repository.markWorn(id); status = "Look ajouté à ton historique." } },
                    onShare = { look ->
                        shareCollage(CollageLook(look.style, look.occasion, look.score, look.ids().mapNotNull { id -> clothes.firstOrNull { it.id == id } }))
                    },
                    onDelete = { id -> scope.launch { repository.deleteLook(id); status = "Look supprimé." } }
                )
                MainTab.PROFILE -> ProfileScreen(
                    mode = mode.ifBlank { "MANUAL" },
                    config = providerConfig,
                    keyConfigured = providerConfig.provider in configuredProviders,
                    appearance = appearance,
                    clothingCount = clothes.size,
                    lookCount = looks.size,
                    status = status,
                    onModeChange = ::chooseMode,
                    onOpenSettings = { showProviderSettings = true },
                    onAppearance = onAppearance,
                    onExport = { exportBackup.launch("StyleVerse-sauvegarde.zip") },
                    onImport = { importBackup.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    onDeleteAll = { showClearConfirm = true }
                )
            }
        }
    }

    if (showFirstRun) FirstRunDialog(::chooseMode)

    if (showAdd) AddClothingDialog(
        imagePath = pendingPhotoPath,
        onPickImage = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onTakePhoto = {
            runCatching {
                val directory = File(context.filesDir, "clothing").apply { mkdirs() }
                val target = File(directory, "${UUID.randomUUID()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                cameraPhotoPath = target.absolutePath
                camera.launch(uri)
            }.onFailure {
                cameraPhotoPath.takeIf(String::isNotBlank)?.let(::File)?.delete()
                cameraPhotoPath = ""
                status = "Impossible d'ouvrir l'appareil photo : ${it.message?.take(120) ?: "erreur"}"
            }
        },
        onDismiss = { showAdd = false; pendingPhotoPath = "" },
        onSave = { item ->
            scope.launch {
                repository.saveClothing(item.copy(imagePath = pendingPhotoPath))
                showAdd = false
                pendingPhotoPath = ""
                status = "Pièce ajoutée à ton dressing."
            }
        }
    )

    val selectedItem = selectedClothingId?.let { id -> clothes.firstOrNull { it.id == id } }
    if (selectedItem != null) ClothingDetailDialog(
        item = selectedItem,
        onDismiss = { selectedClothingId = null },
        onSave = { item -> scope.launch { repository.saveClothing(item); selectedClothingId = null; status = "Pièce modifiée." } },
        onFavorite = { scope.launch { repository.setFavorite(selectedItem.id, !selectedItem.isFavorite) } },
        onLaundry = { scope.launch { repository.setLaundry(selectedItem.id, !selectedItem.isLaundry) } },
        onDelete = { scope.launch {
            repository.deleteClothing(selectedItem.id)
            withContext(Dispatchers.IO) { selectedItem.imagePath.takeIf(String::isNotBlank)?.let(::File)?.delete() }
            selectedClothingId = null
            status = "Pièce supprimée."
        } }
    )

    if (showProviderSettings) ProviderSettingsDialog(
        initial = providerConfig,
        existingKeys = configuredProviders,
        onDismiss = { showProviderSettings = false },
        onSave = { config, newKey ->
            providerStore.save(config)
            if (newKey.isNotBlank()) providerStore.saveApiKey(config.provider, newKey)
            providerConfig = config
            secretRevision++
            showProviderSettings = false
            status = "Configuration enregistrée sur ce téléphone."
        },
        onTest = { config, enteredKey ->
            val key = enteredKey.takeIf { it.isNotBlank() } ?: providerStore.apiKey(config.provider).orEmpty()
            providerConfig = config
            providerStore.save(config)
            if (enteredKey.isNotBlank()) providerStore.saveApiKey(config.provider, enteredKey)
            secretRevision++
            if (key.isBlank() && config.provider != ProviderKind.OLLAMA) {
                status = "Saisis une clé API pour tester ce fournisseur."
            } else {
                loadingModels = true
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { remoteClient.listModels(config, key) } }
                        .onSuccess { models ->
                            modelList = models
                            modelListProvider = config.provider
                            status = if (models.isEmpty()) "Connexion reçue, aucun modèle listé par ce serveur." else "Connexion réussie · ${models.size} modèles récupérés."
                        }
                        .onFailure { status = remoteClient.userFacingError(it) }
                    loadingModels = false
                }
            }
        },
        models = modelList,
        modelsProvider = modelListProvider,
        isLoadingModels = loadingModels,
        onClearKey = { provider -> providerStore.clearApiKey(provider); secretRevision++; status = "Clé ${provider.label} effacée." }
    )

    if (showConsent) CloudConsentDialog(
        providerName = providerConfig.provider.label,
        onCancel = { showConsent = false; pendingRequest = null },
        onContinue = {
            showConsent = false
            pendingRequest?.let(::finishRemote)
            pendingRequest = null
        }
    )

    if (showClearConfirm) AlertDialog(
        onDismissRequest = { showClearConfirm = false },
        title = { Text("Supprimer toutes les données ?") },
        text = { Text("Cette action efface le dressing, les looks, les photos, les préférences et la clé API de ce téléphone.") },
        confirmButton = {
            TextButton(onClick = {
                showClearConfirm = false
                scope.launch {
                    db.dao().deleteAllClothing()
                    db.dao().deleteAllLooks()
                    providerStore.clearAllApiKeys()
                    settings.edit().clear().apply()
                    withContext(Dispatchers.IO) { File(context.filesDir, "clothing").deleteRecursively() }
                    mode = "MANUAL"
                    appearance = "AUTO"
                    providerConfig = ProviderConfig()
                    settings.edit().putString("mode", mode).putString("appearance", appearance).apply()
                    preview = null
                    previewSaved = false
                    secretRevision++
                    status = "Toutes les données locales ont été supprimées."
                }
            }) { Text("Tout supprimer", color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Annuler") } }
    )
}

private fun copyPhoto(context: Context, uri: Uri): String? {
    val directory = File(context.filesDir, "clothing").apply { mkdirs() }
    val target = File(directory, "${UUID.randomUUID()}.image")
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                val buffer = ByteArray(32 * 1024)
                var total = 0L
                while (true) {
                    val size = input.read(buffer)
                    if (size < 0) break
                    total += size
                    require(total <= 80L * 1024 * 1024) { "L'image dépasse la limite de 80 Mo." }
                    output.write(buffer, 0, size)
                }
            }
        } ?: throw IllegalStateException("Photo inaccessible")
        require(target.length() > 0L) { "Le fichier image est vide." }
        target.absolutePath
    }.onFailure { target.delete() }.getOrNull()
}
