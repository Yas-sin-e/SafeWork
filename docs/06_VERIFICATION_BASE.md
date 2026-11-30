# Vérification de la base de données (Firestore) — 30/11/2026

**Question** : est-ce que tout ce qu'on saisit dans l'application est bien enregistré dans la base ?

**Méthode** :
1. Lister, dans le code (`FirebaseConfig` et `models/`), tous les champs que l'application écrit.
2. Relire **chaque document** de la vraie base `safework-2500e` dans la console Firebase
   (Firestore → Data).
3. Comparer champ par champ, et vérifier que les données sont cohérentes entre elles : statut et
   historique, durée et dates, compteurs, liens entre documents.

**Résultat : tout ce qui a été saisi dans l'application est dans la base, avec les bons champs et des
valeurs cohérentes.** Un point d'amélioration a été trouvé (section 3).

---

## 1. Ce qui a été vérifié

| Collection | Documents trouvés | Champs attendus (code) | Résultat |
|---|---|---|---|
| `utilisateurs/{uid}` | 2 : Chef Test (ADMIN), Marc Ouvrier (OUVRIER) | nom, email, role, entrepriseId, actif, dateInscription, codeInvitationUtilise (si invité) | ✅ tous présents ; Marc a bien `codeInvitationUtilise = AQ5YPEUF` |
| `utilisateurs/{uid}/tokens/{jeton}` | Chef : 1 appareil (lu) ; Marc : sous-collection présente | plateforme, dateMiseAJour | ✅ |
| `invitations/{code}` | 1 : `AQ5YPEUF` | entrepriseId, role, creePar, dateExpiration, utilisationsMax, utilisations | ✅ `utilisations = 1` sur 5 = le seul membre invité (Marc) ; expire 7 jours après sa création |
| `entreprises/{id}` | 1 : « Chantier Test » | nom, secteur, plan, adminId, dateCreation, resumeIA, dateResumeIA | ✅ plan GRATUIT, adminId = Chef |
| `…/zones/{id}` | 1 : « Atelier A » | nom, actif | ✅ |
| `…/incidents/{id}` | 4 | les 24 champs enregistrés du modèle `Incident` | ✅ les 24 champs sont dans chaque incident |
| `…/incidents/{id}/historique/{statut}` | 1 ligne par statut atteint | ancienStatut, nouveauStatut, parId, parNom, date, commentaire | ✅ cohérent avec le statut (détail ci-dessous) |
| `…/incidents/{id}/actions/principale` | 2 (les 2 incidents traités) | description, assigneA, assigneNom, echeance, statut, preuvePhotoId, dateCreation, dateRealisation | ✅ statut TERMINEE + preuve |
| `…/photos/{id}` | 8 : 4 INCIDENT + 4 PREUVE | base64, incidentId, auteurId, type, dateCreation | ✅ chaque incident a sa photo ; voir section 3 pour les preuves |
| `notifications/{uid}/items/{id}` | Chef : 4 ; Marc : 6 | titre, message, incidentId, entrepriseId, date, lue | ✅ nombres attendus (détail ci-dessous) |

## 2. Cohérence des données

### Les 4 incidents

| Incident | Type / gravité final (humain) | Proposition de l'IA (`analyseIA`) | Statut | Historique | Action |
|---|---|---|---|---|---|
| Image de test (29/11, 10 h 20) | AUTRE / FAIBLE | AUTRE / FAIBLE | CLOS | OUVERT → EN_TRAITEMENT → CLOS | TERMINEE, preuve |
| Soudure sans masque | EPI_MANQUANT / ELEVEE | EPI_MANQUANT / ELEVEE | **CLOS** (29/11, 19 h 34) | OUVERT (Marc) → EN_TRAITEMENT (Chef) → CLOS (Chef, avec commentaire) | TERMINEE, preuve |
| Issue de secours bloquée | INCENDIE / ELEVEE | INCENDIE / ELEVEE | OUVERT | OUVERT | — |
| Étincelles de meulage | INCENDIE / MOYENNE | **AUTRE / FAIBLE** | OUVERT | OUVERT | — |

