# 08 — Protéger SafeWork contre la copie

> La vérité d'abord : **aucune application au monde n'est impossible à copier.**
> Instagram, Netflix et Facebook sont décompilés et imités tous les jours. Une application Android est livrée
> sur le téléphone de l'utilisateur : quelqu'un de déterminé peut toujours l'ouvrir.
> L'objectif réaliste, c'est de rendre la copie **inutile, coûteuse et illégale**, et d'avoir une avance
> que personne ne peut voler : les clients, les données, la marque et la vitesse d'amélioration.

---

## 1. Ce qui protège SafeWork aujourd'hui

| Protection | Ce qu'elle empêche | État |
|---|---|---|
| **Droit d'auteur** (automatique dès la création, sans démarche) | Copier le code, le design, les textes | ✅ Actif, précisé par le fichier [`LICENSE`](../LICENSE) (« Tous droits réservés ») |
| **Dépôt GitHub** | ⚠️ Le dépôt `Yas-sin-e/SafeWork` est **public** : tout le monde peut lire le code (utile comme portfolio, mais le code est copiable). Le passer en privé protège le code ; le laisser public le montre aux recruteurs. Décision à prendre | ⚠️ Public |
| **R8 en version release** | Le code est réduit et renommé (`seConnecter()` devient `a()`), donc difficile à lire après décompilation | ✅ `isMinifyEnabled = true` |
| **Aucun journal de débogage en release** | Lire les réponses de Gemini et le fonctionnement de l'IA avec `adb logcat` | ✅ Ajouté aujourd'hui (`proguard-rules.pro`) |
| **La sécurité est sur le serveur** | Les règles Firestore et le Worker Cloudflare ne sont **pas** dans l'APK. Copier l'appli ne donne ni la base, ni les règles, ni les données | ✅ |
| **Secrets hors de l'APK** | La clé du compte de service Firebase est dans les secrets du Worker, jamais dans l'appli ; aucune clé Gemini dans l'APK | ✅ |
| **Données isolées par entreprise** | Une appli copiée ne peut pas lire les données des clients | ✅ 42 tests de règles |

> La clé `google-services.json` présente dans l'APK est **normale** : Google la considère comme publique.
> Ce sont les règles Firestore (et bientôt App Check) qui protègent les données.

## 2. Ce qu'il reste à faire

| Protection | Pourquoi | Coût | Décision |
|---|---|---|---|
| **App Check** | Seule l'appli officielle peut parler à Firebase et à l'IA. Une copie de l'APK, modifiée, serait refusée | Gratuit | P0 avant le 21/01/2027 (voir [07_AUDIT](07_AUDIT_ET_FEUILLE_DE_ROUTE.md)) |
| **Preuve de date (e-Soleau, INPI)** | Prouver que vous avez créé SafeWork à cette date, en cas de litige | Environ 15 € (payant) | À toi de décider |
| **Dépôt de marque (INPI / EUIPO)** | Empêcher quelqu'un d'utiliser le nom et le logo. ⚠️ « SafeWork » est déjà utilisé (organismes publics australiens) : vérifier d'abord, peut-être choisir un autre nom | Environ 190 € pour une marque française, 1 classe (payant) | À toi de décider |
| **Vérification de la signature au démarrage** | Une appli re-signée par un pirate se bloque | Gratuit | Utile seulement si l'appli est publiée largement |

## 3. Ce qui ne marche pas (et pourquoi on ne le fait pas)

- **« Code impossible à décompiler »** : n'existe pas sur Android. Les outils d'obfuscation payants ralentissent un pirate, mais ne l'arrêtent pas, et ils sont hors budget (projet 100 % gratuit).
- **Cacher la logique dans l'appli** : tout ce qui est dans l'APK peut être lu. C'est pour ça que les vraies règles sont **sur le serveur** (règles Firestore, Worker).
- **Empêcher une IA de refaire une appli « qui ressemble »** : on ne peut pas interdire à quelqu'un d'avoir la même idée. Le droit d'auteur protège **votre code et votre design**, pas l'idée de « signaler un danger avec une photo ».

## 4. La vraie protection : une avance que personne ne peut copier

