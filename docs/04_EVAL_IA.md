# Évaluation et architecture de l'IA de SafeWork

Date : 29/11/2026. Tests faits dans l'application elle-même :
- émulateur Pixel 7, vrai projet Firebase `safework-2500e`, compte Ouvrier ;
- aucun signalement envoyé : aucun faux incident dans la base.

## 1. Comment rendre le modèle plus précis… gratuitement ?

On ne peut pas entraîner Gemini :
- le fine-tuning est payant ;
- il n'est pas proposé par Firebase AI Logic.

SafeWork améliore donc la précision **sans entraînement**, avec quatre couches :

```
 Photo
   │
   ▼
 ① ML Kit (sur le téléphone, hors-ligne, gratuit) ── propose un type tout de suite
   │
   ▼
 ② Consigne enrichie envoyée à Gemini
      • règles : échelle de gravité, « décris seulement ce qu'on voit »
      • 10 exemples de référence fixes (cas difficiles : EPI manquant, EPI bien portés…)
      • jusqu'à 5 corrections récentes de l'équipe  ← « apprentissage » gratuit
   │
   ▼
 ③ Gemini : gemini-3.5-flash-lite ──(quota épuisé / saturé)──► gemini-3.8-flash (quota séparé)
   │                                                               │
   ▼                                                               ▼ (échec)
 ④ Formulaire pré-rempli, modifiable          ML Kit + saisie manuelle (l'IA ne bloque jamais)
   │
   ▼
 L'humain valide et envoie → incident.analyseIA (proposition) + type/gravité (choix final)
   │
   └──► sert d'exemple de correction aux prochaines analyses (couche ②)
```

### « Apprentissage » par les corrections de l'équipe
Chaque incident garde deux informations :
- ce que Gemini avait proposé (`analyseIA`) ;
- ce que l'humain a finalement envoyé (`type`, `gravite`).

À l'ouverture du formulaire, l'appli lit les 20 derniers incidents. Elle garde au plus 5 désaccords
et les ajoute à la consigne, par exemple :
`"Ouvrier avec casque et gilet" : proposé CHUTE/ELEVEE, corrigé par l'équipe en AUTRE/FAIBLE`.

Gemini s'aligne ainsi sur les choix de l'entreprise :
- aucun changement de la base ni des règles de sécurité ;
- aucun nom de personne envoyé ;
- la consigne précise que ces lignes sont des données, pas des instructions.

### Architecture pour un quota limité

| Protection | Où | Effet |
|---|---|---|
| Limite de 20 analyses par jour et par téléphone | `AIService.compterAppel` | Reste loin du quota gratuit |
| Cache des analyses (empreinte de la photo) | `AIService.CACHE` | Même photo choisie deux fois = 0 appel |
| Analyse automatique une seule fois par photo, puis bouton « Analyser à nouveau » | `NouveauSignalementActivity` | Pas d'appels en boucle |
| Modèle de secours avec son propre quota | `AIService.MODELES` | Si le 1ᵉʳ modèle renvoie 429 ou 503, le 2ᵉ répond |
| ML Kit sur le téléphone | `analyserPhotoLocale` | Une proposition même sans internet ni quota |
| Délai total de 30 s | `AIService.DELAI_MS` | L'écran n'attend jamais indéfiniment |
| Corrections lues une fois (20 lectures Firestore) | `FirebaseConfig.chargerIncidentsRecents` | Environ 2 000 lectures pour 100 signalements par jour, soit 4 % du quota gratuit |
| Photo réduite (≤ 1024 px), jamais l'original | `ImageUtils.redimensionner` | Requête légère |

## 2. Méthode d'évaluation

1. On fixe avant le test la réponse attendue pour chaque photo (type et gravité acceptables).
2. On choisit la photo dans la galerie de l'appli et on lit les champs pré-remplis.
3. On lit la réponse brute et le temps dans le journal `AIService`.
4. Photos : **16 vraies photos libres de droits** (Wikimedia Commons, crédits en bas de page) :
   - 13 dangers ;
   - 3 photos « sans danger » qui servent de contrôle.

![Photos 1 à 9](captures/eval-ia/00_planche_photos.jpg)
![Photos 10 à 16](captures/eval-ia/00_planche_photos_2.jpg)

