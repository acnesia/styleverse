# StyleVerse — AI Personal Stylist

Application Android Kotlin/Jetpack Compose. Le dressing, les images, les looks et les préférences restent stockés sur l'appareil. Aucun compte, abonnement ni publicité.

## Fonctionnel dans cette version

- Dressing local avec import depuis la galerie ou l'appareil photo, édition des catégories, couleurs, motifs, matières, saisons, style et formalité.
- Favoris et état « au linge » ; recherche et filtre par catégorie.
- Moteur hors ligne déterministe : il assemble des pièces réellement présentes, vérifie les catégories obligatoires et classe les associations par couleurs, style, formalité et diversité récente.
- Connexion facultative à OpenAI, Gemini, Claude, Mistral, OpenRouter, DeepSeek, Ollama ou à un endpoint compatible. Les modèles sont listés lorsque l'API du fournisseur l'autorise ; la saisie manuelle reste disponible.
- Les clés API sont chiffrées AES-GCM avec une clé Android Keystore. Elles sont absentes des archives ZIP.
- Avant chaque génération distante, l'application demande une confirmation. Seules les métadonnées textuelles du dressing sont envoyées ; aucune photo n'est transmise. Aucun changement de fournisseur ou appel payant n'est effectué automatiquement.
- Les réponses distantes sont vérifiées : seuls des IDs existants et disponibles, sans doublons, avec une composition complète peuvent être affichés.
- Galerie de looks, notation, historique « portée », export et partage d'un collage PNG construit localement avec les photos réelles, et sauvegarde/restauration ZIP avec photos.
- Thème clair, sombre ou automatique.

## Limites déclarées

Cette livraison ne contient pas encore d'inférence générative locale. Le mode hors ligne est un moteur de règles, clairement présenté comme tel. Aucun catalogue/téléchargement de modèles n'est proposé, car un moteur et des fichiers de modèle vérifiés doivent être livrés ensemble.

Les métadonnées du dressing sont entrées ou corrigées manuellement : reconnaissance automatique des vêtements, suppression d'arrière-plan, détection de plusieurs pièces dans une photo, météo et essayage virtuel ne sont pas inclus. Le collage PNG reprend les photos enregistrées sans détourer leur arrière-plan. Le calendrier, la valise intelligente et les statistiques d'usage restent à réaliser. Il n'y a pas de moteur local de modèle ni de détection des capacités visuelles des modèles distants ; StyleVerse n'envoie aucune photo.

La base de données et les photos résident dans l'espace privé de l'application, mais n'ont pas de chiffrement applicatif dédié. Les archives ZIP sont également en clair. Seules les clés API sont chiffrées par Android Keystore.

Les API distantes acceptent une interface modulaire, avec adaptateurs natifs Gemini/Claude et un format OpenAI-compatible pour les autres fournisseurs. Certaines instances personnalisées peuvent ne pas exposer de liste de modèles. Le modèle sélectionné doit renvoyer le JSON demandé ; sinon la réponse est rejetée et aucune tenue ne sera sauvegardée automatiquement. L'export PNG compose les photos dans une grille ; il ne détourne pas les vêtements.

## Compiler

Prérequis : JDK 17, Android SDK 35 et Gradle 8.9.

```bash
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

L'APK de développement est disponible dans `app/build/outputs/apk/debug/app-debug.apk`. Il utilise la clé de débogage Android et ne doit pas servir de mise à jour permanente.

## Signature et mises à jour

Le package est `com.acnesia.styleverse`, `versionCode` commence à 1. Les builds release ne sont signés que si les quatre variables d'environnement suivantes sont définies : `STYLEVERSE_KEYSTORE_PATH`, `STYLEVERSE_KEY_ALIAS`, `STYLEVERSE_STORE_PASSWORD` et `STYLEVERSE_KEY_PASSWORD`.

Configurer ces valeurs comme secrets GitHub (`STYLEVERSE_KEYSTORE_BASE64`, `STYLEVERSE_KEY_ALIAS`, `STYLEVERSE_STORE_PASSWORD`, `STYLEVERSE_KEY_PASSWORD`) avant de créer un tag `styleverse-v*`. Le workflow ne publie aucune release installable s'il ne trouve pas la clé. La même keystore doit être conservée pour toutes les versions suivantes. Voir [docs/SIGNING.md](docs/SIGNING.md).

Le workflow vérifie les tests unitaires, Lint, l'installation et le premier démarrage sur émulateur. Il produit un APK debug de CI. Aucun test sur un appareil physique n'est déclaré.

## Fournisseurs API

Chaque fournisseur expose un endpoint, un modèle, une température, un budget de tokens et un délai d'attente modifiables. Utilise une URL HTTPS. Android bloque le trafic HTTP en clair ; pour Ollama ou un serveur privé, configure un endpoint HTTPS accessible depuis le téléphone.

`GET /models` est utilisé pour tester la connexion et récupérer le catalogue lorsque le fournisseur le permet. Cette vérification n'envoie ni photo ni demande de génération.