| Avance | Comment la construire |
|---|---|
| **Les clients** | Pilotes avec de vraies entreprises (voir [l'étude de marché](marketing/ETUDE_MARCHE.md)) : une copie n'a pas leur confiance |
| **Les données** | L'IA apprend des corrections de chaque équipe : plus SafeWork est utilisé, meilleures sont ses suggestions. Une copie part de zéro |
| **La marque** | Un nom déposé, un site, des publications régulières (voir le [kit marketing](marketing/KIT_MARKETING.md)) |
| **La vitesse** | Améliorer l'appli chaque semaine à partir des retours : une copie a toujours une version de retard |

## 5. Audit de sécurité du Worker (décembre 2026)

**Faille trouvée et corrigée dans le code :** le Worker Cloudflare mettait `entrepriseId` et `incidentId` dans l'URL de l'API Firestore sans les vérifier.
Un membre de l'entreprise A pouvait envoyer `../../ENTREPRISE_B/incidents/XYZ` comme identifiant. Comme le Worker utilise le compte de service, qui ne passe pas par les règles Firestore, il pouvait alors :
- envoyer une **fausse notification** « Votre signalement a avancé » à l'auteur d'un incident d'une **autre entreprise** ;
- savoir si un incident existe dans une autre entreprise (réponse 404 ou succès).

Aucune donnée ne pouvait être lue ni modifiée, mais l'isolation entre entreprises n'était pas complète.

| | |
|---|---|
| **Correction** | [`worker/src/validation.ts`](../worker/src/validation.ts) : seuls les identifiants faits de lettres, chiffres, `_` et `-` sont acceptés, et seulement les 3 types de notification connus |
| **Tests** | [`worker/test/validation.test.mts`](../worker/test/validation.test.mts) : 4 tests, lancés avec `cd worker; npm test` |
| **État** | ✅ **Déployé le 02/12/2026** (version Cloudflare `d54e7c45`). Vérifié en ligne : 401 sans jeton valide, 404 hors de `/notifier`, secret du compte de service toujours présent. **Test réel le 02/12/2026** : incident de test créé depuis l'appli par l'ouvrier (« TEST notification Worker - a ignorer », Autre, Faible, sans photo) → l'appli reçoit `200` et le Worker l'enregistre (`POST /notifier → 200`, aucune erreur). Une demande anonyme reste refusée (`401`). Reste à voir la notification arriver sur un téléphone connecté en responsable |

Ce qui était déjà bien fait : la signature du jeton Firebase est vérifiée avec les clés publiques de Google, l'appelant doit être membre actif de l'entreprise, il y a une limite de 30 appels par minute, et les erreurs ne renvoient aucun détail interne.

### Lancer Strix (test d'intrusion automatique)

Strix lance des agents IA qui attaquent l'appli pour de vrai et ne signalent que les failles prouvées. Il lui faut :
1. **Docker Desktop** démarré (installé sur le PC, mais pas lancé) ;
2. **Strix** : `pip install strix-agent` ;
3. **une clé d'IA** : `STRIX_LLM` (nom du modèle) et `LLM_API_KEY`. Une clé payante coûte de l'argent à chaque scan ; une clé gratuite (par exemple le niveau gratuit de Gemini) a des limites qui peuvent couper un long scan. La version cloud de Strix utilise des crédits payants, donc elle est hors consigne « 100 % gratuit ».

Cibles conseillées, qui appartiennent toutes au projet :
- le **code** : `strix -n -t ./worker -t ./firestore.rules --scan-mode quick --max-budget 2` ;
- le **Worker déployé** : `https://safework-notifications.yassineaounallah22.workers.dev`.

## 6. Pour la soutenance

Si le jury demande « Comment protégez-vous votre application ? », tu peux répondre :
> « Le code est protégé par le droit d'auteur et une licence propriétaire. En release, R8 rend le code illisible et supprime les journaux de débogage. La sécurité et les secrets sont côté serveur, dans les règles Firestore et le Worker Cloudflare : copier l'APK ne donne accès à aucune donnée. La prochaine étape est App Check, pour que seule l'application officielle puisse appeler Firebase. »