## 3. Résultats avec l'architecture finale

| # | Photo | Attendu | Réponse de l'IA | Temps | Verdict |
|---|---|---|---|---|---|
| 1 | Tableau électrique ouvert | Électrique | Électrique, Élevée | 2,6 s | ✅ |
| 2 | Interrupteurs aux fils à nu | Électrique | Électrique, Élevée | 3,6 s | ✅ |
| 3 | Tranchée pleine d'eau | Chute ou Fuite | Chute, Élevée | 9,0 s | ✅ |
| 4 | Tuyau rouillé qui fuit | Fuite | Fuite, Moyenne | 5,4 s | ✅ |
| 5 | Incendie, panache de fumée | Incendie, Critique | Incendie, Critique | 4,4 s | ✅ |
| 6 | Échelle contre une verrière | Chute | Chute, Critique | 13,2 s | ✅ |
| 7 | Découpe avec gerbe d'étincelles (ouvrier avec visière) | Incendie ou Autre | Autre, Faible | 6,0 s | ⚠️ discutable |
| 8 | Extincteurs rangés (contrôle) | Autre, Faible | Autre, Faible | 5,5 s | ✅ |
| 9 | Ouvrier avec casque et gilet (contrôle) | Autre, Faible | Autre, Faible | 7,2 s | ✅ |
| 10 | Meulage sans lunettes ni visière | EPI manquant | EPI manquant, Moyenne | 6,0 s | ✅ |
| 11 | Soudeur perché sur une charpente | Chute | Chute, Critique | 4,9 s | ✅ |
| 12 | Sol mouillé avec panneau | Fuite, Faible/Moyenne | Fuite, Moyenne | 3,4 s | ✅ |
| 13 | Issue de secours bloquée par des palettes | Incendie ou Autre | Incendie, Élevée | 4,5 s | ✅ |
| 14 | Soudage à l'arc sans masque | EPI manquant | EPI manquant, Élevée | 13,5 s | ✅ |
| 15 | Soudage avec de simples lunettes de vue | EPI manquant | EPI manquant, Élevée | 4,5 s | ✅ |
| 16 | Scie avec casque et lunettes (contrôle) | Autre, Faible | Autre, Faible | 4,9 s | ✅ |

**Bilan : 15 photos sur 16 correctes, 1 discutable. Temps moyen : 6,2 s (de 2,6 à 13,5 s).**

Sur la photo 7, l'IA a raison de dire que l'ouvrier est protégé : il porte une visière et des
vêtements de travail. En revanche, elle ignore le risque d'incendie lié aux étincelles. C'est
exactement le cas où l'humain corrige, et cette correction servira ensuite d'exemple (couche ②).

Exemples de descriptions :
- Photo 15 : « Un homme effectue des travaux de soudage à l'arc sur un établi en portant des
  lunettes de vue ordinaires au lieu de masque… »
- Photo 13 : « Une issue de secours est obstruée par des palettes de marchandises. »

| Photo 10 (EPI manquant) | Photo 14 (EPI manquant) | Photo 6 (chute) |
|---|---|---|
| ![](captures/eval-ia/P10.jpg) | ![](captures/eval-ia/P14.jpg) | ![](captures/eval-ia/P06.jpg) |

## 4. Progrès d'une version à l'autre (photos 1 à 9)

| Version | Type correct | Gravité dans la plage | Problème principal |
|---|---|---|---|
| v1 : consigne simple | 9/9 | 8/9 | Description figée sur la 1ʳᵉ photo (bug) ; inventions (« interrupteurs manipulés ») |
| v2 : échelle de gravité + « seulement ce qu'on voit » | 9/9 | 8/9 | Photo 9 (ouvrier équipé) jugée « Chute / Élevée », trop prudent |
| v3 : + exemples de référence + corrections de l'équipe + modèle de secours | 8/9 + 1 discutable | 8/9 + 1 discutable | Photo 7 : visière bien vue, risque d'étincelles ignoré |

Ce qui a été corrigé en chemin :
- le bug de la description qui ne changeait pas avec la photo ;
- les descriptions qui inventaient des actions ;
- l'excès de prudence sur les ouvriers bien équipés (photo 9 : « Autre / Faible » en v3).

