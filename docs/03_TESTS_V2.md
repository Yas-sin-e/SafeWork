# 03 — Tests de la version 2

> Tests réalisés le 28/11/2026 sur la branche `version-2`.
> Environnement : émulateur Android **Pixel 7 (Android 17, API 37)** relié à la **Firebase Local Emulator Suite**
> (projet de démonstration `demo-safework`, Authentication + Firestore, gratuit, sans compte Google).

## 1. Résumé

| Vérification | Résultat |
|---|---|
| `./gradlew assembleDebug` | ✅ compile sans erreur |
| Android Lint (`./gradlew lintDebug`) | ✅ **0 erreur**, 0 ressource inutilisée (restent des avertissements de style : `Overdraw`, `NotifyDataSetChanged`…) |
| Tests unitaires JVM (`./gradlew testDebugUnitTest`) | ✅ **16 / 16** |
| Tests des règles de sécurité Firestore (`tests-regles/`, `npm test`) | ✅ **37 / 37** |
| Cloudflare Worker (`worker/`, `npm run verifier`) | ✅ TypeScript sans erreur, paquet généré (10 Ko) |
| Activities déclarées dans `AndroidManifest.xml` | ✅ **10** (maximum autorisé : 10) |
| Parcours A à E sur l'émulateur | ✅ les 5 parcours fonctionnent |
| Mode hors-ligne | ✅ signalement mis en attente puis synchronisé |
| IA en échec | ✅ message clair, le formulaire reste utilisable |

## 2. Parcours de bout en bout (émulateur)

| Parcours | Étapes jouées | Résultat | Captures |
|---|---|---|---|
| **E. SaaS** | Inscription de Sophie → « Créer mon entreprise » (Chantier Démo) → accueil **Administrateur** → Admin : ajout de 2 zones, codes d'invitation Ouvrier et Responsable → déconnexion → inscription de Marc → « Rejoindre » avec le code → accueil **Ouvrier** | ✅ Le rôle vient du code (Marc n'a ni « Vue Responsable » ni Tableau de bord). Compteur d'utilisations du code incrémenté | `01`, `02`, `03`, `04`, `05` |
| **A. Ouvrier** | Accueil → « Signaler un danger » → explication puis permission GPS → photo depuis la galerie → analyse IA → type « Risque électrique », gravité « Critique », zone « Atelier soudure », description → Envoyer → « Mes signalements » | ✅ Position + adresse trouvées (géocodage inverse), miniature affichée dans la liste, statut « Ouvert » | `06`, `07` |
| **B. Responsable** | Connexion de Sophie → cloche (badge **1**) → notification « Nouvel incident signalé » → Détail → action corrective + assignation à Marc + échéance → Enregistrer | ✅ Statut « En traitement », ligne d'historique ajoutée, « Vue Responsable » mise à jour en temps réel | `08`, `09` |
| **C. Clôture** | « Clôturer » sans preuve (refusé) → photo de preuve avec l'appareil photo → « Preuve ajoutée — action terminée » → Clôturer → confirmation + commentaire | ✅ Bandeau vert « Clos le… », stepper complet, historique « Clos » avec le commentaire ; Marc reçoit 3 notifications (en traitement, action assignée, clos) | `10`, `11`, `14` |
| **D. Pilotage** | Tableau de bord → KPI, barres par zone, donut par gravité, évolution → zone « Atelier soudure » → « Voir les incidents de la zone » → liste filtrée → détail | ✅ Temps moyen 5 min, 100 % résolus, couleurs officielles des gravités | `12`, `13` |

Les captures sont dans [`docs/captures/`](captures/).

## 3. Cas particuliers vérifiés

