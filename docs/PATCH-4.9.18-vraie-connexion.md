# SexyDataIcons Radio 4.9.18 — fix « vraie connexion »

Patch du module LSPosed/Xposed **SexyDataIcons Radio 4.9.18** pour que l'icône réseau de la barre d'état
reflète la connexion réelle, de façon fiable et instantanée.

| Situation réelle | Icône affichée |
|---|---|
| 2 porteuses LTE agrégées (sans NR) | **4G+** (icône normale) · nom « Free 4Ge » |
| ≥ 3 porteuses LTE agrégées (sans NR) | **5G E** · nom « Free 4Ge » |
| LTE + 5G NSA sur n28 | **5G E** |
| LTE + 5G NSA sur n78 (ou autre bande, n78 prioritaire) | **5G normale** |
| 5G **SA** sur **n78** | **5G+ / UC / UW** (artwork « avancée » choisi dans l'app) |
| 5G SA hors n78, LTE simple, autre | icône normale |

## Ce qui a été corrigé par rapport à 4.9.18
- L'état radio n'est plus **effacé** à chaque handover / changement d'état data (cause n°1 des icônes qui restaient « normales » après un passage SA/NSA : le PCC n'est envoyé qu'une fois par changement).
- Ajout de la source **TelephonyDisplayInfo** (celle qu'utilise Android pour 5G / 5G+ / 4G+), en plus de ServiceState et PhysicalChannelConfig.
- **Double SIM / eSIM** : on suit la SIM de données active (avant : suivi coupé s'il y avait 2 SIM actives).
- **Plus d'arrêt définitif** sur la première exception : journalisation + réabonnement automatique.
- NSA sur **n'importe quelle bande** (n1 était ignoré) ; agrégation LTE même intra-bande ; n78 reconnu par bande, NR-ARFCN, fréquence, ou largeur de bande si le modem masque tout.
- Plus de dépendance au PLMN Free / à l'option `freePccRange`.
- Transition vers SA : l'icône courante est conservée 1,5 s max le temps que le PCC NR arrive.

## Structure
```
base/                          APK d'origine (non modifié)
patch/src/.../LinkClassifier   logique de décision pure (testée)
patch/src/.../N78Monitor       remplace N78Monitor d'origine (mêmes méthodes package-private)
patch/stubs/.../N78Drawable    stub de compilation (jamais inclus dans l'APK)
patch/test/                    tests unitaires (20 cas)
tools/repack.py                injecte le dex du patch en classes.dex
.github/workflows/build.yml    build + signature
```
Le patch est **injecté en tête** de l'APK : ART prend la première définition d'une classe, donc
`N78Monitor` patché masque l'original. Hook, N78Drawable, catalogues d'icônes… restent ceux d'origine.

## Utilisation
1. Crée un dépôt GitHub, pousse tout ce dossier (l'APK d'origine dans `base/`).
2. **Clé de signature permanente** (recommandé, sinon chaque build a une signature différente) :
   ```bash
   keytool -genkeypair -keystore release.jks -alias sexydataicons -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 release.jks     # macOS : base64 -i release.jks
   ```
   Dépôt → Settings → Secrets and variables → Actions : `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD` (identique pour le store et la clé), `KEY_ALIAS` (`sexydataicons`).
3. Lance le workflow (onglet Actions → *Run workflow*) ou pousse un tag `v1.0` pour une Release. L'APK est dans les *Artifacts*.
4. **Désinstalle l'ancien module** (signature différente de l'original), installe l'APK, active-le dans LSPosed pour **SystemUI**.
5. Dans l'app : active le mode dynamique/« intelligent » (smartN78), choisis un profil ≠ *original* et un artwork **5G+** et **5G E**. Sans artwork choisi, l'icône reste normale.
6. Redémarre SystemUI (ou le téléphone) : la config n'est lue qu'au démarrage.

## Diagnostic
Active `radioDiagnostics` et filtre les logs LSPosed sur `[SexyN78]` : chaque changement affiche décision, RAT, NR_STATE, DisplayInfo et la liste des porteuses (rôle, bande, canal, largeur).

## Nom d'opérateur « Free 5G+ » (5G+ SA)

Quand l'icône passe en 5G+ (SA sur n78), le module écrit `carrier_name_override_bool=true` et `carrier_name_string="Free 5G+"` via `CarrierConfigManager.overrideConfig` (même mécanisme que Pixel IMS Settings, sans redémarrer SystemUI). Dès qu'on quitte la SA, l'état d'origine de ces deux clés est restauré. Les autres overrides (IMS, VoNR…) ne sont jamais touchés.

- Écriture après 1 s de stabilité, uniquement si l'état change.
- Si SystemUI redémarre pendant que le nom SA est actif, il est nettoyé au premier calcul.
- Si la permission est refusée, la fonction se désactive seule (voir « Nom opérateur » dans le rapport radio du module / log LSPosed).
- Le texte est la constante `SA_CARRIER_NAME` dans `patch/src/com/demo/boldneticons/N78Monitor.java`.

## 4G+ native de Samsung (exactement 2 porteuses LTE, sans NR connecté)

Samsung dessine « 5G » dès que la 5G est seulement disponible. Pour que sa vraie icône 4G+ (celle que tu choisis dans l'app) s'affiche, le module retire temporairement les états `not_restricted_*` de `5g_icon_configuration_string` (override non persistant) tant que l'agrégation est de 2 porteuses LTE, puis restaure la valeur d'origine. Au plus une écriture de config toutes les 10 s ; tout disparaît au redémarrage du téléphone. À 3 porteuses ou plus, la config est restaurée (icône 5G E).
