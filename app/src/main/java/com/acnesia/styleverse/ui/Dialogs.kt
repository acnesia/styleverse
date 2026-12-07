package com.acnesia.styleverse.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.acnesia.styleverse.ai.ProviderConfig
import com.acnesia.styleverse.ai.ProviderKind
import com.acnesia.styleverse.ai.endpointContainsCredential
import com.acnesia.styleverse.data.ClothingEntity

@Composable
fun FirstRunDialog(onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = { onSelect("MANUAL") },
        title = { Text("Bienvenue dans StyleVerse") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Construis ton dressing, puis choisis comment tu veux composer tes looks.")
                ModeChoice(Icons.Outlined.WifiOff, "Hors ligne", "Moteur de règles local, sans compte ni réseau. Ce n'est pas un modèle génératif.") { onSelect("OFFLINE") }
                ModeChoice(Icons.Outlined.Cloud, "Connecter une IA", "Utilise ta clé personnelle. Le coût éventuel dépend de ton fournisseur.") { onSelect("REMOTE") }
                ModeChoice(Icons.Outlined.AutoAwesome, "Découvrir manuellement", "Gère ton dressing sans génération automatique.") { onSelect("MANUAL") }
                Text("Cette version ne propose pas de génération locale par modèle ni d'analyse automatique des images.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
        },
        confirmButton = { TextButton(onClick = { onSelect("OFFLINE") }) { Text("Commencer hors ligne") } },
        dismissButton = { TextButton(onClick = { onSelect("MANUAL") }) { Text("Plus tard") } }
    )
}

@Composable
private fun ModeChoice(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f))
            }
        }
    }
}