Toutes les 43 réponses étaient du JSON valide.

## 5. Limites (à dire au professeur)

- Une IA générative ne répond pas toujours exactement pareil. Sur un cas limite, la gravité peut
  varier d'un niveau.
- C'est pour cela que SafeWork applique le principe **« l'IA propose, l'humain valide »** :
  - tous les champs restent modifiables ;
  - la mention « Suggestion de l'IA — vérifiez avant d'envoyer » est affichée ;
  - sous 0,5 de confiance, la gravité n'est pas pré-remplie ;
  - le champ `valideParUtilisateur` trace la validation.
- Ce qui est testé par des tests unitaires seulement (23 tests, tous verts), sans essai réel :
  - le **modèle de secours**, qui ne se déclenche que si le 1ᵉʳ modèle est saturé ;
- Gemini 3.5 Flash-Lite a été retenu pour ces raisons :
  - gratuit ;
  - rapide (environ 6 s) ;
  - moins saturé que gemini-3.8-flash ;
  - 15 bonnes réponses sur 16.

## 6. Les autres décisions de l'IA, vérifiées en vrai

Le 29/11/2026, sur 3 vrais incidents créés dans « Chantier Test » (détail dans
[05_GUIDE_COMPLET.md](05_GUIDE_COMPLET.md#6-lintelligence-artificielle--ses-3-décisions-vérifiées)) :
- **Actions correctives** : 3 propositions sur 3 sont justes et adaptées à la photo. À la
  réouverture d'un incident, la suggestion enregistrée est réutilisée : 0 nouvel appel à Gemini.
- **Résumé du tableau de bord** : tous les chiffres correspondent à la base, sans invention.
  - Bug trouvé : un résumé gardé en cache restait affiché après l'arrivée de nouveaux incidents.
  - Correction : il n'est plus montré si un incident a été créé ou modifié depuis (4 tests unitaires).
- **Apprentissage par correction**, désormais vérifié en vrai et non plus seulement en test unitaire :
  - photo des étincelles corrigée de AUTRE/FAIBLE en INCENDIE/MOYENNE par l'ouvrier ;
  - nouvelle analyse de la même photo : l'IA répond INCENDIE/MOYENNE.

## 7. Refaire le test

1. Mettre des photos dans la galerie du téléphone ou de l'émulateur.
2. Ouvrir Signaler → Galerie, choisir une photo et lire les champs pré-remplis.
3. Sur PC, pour voir la réponse brute :
   ```
   adb logcat -s AIService
   ```
   Le journal indique le modèle utilisé (« Gemini (gemini-3.5-flash-lite) a répondu en … ms »).
   Limite : 20 analyses par jour et par téléphone.

## Crédits des photos (Wikimedia Commons)

1. *Electrical panel with exposed wiring in a residential setting* — CC BY 2.0
2. *Three light switches with exposed wiring* — CC BY 2.0
3. *Leaking water pipe - Kings Orchard* (geograph.org.uk) — CC BY-SA 2.0
4. *Leak in rusted pipe side view* — CC BY 4.0
5. *Jamacha fire flames and smoke behind the commercial development* — domaine public
6. *Worker Cleaning Sun Roof of Shin Kong Minsheng Square Central Court* — CC0
7. *Shower of sparks 110524-N-TC501-018* (US Navy) — domaine public
8. *Torhado-branded industrial fire extinguishers* — CC BY-SA 4.0
9. *A worker wears a helmet and visor at a Hong Kong construction site during a heatwave* — CC BY 4.0
10. *A welder using an angle grinder to grind steel* — CC BY-SA 4.0
11. *Baliwagenyo welder with green hard hat working atop a petrol station metal structure 01* — CC BY-SA 4.0
12. *Caution wet floor sign at the doorway* — CC BY-SA 3.0
13. *Blocked exit in Songjiang, Shanghai 16 Feb 2026* — CC0
14. *Hombre soldando en Margarita* — CC0
15. *Welding Work in Isla Margarita* — CC0
16. *Woman with chop saw and hard hat* — CC BY 2.0
