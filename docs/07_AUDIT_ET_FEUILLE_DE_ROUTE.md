# 07 — Audit complet et feuille de route de SafeWork

> Objectif : faire de SafeWork la meilleure application de signalement des dangers pour les usines et les chantiers.
> Ce document dit **ce qui a été corrigé**, **ce qui est déjà solide**, **ce qui manque**, et **dans quel ordre l'ajouter**.
> Toutes les propositions respectent la contrainte « projet 100 % gratuit » (plan Firebase Spark, pas de plan Blaze).

---

## 1. Corrigé aujourd'hui : les textes coupés (commit `3eb6d89`)

**Le problème vu sur le Samsung S25 Ultra :** « Mes signalements », « Incidents récents » et « Tableau de bord » étaient coupés sur l'accueil.

**La cause :** les cases des raccourcis avaient une **hauteur fixe** (112 dp) et la grille aussi (236 dp).
Quand le téléphone utilise une police ou un zoom d'affichage agrandis (réglage très courant sur les Samsung), le texte ne rentrait plus.

**La correction :**

| Écran | Avant | Après |
|---|---|---|
| Accueil, raccourcis | Hauteur fixe, texte coupé | Hauteur calculée selon le texte ; si un mot ne tient pas, la grille passe en **1 colonne** (icône à gauche) ; **4 colonnes** en paysage et sur tablette |
| Liste, carte d'incident | Les badges « Moyenne » et « En traitement » pouvaient sortir de la carte | Le 2ᵉ badge passe à la ligne (`Flow` de ConstraintLayout) |
| Nouveau signalement, adresse GPS | L'adresse était écrasée à côté de « Afficher la carte » (« Saint-G / ermain ») | L'adresse prend toute la largeur, le bouton est dessous |
| Nouveau signalement, description | Indice coupé (« Décrivez le danger en qu… ») | Libellé court « Description » ; le texte d'aide complet s'affiche quand on touche le champ |
| Notifications | Titre écrasé lettre par lettre à 200 % | Le bouton « Tout marquer comme lu » est sous le titre |
| En-tête, KPI | Hauteurs fixes | Hauteurs minimales qui grandissent avec le texte |

**Comment c'est vérifié :** émulateur réglé comme un grand téléphone Samsung (zoom d'affichage agrandi), testé à **100 %, 115 %, 130 % et 200 %** de taille de texte.
Lint : 0 erreur. Tests unitaires : 23/23.

**Fichier clé à montrer en soutenance :** [`RaccourciAdapter.java`](../app/src/main/java/com/safework/app/adapters/RaccourciAdapter.java), méthode `ajusterHauteur()`.

---

## 2. Ce qui est déjà solide (à mettre en avant)

| Domaine | Point fort | Preuve |
|---|---|---|
| Rapidité | Signalement en moins de 30 s, gros bouton orange | Parcours A testé |
| IA | ML Kit sur le téléphone + Gemini (gratuit), suggestions modifiables, apprentissage par les corrections de l'équipe, cache et limite quotidienne | 15/16 photos réelles bien classées ([04_EVAL_IA](04_EVAL_IA.md)) |
| Sécurité des données | Règles Firestore strictes, données isolées par entreprise, rôles non modifiables par l'utilisateur | 42 tests de règles qui passent |
| Hors-ligne | Signalement possible sans réseau, envoi automatique au retour du réseau | Captures 15 et 16 |
| Traçabilité | Historique des statuts, preuve photo obligatoire pour clôturer | [06_VERIFICATION_BASE](06_VERIFICATION_BASE.md) |
| Coût | 100 % gratuit (Firebase Spark + Cloudflare Workers gratuit) | Aucun service payant |

---

## 3. Ce qui manque encore (par priorité)

### P0 — À faire avant le 21 janvier 2027 (sinon l'IA s'arrête)

| # | Problème | Pourquoi c'est urgent | Solution gratuite |
|---|---|---|---|
| 1 | **App Check n'est pas intégré dans l'appli** | Google réactive l'obligation App Check sur Firebase AI Logic le **21/01/2027** : sans le SDK App Check, toutes les analyses IA échoueront | Ajouter `firebase-appcheck-playintegrity` (release) et `firebase-appcheck-debug` (debug), initialiser dans `SafeWorkApp`. **À vérifier d'abord :** Play Integrity accepte-t-il un APK installé hors Play Store ? Sinon, garder AI Logic en mode « non appliqué » et le noter dans le rapport |
| 2 | Deux fonctions FCM dépréciées (`getToken()`, `onNewToken()`) | Fonctionnent aujourd'hui, mais Google les retirera | Migrer quand la documentation officielle confirme la méthode de remplacement |

> ⚠️ Le point 1 touche `SafeWorkApp.java`, où tu as du travail non commité. Je ne l'ai pas modifié.

### P0 bis — Fait le 02/12/2026 : fluidité et sécurité

