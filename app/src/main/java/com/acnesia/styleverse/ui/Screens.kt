package com.acnesia.styleverse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acnesia.styleverse.ai.ClothingCategories
import com.acnesia.styleverse.ai.OutfitPlan
import com.acnesia.styleverse.data.ClothingEntity
import com.acnesia.styleverse.data.LookEntity

enum class MainTab(val label: String) { HOME("Accueil"), CLOSET("Dressing"), STYLIST("Styliste"), LOOKS("Looks"), PROFILE("Profil") }

data class GeneratedPreview(val plan: OutfitPlan, val style: String, val occasion: String, val source: String)

@Composable
fun HomeScreen(clothes: List<ClothingEntity>, recent: LookEntity?, lookCount: Int, onOpenCloset: () -> Unit, onOpenStylist: () -> Unit, onOpenLooks: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PageHeader("STYLEVERSE · TON ESPACE", "Ton style, à toi.", "Un dressing plus clair. Des associations plus simples.")
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.13f)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Text("Le look qui te ressemble", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                Text("Compose une tenue à partir des vêtements que tu as vraiment ajoutés.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f))
                Button(onClick = onOpenStylist, shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
                    Text("Ouvrir mon styliste")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("DANS TON DRESSING", "${clothes.size}", "pièce${if (clothes.size == 1) "" else "s"}", Modifier.weight(1f), onOpenCloset)
            MetricCard("LOOKS ENREGISTRÉS", lookCount.toString(), if (lookCount == 0) "à découvrir" else "voir la galerie", Modifier.weight(1f), onOpenLooks)
        }
        if (recent != null) {
            Text("Ton dernier look", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val ids = recent.ids().toSet()
            val pieces = clothes.filter { it.id in ids }
            if (pieces.isNotEmpty()) LookCollage(pieces, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(recent.title, fontWeight = FontWeight.SemiBold)
                    Text("${recent.style} · ${recent.occasion}", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onOpenLooks) { Text("Tous les looks") }
            }
        } else {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Checkroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column {
                        Text("Commence par ton dressing", fontWeight = FontWeight.SemiBold)
                        Text("Ajoute quelques pièces pour créer ton premier look.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f))
                    }
                }
            }
        }
    }
}

@Composable
fun DressingScreen(clothes: List<ClothingEntity>, onAdd: () -> Unit, onSelect: (ClothingEntity) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Tout") }
    val filtered = clothes.filter { item ->
        (category == "Tout" || item.category == category) &&
            (query.isBlank() || item.name.contains(query, true) || item.primaryColor.contains(query, true) || item.style.contains(query, true))
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { PageHeader("TA COLLECTION", "Dressing", "${clothes.size} pièces enregistrées sur ce téléphone") }
            Button(onClick = onAdd, shape = RoundedCornerShape(15.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ajouter")
            }
        }
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Rechercher une pièce ou une couleur") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(end = 4.dp)) {
            val options = listOf("Tout") + ClothingCategories.all
            items(options) { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option) }) }
        }
        if (filtered.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Outlined.Checkroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text(if (clothes.isEmpty()) "Ton dressing commence ici" else "Aucune pièce trouvée", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (clothes.isEmpty()) "Ajoute une photo et décris la pièce." else "Essaie un autre filtre ou une autre recherche.", style = MaterialTheme.typography.bodySmall)
                if (clothes.isEmpty()) Button(onClick = onAdd, modifier = Modifier.padding(top = 10.dp)) { Text("Ajouter une pièce") }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 155.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) { items(filtered, key = { it.id }) { ClothingCard(it) { onSelect(it) } } }
        }
    }
}