| Cas | Comportement attendu | Résultat |
|---|---|---|
| Mauvais mot de passe / e-mail invalide | message français sous le champ ou en bas de l'écran | ✅ |
| Hors-ligne (mode avion) pendant l'envoi | « Hors-ligne : signalement en attente d'envoi » ; la carte affiche « en attente d'envoi » ; envoi automatique au retour du réseau | ✅ captures `15`, `16` |
| IA indisponible (le projet de démo n'a pas accès à Gemini) | « Analyse IA indisponible, remplissez le formulaire manuellement » ; l'envoi reste possible ; « Utiliser cette suggestion » masqué | ✅ |
| Clôture sans preuve | message « Ajoutez d'abord la photo de preuve » (et refus par les règles Firestore) | ✅ |
| Ouvrier sur un incident | lecture seule : pas de section action ni de carte IA | ✅ |
| Bouton retour | revient à l'écran précédent ; depuis l'inscription « entreprise », déconnexion + retour à la connexion | ✅ |
| Notification ouverte quand l'app était fermée | l'`incidentId` est conservé à travers la reconnexion (accueil puis détail) | ✅ (code vérifié, push réel non testable sans projet Firebase) |
| Thème clair | même design, couleurs claires | ✅ (testé en phase 1, mêmes styles) |

## 4. Règles de sécurité (37 tests, émulateur Firestore)

- **Isolation** : un anonyme, un admin d'une autre entreprise et un membre désactivé ne lisent rien.
- **Créer / rejoindre** : création d'entreprise + profil ADMIN en un batch ✅ ; impossible de se déclarer ADMIN d'une entreprise existante ✅ ; code valide ✅ ; mauvais rôle, code expiré ou compteur non incrémenté refusés ✅.
- **Rôles** : on change son nom mais jamais son rôle ; seul l'admin de la même entreprise change rôle / état actif.
- **Signalement** : statut forcé à `OUVERT`, historique obligatoire, auteur = soi ; l'ouvrier ne change pas le statut.
- **Traitement** : `OUVERT → EN_TRAITEMENT` seulement avec historique ; pas de saut vers `CLOS` ; clôture refusée sans action terminée avec preuve, acceptée avec date et durée.
- **Divers** : photo < 280 000 caractères, preuve réservée aux responsables, zones et invitations réservées à l'admin, notifications limitées à la même entreprise.

## 5. Corrections faites grâce aux tests

| Défaut constaté | Correction |
|---|---|
| Chemins `get()` / `exists()` mal formés dans `firestore.rules` (tous les tests échouaient) | chemins réécrits au format `/databases/$(database)/documents/...` |
| Libellés de la barre du bas visibles seulement sur l'onglet actif | `labelVisibilityMode = labeled` |
| « Galerie » coupé sur deux lignes | largeur naturelle pour ce bouton |
| E-mail des membres décalé à droite (Admin) | alignement à gauche dans `item_membre.xml` |
| Responsable : barre du bas incohérente sur Notifications | barre masquée, bouton retour |
| Photo de preuve invisible après clôture | image déplacée hors de la section d'action |
| « Utiliser cette suggestion » copiait le message d'erreur de l'IA | bouton affiché seulement si Gemini a répondu |
| Graphiques : « 1.00 » au lieu de « 1 » | formateur de valeurs entières |
| Teinte grise sur la carte de présentation | élévation réduite |

## 6. Ce qui n'a pas pu être testé ici (et pourquoi)

| Élément | Raison | Comment le tester |
|---|---|---|
| Réponse réelle de **Gemini** | nécessite un vrai projet Firebase avec Firebase AI Logic activé | après création du projet (README), refaire le parcours A avec une vraie photo |
| **Notification push** app fermée | nécessite un vrai projet Firebase (FCM) et le Worker déployé sur Cloudflare | déployer le Worker (README §Worker), puis signaler depuis un 2ᵉ téléphone |
| Plusieurs **tailles d'écran** et grande police | seul le Pixel 7 (412 × 915 dp) a été utilisé | Android Studio → Device Manager → Pixel 4a (360 × 800) |
| **APK signé** de release | la clé de signature doit être créée par vous (`keytool`) | README §Release |