Points contrôlés :
- **Statut ↔ historique** : chaque incident a exactement une ligne d'historique par statut atteint,
  dans le bon ordre, avec l'auteur du changement.
- **Durée de résolution** : soudure, `dureeResolutionMinutes = 295` ; de 14 h 38 min 36 s à
  19 h 34 min 12 s, il s'écoule bien 295 minutes ✅. Incident de test : 5 minutes ✅.
- **Liens entre documents** :
  - chaque `photoId` d'incident pointe vers une photo de type INCIDENT du même incident ;
  - chaque `preuvePhotoId` pointe vers une photo de type PREUVE du même incident ✅.
- **Correction humaine tracée** : pour les étincelles, `analyseIA` (AUTRE/FAIBLE) diffère du choix
  final (INCENDIE/MOYENNE). C'est ce que l'IA réutilise pour apprendre.
- **Validation humaine** : `valideParUtilisateur = true` sur les 4 incidents ✅.
- **Suggestions d'actions** (`suggestionIA`) enregistrées sur les 4 incidents. Pour la soudure,
  l'action corrective reprend la suggestion de l'IA (bouton « Utiliser cette suggestion »).

### Les notifications
- **Chef : 4**, une par incident signalé (« Nouvel incident signalé — Atelier A »). Celle de
  l'incident de test est marquée lue.
- **Marc : 6**, soit 3 pour chacun des 2 incidents traités : « en traitement », « action
  assignée » et « clos » ✅.

## 3. Ce qui peut être amélioré

| Constat | Explication | Gravité |
|---|---|---|
| **2 photos de preuve inutiles** → ✅ **corrigé le 30/11** | Pour la soudure, 3 preuves avaient été envoyées ; l'action ne gardait que la dernière. **Correction** : une nouvelle preuve supprime l'ancienne dans la même écriture (`FirebaseConfig.ajouterPreuve`). Les règles autorisent cette suppression seulement pour une preuve que l'action ne référence plus ; la preuve actuelle et les photos d'incident restent protégées (5 nouveaux tests, 42/42). Règles publiées sur le vrai Firebase, puis vérifié en vrai : 2 preuves envoyées de suite sur l'incident « étincelles », il n'en reste qu'une dans la base. Les 2 anciennes photos inutiles de la soudure (17 h 32 et 17 h 33) ont été supprimées le 30/11 avec ton accord : il reste 7 photos, toutes utilisées (4 d'incident, 3 preuves). | Faible |
| `resumeIA` de l'entreprise périmé | Il dit « 4 incidents, 25 % résolus » alors qu'il y en a maintenant 2 sur 4 de résolus (50 %). | Aucune : depuis la correction du 29/11, l'appli **n'affiche plus** un résumé plus ancien que le dernier incident modifié |
| GPS vide sur 3 incidents | La permission de localisation a été refusée pendant les tests automatiques. L'incident de test a, lui, une position (adresse simulée de l'émulateur). | Aucune : le GPS est facultatif par conception |
| Étiquettes ML Kit parfois hors sujet | Par exemple « Space », « Jeans », « Hat ». ML Kit ne reconnaît que des objets généraux. | Aucune : c'est Gemini qui décide du type, l'humain valide |

## 4. Refaire la vérification
1. Ouvre https://console.firebase.google.com, puis le projet **SafeWork**, puis Firestore → Data.
2. Suis les chemins du tableau de la section 1 :
   - `utilisateurs` ;
   - `invitations` ;
   - `entreprises` → l'entreprise → `incidents` / `photos` / `zones` ;
   - `notifications` → une personne → `items`.
3. Pour un incident, ouvre aussi ses sous-collections `historique` et `actions`.