@Composable
fun StylistScreen(
    clothes: List<ClothingEntity>,
    mode: String,
    providerLabel: String,
    isConfigured: Boolean,
    preview: GeneratedPreview?,
    savedPreview: Boolean,
    isGenerating: Boolean,
    notice: String,
    onModeChange: (String) -> Unit,
    onGenerate: (String, String, String, Long?) -> Unit,
    onSave: () -> Unit,
    onOpenSettings: () -> Unit,
    onShare: () -> Unit
) {
    var style by rememberSaveable { mutableStateOf("Casual") }
    var occasion by rememberSaveable { mutableStateOf("Quotidien") }
    var request by rememberSaveable { mutableStateOf("") }
    var requiredId by rememberSaveable { mutableStateOf<Long?>(null) }
    var requiredMenu by remember { mutableStateOf(false) }
    val styles = listOf("Casual", "Streetwear", "Chic", "Minimaliste", "Élégant", "Sportwear", "Old money", "Vintage", "Surprise")
    val occasions = listOf("Quotidien", "Travail", "Rendez-vous", "Soirée", "Vacances", "Sport")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(top = 16.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        PageHeader("STUDIO PERSONNEL", "Styliste IA", "Tes pièces sont la seule garde-robe utilisée.")
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("MOTEUR ACTIF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    FilterChip(selected = mode == "OFFLINE", onClick = { onModeChange("OFFLINE") }, label = { Text("Hors ligne") }, leadingIcon = { Icon(Icons.Outlined.WifiOff, null, modifier = Modifier.size(16.dp)) })
                    FilterChip(selected = mode == "REMOTE", onClick = { onModeChange("REMOTE") }, label = { Text("IA distante") }, leadingIcon = { Icon(Icons.Outlined.Cloud, null, modifier = Modifier.size(16.dp)) })
                    FilterChip(selected = mode == "MANUAL", onClick = { onModeChange("MANUAL") }, label = { Text("Manuel") })
                }
                Text(when (mode) {
                    "REMOTE" -> if (isConfigured) "$providerLabel · demande confirmée avant envoi" else "Configure un fournisseur et une clé API depuis le Profil."
                    "MANUAL" -> "La génération est désactivée. Tu peux gérer ton dressing sans demander de tenue."
                    else -> "Le moteur hors ligne classe tes pièces avec des règles de couleurs, de catégories et de formalité."
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.67f))
                if (mode == "REMOTE" && !isConfigured) OutlinedButton(onClick = onOpenSettings) { Text("Configurer mon fournisseur") }
            }
        }
        Text("L'occasion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) { items(occasions) { item -> FilterChip(selected = occasion == item, onClick = { occasion = item }, label = { Text(item) }) } }
        Text("L'ambiance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) { items(styles) { item -> FilterChip(selected = style == item, onClick = { style = item }, label = { Text(item) }) } }
        OutlinedTextField(request, { request = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (mode == "REMOTE") "Précision pour l'IA distante" else "Précision · IA distante uniquement") }, placeholder = { Text("Ex. sans chemise, plus chaud, style japonais…") }, minLines = 2, maxLines = 3, enabled = mode == "REMOTE")
        androidx.compose.foundation.layout.Box {
            OutlinedButton(onClick = { requiredMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(requiredId?.let { id -> "Pièce imposée : ${clothes.firstOrNull { it.id == id }?.name ?: "Choisir"}" } ?: "Aucune pièce imposée")
            }
            DropdownMenu(expanded = requiredMenu, onDismissRequest = { requiredMenu = false }) {
                DropdownMenuItem(text = { Text("Aucune pièce imposée") }, onClick = { requiredId = null; requiredMenu = false })
                clothes.filterNot { it.isLaundry }.forEach { item ->
                    DropdownMenuItem(text = { Text("${item.name} · ${item.category}") }, onClick = { requiredId = item.id; requiredMenu = false })
                }
            }
        }
        Button(
            onClick = { onGenerate(style, occasion, request, requiredId) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isGenerating && mode != "MANUAL" && (mode != "REMOTE" || isConfigured),
            shape = RoundedCornerShape(17.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            if (isGenerating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isGenerating) "Recherche de combinaisons…" else if (mode == "REMOTE") "Demander à $providerLabel" else "Composer mon look")
        }
        if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        if (preview != null) {
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("TA PROPOSITION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, letterSpacing = 1.sp)
                    Text("${preview.style} · ${preview.occasion}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Text("${preview.plan.score}%", modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
            val selected = preview.plan.itemIds.mapNotNull { id -> clothes.firstOrNull { it.id == id } }
            if (selected.isNotEmpty()) LookCollage(selected, Modifier.fillMaxWidth())
            Text(preview.plan.explanation, style = MaterialTheme.typography.bodyMedium)
            Text("Composition ${if (preview.source == "DISTANT") "proposée par ton fournisseur" else "hors ligne"} · score estimé localement", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, enabled = !savedPreview, modifier = Modifier.weight(1f)) { Text(if (savedPreview) "Enregistré" else "Enregistrer le look") }
                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Partager l'image")
                }
            }
        }
    }
}

@Composable
fun LooksScreen(looks: List<LookEntity>, clothes: List<ClothingEntity>, onRate: (Long, Int) -> Unit, onWorn: (Long) -> Unit, onShare: (LookEntity) -> Unit, onDelete: (Long) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp).padding(top = 16.dp)) {
        PageHeader("TES COMPOSITIONS", "Looks", "${looks.size} tenues enregistrées")
        if (looks.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text("Ta galerie de looks est vide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Crée un look dans l'onglet Styliste puis enregistre-le.", style = MaterialTheme.typography.bodySmall)
            }
        } else LazyColumn(contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            items(looks, key = { it.id }) { look ->
                val pieces = look.ids().mapNotNull { id -> clothes.firstOrNull { it.id == id } }
                Card(shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pieces.isNotEmpty()) LookCollage(pieces, Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(look.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${look.style} · ${look.occasion} · ${look.score}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                            }
                        }
                        Text(look.explanation, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onRate(look.id, 1) }) { Text(if (look.rating == 1) "♥ J'aime" else "♡ J'aime") }
                            TextButton(onClick = { onRate(look.id, -1) }) { Text(if (look.rating == -1) "✕ À éviter" else "À éviter") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { onWorn(look.id) }) { Text(if (look.wornAt > 0) "Portée ✓" else "Portée") }
                            TextButton(onClick = { onShare(look) }) { Text("Partager") }
                            TextButton(onClick = { onDelete(look.id) }) { Text("Supprimer") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    mode: String,
    config: com.acnesia.styleverse.ai.ProviderConfig,
    keyConfigured: Boolean,
    appearance: String,
    clothingCount: Int,
    lookCount: Int,
    status: String,
    onModeChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAppearance: (String) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDeleteAll: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageHeader("TON COMPTE LOCAL", "Profil", "Aucun compte externe n'est nécessaire.")
        SettingsCard("Moteur de stylisme", "Choisis le fonctionnement utilisé par l'onglet Styliste.", Icons.Outlined.AutoAwesome) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(mode == "OFFLINE", { onModeChange("OFFLINE") }, label = { Text("Hors ligne") })
                FilterChip(mode == "REMOTE", { onModeChange("REMOTE") }, label = { Text("IA distante") })
                FilterChip(mode == "MANUAL", { onModeChange("MANUAL") }, label = { Text("Manuel") })
            }
            Text(if (mode == "OFFLINE") "Moteur de règles local, non génératif." else if (mode == "REMOTE") "Un appel n'est jamais lancé sans confirmation." else "Pas de génération automatique." , style = MaterialTheme.typography.bodySmall)
        }
        SettingsCard("Fournisseur IA", "${config.provider.label} · ${config.model.ifBlank { "aucun modèle choisi" }}", Icons.Outlined.Cloud) {
            Text(if (keyConfigured) "Clé chiffrée enregistrée sur ce téléphone." else "Aucune clé enregistrée.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Configurer le fournisseur") }
        }
        SettingsCard("Apparence", "L'apparence suit le choix ci-dessous.", Icons.Outlined.Refresh) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("AUTO" to "Auto", "LIGHT" to "Clair", "DARK" to "Sombre").forEach { (value, label) ->
                    FilterChip(appearance == value, { onAppearance(value) }, label = { Text(label) })
                }
            }
        }
        SettingsCard("Sauvegarde locale", "$clothingCount vêtements · $lookCount looks", Icons.Outlined.Lock) {
            Text("L'archive ZIP inclut les photos et les tenues sans chiffrement. Les clés API en sont exclues ; garde le fichier en lieu sûr.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Exporter") }
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Restaurer") }
            }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        SettingsCard("Confidentialité", "Les photos restent privées sur ton téléphone.", Icons.Outlined.Lock) {
            Text("Les photos et le dressing restent dans l'espace privé de l'application, sans chiffrement applicatif. Aucune photo n'est transmise. En mode distant, seules les descriptions textuelles du dressing partent après ta confirmation. L'application n'inclut ni publicité ni télémétrie.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onDeleteAll) { Text("Supprimer toutes mes données", color = MaterialTheme.colorScheme.error) }
        }
        Text("StyleVerse 0.1.0 · données conservées sur l'appareil", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f))
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable () -> Unit) {
    ElevatedCard(shape = RoundedCornerShape(22.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
                }
            }
            content()
        }
    }
}