| Sujet | Résultat |
|---|---|
| **Fluidité** (commit `6acd076`) | Images décodées en arrière-plan et mises en cache, DiffUtil, démarrage depuis le cache, fond d'écran dessiné une fois. Émulateur : démarrage 5,4–8,6 s → 3,7–4,7 s ; images en retard 73 % → 35–55 % ; images lentes à cause du fil principal 8 → 0–2. À re-mesurer sur le S25 Ultra en version release (plus rapide que le debug) |
| **Faille du Worker** | Identifiants non vérifiés dans l'URL Firestore : corrigé + 4 tests, **déployé le 02/12/2026** (voir [08_PROTECTION](08_PROTECTION_ANTI_COPIE.md), section 5) |
| **Journaux de débogage** | Supprimés de la version release (R8) |
| Taille de l'APK release | 49 Mo : à réduire plus tard (Android App Bundle si Play Store, ou vérifier les modèles ML Kit embarqués) |

### P1 — Pour une vraie entreprise (qualité produit)

| # | Ajout | Bénéfice |
|---|---|---|
| 3 | **Bouton « Appeler les secours »** (112) sur un signalement **Critique** | En danger grave, l'appli ne doit jamais faire perdre de temps (les CGU le disent déjà, l'écran devrait le proposer) |
| 4 | **Tests d'interface Espresso** des parcours A à E | Aujourd'hui, il n'y a aucun test d'interface automatique (`androidTest` est vide) |
| 5 | **Firebase Crashlytics** (gratuit) | Savoir quand l'appli plante sur le téléphone d'un client |
| 6 | Politique de confidentialité **hébergée en ligne** (Firebase Hosting, gratuit) | Obligatoire pour le RGPD et pour un futur Play Store ; aujourd'hui elle est seulement dans l'appli |
| 7 | Test TalkBack (lecteur d'écran) sur les 10 écrans | Accessibilité pour les personnes malvoyantes |
| 8 | Test du push **appli fermée** sur 2 vrais téléphones | Non vérifié jusqu'ici (2ᵉ émulateur trop lourd pour le PC) |
| 9 | `targetSdk` 36 → 37 | Lint signale que la cible n'est pas la dernière version d'Android |

### P2 — Pour devenir la référence mondiale

| # | Ajout | Remarque |
|---|---|---|
| 10 | **Autres langues** (anglais, arabe, espagnol, portugais) | Les textes sont déjà tous dans `strings.xml` : il suffit d'ajouter `values-en/`, `values-ar/`… **Décision à prendre :** la consigne actuelle est « interface 100 % en français » |
| 11 | Mode **QR code par zone** : on scanne le QR de la machine, la zone se remplit seule | Encore plus rapide sur le terrain |
| 12 | Signalement **vocal complet** (dictée → l'IA remplit le formulaire) | Pour les ouvriers avec des gants |
| 13 | Export **PDF du registre** des incidents (obligation légale dans beaucoup de pays) | Génération sur le téléphone, gratuite |
| 14 | Version **iOS** | Gros travail : Flutter ou Kotlin Multiplatform. À envisager seulement après la soutenance |
| 15 | Publication **Google Play** | La consigne actuelle est « pas de Play Store » (le compte développeur coûte 25 $ une fois) : **décision à prendre** |

---

## 4. Faut-il changer de langage (Java → Kotlin) ?

**Non, on garde Java.** Voici pourquoi :

| Critère | Java (actuel) | Passer à Kotlin |
|---|---|---|
| Consigne du professeur | ✅ Exigé (cohérent avec le diagramme de classes) | ❌ Hors consigne |
| L'appli marche | ✅ Testée de bout en bout | ⚠️ Tout réécrire = nouveaux bugs avant la soutenance |
| Performance pour l'utilisateur | Identique | Identique (même machine virtuelle Android) |
| Recommandation de Google | Supporté | Langage recommandé pour les **nouveaux** projets |

**Conclusion :** Kotlin n'apporterait rien de visible à l'utilisateur, et réécrire 10 écrans juste avant la soutenance serait risqué.
Après la soutenance, on pourra écrire les **nouveaux** fichiers en Kotlin (Java et Kotlin cohabitent dans le même projet) sans rien casser.

---

## 5. Risques à connaître avant toute publicité publique

1. **Le nom « SafeWork » est déjà utilisé** dans la sécurité au travail, notamment par des organismes publics en Australie (Safe Work Australia, SafeWork NSW).
   Avant une vraie commercialisation, il faut **vérifier les marques déposées** (INPI en France, EUIPO en Europe), et peut-être choisir un autre nom.
   Pour la soutenance et une démo, aucun problème.
2. **Aucune promesse chiffrée sans preuve.** Ne jamais écrire « −50 % d'accidents » tant qu'aucun client réel ne l'a mesuré. Le kit marketing n'utilise que des faits vérifiés.
3. **L'appli ne remplace pas les secours.** Toute publicité doit le rappeler (c'est déjà dans les CGU).
