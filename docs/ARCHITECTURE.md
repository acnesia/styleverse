# Architecture actuelle

## Modules et données

Le projet utilise un module Android Kotlin avec Jetpack Compose. Les packages séparent l'interface (`ui`), la persistance (`data`) et les moteurs d'association (`ai`). Room stocke les vêtements et les looks dans `styleverse.db`. Les photos importées sont copiées dans l'espace privé `files/clothing/`; le sélecteur photo et l'appareil photo écrivent localement.

Les clés API sont enregistrées par fournisseur sous forme AES-GCM. La clé de chiffrement est créée dans Android Keystore. Les fichiers de sauvegarde ZIP contiennent les métadonnées, les looks et les photos, mais pas les clés API. L'archive et la base locale ne disposent pas d'un chiffrement applicatif dédié.

## Création d'une tenue

Le moteur hors ligne est déterministe. Il exclut les vêtements marqués « au linge », construit des candidats structurellement complets, puis les classe selon les catégories, couleurs, motifs, saisons déclarées, style, formalité, favoris, évaluations et pièces récemment utilisées. Il ne fait pas d'inférence générative.

Le mode distant envoie les identifiants et métadonnées textuelles nécessaires à la composition après confirmation explicite. Les photos ne sont pas incluses. Les adaptateurs Gemini et Claude utilisent leurs formats natifs ; OpenAI, Mistral, OpenRouter, DeepSeek, Ollama et les serveurs personnalisés utilisent l'interface OpenAI-compatible. La réponse est analysée puis contrôlée contre les IDs disponibles et la structure d'une tenue avant affichage. Aucun mode payant de secours n'est lancé automatiquement.

## Images

`PhotoDecoder` applique l'orientation EXIF et limite la taille décodée pour l'interface et les compositions. `CollageExporter` génère un PNG de partage avec les photos enregistrées. Il ne détourne ni ne génère de vêtements. Les originaux ne sont pas modifiés.

## Compilation et publication

Le workflow `.github/workflows/android.yml` compile avec Gradle 8.9, exécute les tests unitaires, Android Lint, installe l'APK debug sur un émulateur Android 15/API 35 et capture les écrans réellement affichés. Les builds de tag `styleverse-vX.Y.Z` exigent une keystore permanente dans les secrets GitHub, vérifient la signature APK, calculent le SHA-256 et publient l'APK et les captures comme assets de release.

## Fonctions non incluses

Pas d'inférence locale générative, de catalogue de modèles, de reconnaissance d'image, de suppression d'arrière-plan, de détection des capacités visuelles des modèles distants, d'envoi d'images, de météo, de calendrier, de valise intelligente ni d'essayage virtuel. Aucun essai physique sur Xiaomi HyperOS n'a été réalisé. L'interface et les tests automatisés ne remplacent pas cette validation sur appareil.