@Composable
fun AddClothingDialog(
    imagePath: String,
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (ClothingEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("T-shirts") }
    var color by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Casual") }
    var pattern by remember { mutableStateOf("Uni") }
    var material by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("Toutes saisons") }
    var formality by remember { mutableFloatStateOf(2f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une pièce") },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ajoute la photo puis complète les détails. Rien n'est analysé ou envoyé automatiquement.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickImage, modifier = Modifier.weight(1f)) {
                        Text(if (imagePath.isBlank()) "Galerie" else "Photo sélectionnée ✓")
                    }
                    OutlinedButton(onClick = onTakePhoto) { Text("Photo") }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nom de la pièce") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.acnesia.styleverse.ai.ClothingCategories.all.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option) }) }
                        }
                    }
                }
                OutlinedTextField(color, { color = it }, label = { Text("Couleur principale") }, placeholder = { Text("Noir, beige, bleu…") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(pattern, { pattern = it }, label = { Text("Motif") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(material, { material = it }, label = { Text("Matière (facultatif)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(style, { style = it }, label = { Text("Style") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(season, { season = it }, label = { Text("Saison") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Formalité : ${formality.toInt()}/5", style = MaterialTheme.typography.labelMedium)
                Slider(value = formality, onValueChange = { formality = it }, valueRange = 1f..5f, steps = 3)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) onSave(ClothingEntity(
                    name = name.trim(), category = category, primaryColor = color.ifBlank { "Inconnue" },
                    pattern = pattern.trim(), material = material.trim(), style = style.trim().ifBlank { "Casual" },
                    season = season.trim().ifBlank { "Toutes saisons" }, formality = formality.toInt(),
                    imagePath = imagePath
                ))
            }, enabled = name.isNotBlank()) { Text("Ajouter au dressing") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
fun ClothingDetailDialog(
    item: ClothingEntity,
    onDismiss: () -> Unit,
    onSave: (ClothingEntity) -> Unit,
    onFavorite: () -> Unit,
    onLaundry: () -> Unit,
    onDelete: () -> Unit
) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var color by remember(item.id) { mutableStateOf(item.primaryColor) }
    var secondaryColor by remember(item.id) { mutableStateOf(item.secondaryColor) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var style by remember(item.id) { mutableStateOf(item.style) }
    var pattern by remember(item.id) { mutableStateOf(item.pattern) }
    var material by remember(item.id) { mutableStateOf(item.material) }
    var fit by remember(item.id) { mutableStateOf(item.fit) }
    var season by remember(item.id) { mutableStateOf(item.season) }
    var formality by remember(item.id) { mutableFloatStateOf(item.formality.coerceIn(1, 5).toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PhotoTile(item.imagePath, Modifier.fillMaxWidth().then(Modifier.heightIn(min = 180.dp, max = 180.dp)))
                OutlinedTextField(name, { name = it }, label = { Text("Nom") }, modifier = Modifier.fillMaxWidth())
                Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                Column {
                    com.acnesia.styleverse.ai.ClothingCategories.all.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option) }) }
                        }
                    }
                }
                OutlinedTextField(color, { color = it }, label = { Text("Couleur principale") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(secondaryColor, { secondaryColor = it }, label = { Text("Couleur secondaire") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pattern, { pattern = it }, label = { Text("Motif") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(material, { material = it }, label = { Text("Matière") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fit, { fit = it }, label = { Text("Coupe") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(style, { style = it }, label = { Text("Style") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(season, { season = it }, label = { Text("Saison") }, modifier = Modifier.fillMaxWidth())
                Text("Formalité : ${formality.toInt()}/5", style = MaterialTheme.typography.labelMedium)
                Slider(value = formality, onValueChange = { formality = it }, valueRange = 1f..5f, steps = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onFavorite) { Text(if (item.isFavorite) "Retirer des favoris" else "Ajouter aux favoris") }
                    TextButton(onClick = onLaundry) { Text(if (item.isLaundry) "Remettre disponible" else "Marquer au linge") }
                }
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Supprimer la pièce") }
            }
        },
        confirmButton = { Button(onClick = { onSave(item.copy(
            name = name.trim(), category = category, primaryColor = color.trim().ifBlank { "Inconnue" },
            secondaryColor = secondaryColor.trim(), pattern = pattern.trim().ifBlank { "Uni" },
            material = material.trim(), fit = fit.trim(), style = style.trim().ifBlank { "Casual" },
            season = season.trim().ifBlank { "Toutes saisons" }, formality = formality.toInt()
        )) }, enabled = name.isNotBlank()) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fermer") } }
    )
}

@Composable
fun CloudConsentDialog(providerName: String, onContinue: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { androidx.compose.material3.Icon(Icons.Outlined.Lock, contentDescription = null) },
        title = { Text("Confirmer l'envoi") },
        text = { Text("Les noms, catégories, couleurs et détails des vêtements de ton dressing seront envoyés à $providerName pour créer cette tenue. Les photos ne sont pas envoyées par StyleVerse. Ton fournisseur peut facturer l'appel selon ton offre. Aucun basculement automatique n'aura lieu.") },
        confirmButton = { Button(onClick = onContinue) { Text("Envoyer une demande") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Annuler") } }
    )
}

@Composable
fun ProviderSettingsDialog(
    initial: ProviderConfig,
    existingKeys: Set<ProviderKind>,
    onDismiss: () -> Unit,
    onSave: (ProviderConfig, String) -> Unit,
    onTest: (ProviderConfig, String) -> Unit,
    models: List<String>,
    modelsProvider: ProviderKind?,
    isLoadingModels: Boolean,
    onClearKey: (ProviderKind) -> Unit
) {
    var provider by remember { mutableStateOf(initial.provider) }
    var endpoint by remember(initial.provider) { mutableStateOf(initial.endpoint.ifBlank { initial.provider.defaultEndpoint }) }
    var model by remember { mutableStateOf(initial.model) }
    var apiKey by remember { mutableStateOf("") }
    var temperature by remember { mutableFloatStateOf(initial.temperature) }
    var tokenText by remember { mutableStateOf(initial.maxTokens.toString()) }
    var timeoutText by remember { mutableStateOf(initial.timeoutSeconds.toString()) }
    var providerMenu by remember { mutableStateOf(false) }
    val unsafeEndpoint = endpointContainsCredential(endpoint)
    fun buildConfig() = ProviderConfig(
        provider = provider,
        endpoint = endpoint,
        model = model,
        temperature = temperature,
        maxTokens = tokenText.toIntOrNull()?.coerceIn(64, 4096) ?: 700,
        timeoutSeconds = timeoutText.toIntOrNull()?.coerceIn(5, 120) ?: 35
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connexion IA") },
        text = {
            Column(Modifier.heightIn(max = 610.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Toutes les requêtes partent uniquement après confirmation. Les photos ne sont pas envoyées.", style = MaterialTheme.typography.bodySmall)
                Box {
                    OutlinedButton(onClick = { providerMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(provider.label) }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        ProviderKind.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(option.label) }, onClick = {
                                if (provider != option) apiKey = ""
                                provider = option
                                endpoint = option.defaultEndpoint
                                model = ""
                                providerMenu = false
                            })
                        }
                    }
                }
                OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Adresse du serveur API") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                if (unsafeEndpoint) Text("Ne colle pas de clé ou de jeton dans l'adresse. Utilise le champ Clé API.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                OutlinedTextField(model, { model = it }, label = { Text("Modèle") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (models.isNotEmpty() && modelsProvider == provider) {
                    Text("Modèles disponibles", style = MaterialTheme.typography.labelMedium)
                    models.take(12).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.forEach { option -> FilterChip(selected = model == option, onClick = { model = option }, label = { Text(option, maxLines = 1) }) }
                        }
                    }
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Clé API") },
                    placeholder = { Text(if (provider in existingKeys) "Clé enregistrée — vide pour conserver" else "Colle ta clé API") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                if (provider in existingKeys) Text("La clé ${provider.label} est chiffrée avec Android Keystore.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Température ${"%.2f".format(temperature)}", style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..1.5f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(tokenText, { tokenText = it.filter(Char::isDigit).take(4) }, label = { Text("Tokens max") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(timeoutText, { timeoutText = it.filter(Char::isDigit).take(3) }, label = { Text("Délai · sec") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Text("Les clés et paramètres restent sur ce téléphone. StyleVerse ne conserve aucun historique de requêtes dans un serveur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                OutlinedButton(onClick = { onTest(buildConfig(), apiKey) }, enabled = !isLoadingModels && !unsafeEndpoint) {
                    if (isLoadingModels) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Tester et charger les modèles")
                }
                Button(onClick = { onSave(buildConfig(), apiKey) }, modifier = Modifier.padding(top = 4.dp), enabled = !unsafeEndpoint) { Text("Enregistrer") }
            }
        },
        dismissButton = {
            Row {
                if (provider in existingKeys) TextButton(onClick = { onClearKey(provider) }) { Text("Effacer la clé") }
                TextButton(onClick = onDismiss) { Text("Fermer") }
            }
        }
    )
}
