# Signature Android

Une clé de signature est l'identité de l'application : toute mise à jour doit être signée avec la même keystore. Ne remplace jamais cette clé après distribution.

Le workflow GitHub attend les secrets suivants :

| Secret | Contenu |
|---|---|
| `STYLEVERSE_KEYSTORE_BASE64` | Keystore PKCS12/JKS encodée en Base64 |
| `STYLEVERSE_KEY_ALIAS` | Alias de la clé |
| `STYLEVERSE_STORE_PASSWORD` | Mot de passe de la keystore |
| `STYLEVERSE_KEY_PASSWORD` | Mot de passe de la clé |

Un tag `styleverse-vX.Y.Z` ne produit une release signée que si les quatre secrets sont présents. Les APK debug de CI ne sont pas compatibles avec une release signée et ne doivent pas être installés par-dessus une build de signature différente.

La clé doit être générée une seule fois, conservée dans un emplacement privé hors du dépôt et ajoutée aux secrets GitHub. Ne committe jamais le fichier `.jks`, le `.p12`, les mots de passe ou la valeur Base64 dans un dépôt ou une sauvegarde ordinaire.
