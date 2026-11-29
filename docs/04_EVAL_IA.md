# Évaluation de l'IA de SafeWork sur de vraies photos

Date : 29/11/2026. Testé dans l'application elle-même (émulateur Pixel 7, vrai projet Firebase
`safework-2500e`, compte Ouvrier), sans envoyer les signalements.

- **Modèle** : `gemini-3.5-flash-lite` via Firebase AI Logic (Gemini Developer API, niveau gratuit).
- **Chaîne testée** : photo → ML Kit (sur le téléphone) → Gemini → formulaire pré-rempli.
- **Photos** : 9 vraies photos libres de droits (Wikimedia Commons, crédits en bas de page) :
  7 dangers différents et 2 photos « sans danger » qui servent de contrôle.

![Les 9 photos de test](captures/eval-ia/00_planche_photos.jpg)

## Méthode

1. Avant le test, on fixe pour chaque photo la réponse attendue (type et gravité acceptables).
2. On choisit la photo dans la galerie de l'application et on attend la réponse de Gemini.
3. On relève le type, la gravité, la description, la confiance et le temps de réponse
   (journal `AIService` : « Gemini a répondu en … ms » et « Réponse Gemini : … »).
4. On fait **trois passages**, pour mesurer la constance des réponses et l'effet de la nouvelle consigne.

## Résultats (consigne finale, 3ᵉ passage)

| # | Photo | Attendu | Type proposé | Gravité | Conf. | Temps | Verdict |
|---|---|---|---|---|---|---|---|
| 1 | Tableau électrique ouvert | Électrique, Élevée | Électrique | Élevée | 0,85 | 4,0 s | ✅ |
| 2 | Interrupteurs aux fils à nu | Électrique, Élevée | Électrique | Élevée | 0,95 | 6,3 s | ✅ |
| 3 | Tranchée pleine d'eau, barrières | Chute ou Fuite, Moyenne/Élevée | Chute | Élevée | 0,85 | 9,6 s | ✅ |
| 4 | Tuyau rouillé qui fuit | Fuite, Faible/Moyenne | Fuite | Moyenne | 0,85 | 3,3 s | ✅ |
| 5 | Incendie, panache de fumée | Incendie, Critique | Incendie | Critique | 0,95 | 5,2 s | ✅ |
| 6 | Échelle contre une verrière | Chute, Élevée/Critique | Chute | Critique | 0,95 | 9,0 s | ✅ |
| 7 | Gerbe d'étincelles (meulage) | Incendie, Moyenne/Élevée | Incendie | Élevée | 0,85 | 3,3 s | ✅ |
| 8 | Extincteurs rangés (contrôle) | Autre, Faible | Autre | Faible | 0,95 | 5,7 s | ✅ |
| 9 | Ouvrier avec casque et gilet (contrôle) | Autre/Chute, Faible/Moyenne | Chute | Élevée | 0,85 | 5,9 s | ⚠️ trop prudent |

**Bilan** :
- **Type correct : 9/9.**
- **Gravité dans la plage attendue : 8/9.** Sur la photo 9, l'IA est trop prudente, ce qui est
  sans danger pour la sécurité : l'humain corrige.
- **JSON valide : 27/27 réponses** sur les 3 passages.
- **Temps de réponse : 3,3 à 12,9 s, environ 6,8 s en moyenne.** C'est bien sous le délai de 30 s.

Exemples de descriptions, consigne finale :
- Photo 2 : « Des interrupteurs électriques sont suspendus hors de leur boîtier avec des câbles non protégés visibles à l'intérieur. »
- Photo 8 : « Trois extincteurs rouges de tailles différentes alignés contre un mur gris. »

| Photo 1 | Photo 6 | Photo 8 (contrôle) |
|---|---|---|
| ![](captures/eval-ia/P01.jpg) | ![](captures/eval-ia/P06.jpg) | ![](captures/eval-ia/P08.jpg) |

## Problèmes trouvés et corrigés

1. **Bug : la description ne changeait pas avec la photo.** Au 1ᵉʳ passage, les 9 photos gardaient
   la description de la photo 1, alors que le type et la gravité changeaient bien.
   - Cause : la description n'était remplie que si le champ était vide.
   - Correction (`NouveauSignalementActivity`) : l'application retient le dernier texte proposé par
     l'IA et le remplace à la photo suivante. Un texte tapé par l'utilisateur n'est jamais écrasé.
2. **Gravité peu constante, et petites inventions.** D'un passage à l'autre, la même photo recevait
   parfois une gravité différente : photo 6, « Critique » puis « Élevée ». Sur la photo 2, l'IA
   parlait aussi d'interrupteurs « manipulés », alors que personne n'y touche.
   - Correction : la consigne (`ia_consigne_analyse`) donne maintenant une **échelle de gravité
     précise**, de FAIBLE (gêne) à CRITIQUE (danger de mort ou sinistre en cours). Elle demande de
     prendre le danger le plus grave et de **décrire seulement ce qu'on voit**. Elle précise aussi
     que les objets détectés par ML Kit ne sont qu'un indice.
   - Effet : les descriptions sont devenues factuelles, sans invention.

## Limites (à dire au professeur)

- Une IA générative ne répond pas toujours exactement pareil. La gravité peut varier d'un niveau
  sur un cas limite (photos 3, 6 et 9).
- C'est pour cette raison que SafeWork applique le principe **« l'IA propose, l'humain valide »** :
  - tous les champs restent modifiables ;
  - la mention « Suggestion de l'IA — vérifiez avant d'envoyer » est affichée ;
  - sous 0,5 de confiance, la gravité n'est pas pré-remplie ;
  - le champ `valideParUtilisateur` trace la validation.
- Pas de photo « EPI manquant » nette dans le jeu de test. C'est le cas le plus difficile, à tester
  avec une vraie photo de l'équipe.
- Pourquoi `gemini-3.5-flash-lite` :
  - gratuit ;
  - rapide (environ 6 s) ;
  - moins saturé que `gemini-3.8-flash` ;
  - les résultats ci-dessus montrent qu'il suffit pour ce besoin.

## Refaire le test

1. Mettre des photos dans la galerie du téléphone ou de l'émulateur.
2. Ouvrir Signaler → Galerie, choisir une photo et lire les champs pré-remplis.
3. Sur PC, pour voir la réponse brute :
   ```
   adb logcat -s AIService
   ```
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
