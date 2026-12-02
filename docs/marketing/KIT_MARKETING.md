# Kit marketing SafeWork

> Tout ce qu'il faut pour présenter et faire connaître SafeWork : positionnement, slogans, textes prêts à publier,
> visuels, script vidéo et plan de lancement.
> **Règle d'or :** on n'affirme que ce qui est vrai et vérifié. Aucun faux témoignage, aucun chiffre inventé.

---

## 1. Positionnement en une phrase

**SafeWork permet à n'importe quel ouvrier de signaler un danger en moins de 30 secondes, et au responsable sécurité de le suivre jusqu'à sa résolution, avec l'aide de l'IA.**

| | |
|---|---|
| **Pour qui** | Usines, chantiers, ateliers, entrepôts : PME de 10 à 500 personnes |
| **Qui l'utilise** | Ouvriers et techniciens (signalent), responsables HSE / QHSE (traitent et pilotent), gérants (invitent l'équipe) |
| **Problème** | Les dangers et presque-accidents sont signalés à l'oral, sur papier, ou pas du tout. Le responsable l'apprend trop tard, et il n'y a aucune trace |
| **Solution** | Photo + position + gravité en 30 s, notification immédiate, action corrective avec échéance, clôture avec preuve photo, tableau de bord |
| **Différence** | L'IA lit la photo et pré-remplit le formulaire ; fonctionne sans réseau ; gratuit ; 100 % en français |

## 2. Les 3 personas

1. **Karim, 34 ans, cariste.** Il voit une palette mal posée. Il n'a pas le temps de remplir un formulaire papier.
   → *« Je prends une photo, l'appli remplit presque tout, j'envoie. 20 secondes. »*
2. **Sophie, 41 ans, responsable QHSE.** Elle découvre les problèmes trop tard, dans des réunions mensuelles.
   → *« Je suis prévenue tout de suite, j'assigne une action, et je vois la preuve quand c'est réglé. »*
3. **Marc, 55 ans, gérant de PME.** Il doit prouver aux contrôles qu'il suit les risques.
   → *« J'ai un historique complet de chaque incident et un tableau de bord par zone. »*

## 3. Slogans (au choix)

- **Un danger ? Signalé en 30 secondes.** *(slogan principal)*
- L'IA propose. L'humain décide.
- Du signalement à la preuve de résolution.
- Chaque presque-accident signalé, c'est un accident que l'on peut éviter.
- La sécurité de votre site, dans la poche de chaque ouvrier.

## 4. Arguments vérifiés (utilisables tels quels)

| Argument | Preuve dans le projet |
|---|---|
| Signalement en moins de 30 secondes | Parcours A ([03_TESTS_V2](../03_TESTS_V2.md)) |
| L'IA a bien classé 15 photos réelles sur 16 lors de notre test | [04_EVAL_IA](../04_EVAL_IA.md) |
| Fonctionne sans réseau, envoi automatique au retour du réseau | Captures 15 et 16 |
| Données de chaque entreprise isolées, 42 tests de sécurité automatiques | `tests-regles/` |
| Gratuit, sans carte bancaire | Firebase Spark + Cloudflare gratuit |
| Lisible sur tous les téléphones, même avec une très grande police | Test 100 % → 200 % ([07_AUDIT](../07_AUDIT_ET_FEUILLE_DE_ROUTE.md)) |

**Interdit :** « réduit les accidents de X % », « utilisé par des centaines d'entreprises », « certifié ISO 45001 ». Rien de tout cela n'est prouvé.

---

> **Pour publier :** les PDF prêts (carrousel LinkedIn, plaquette A4) et la liste des endroits où publier sont dans le [guide de publication](GUIDE_PUBLICATION.md).

## 5. Visuels prêts à publier (`visuels/`)

| Fichier | Format | Où le publier |
|---|---|---|
| `01_signaler_en_30_secondes.png` | Carré 1080 × 1080 | LinkedIn, Instagram, Facebook (post de lancement) |
| `02_ia_propose_humain_decide.png` | Carré 1080 × 1080 | LinkedIn (post sur l'IA) |
| `03_du_signalement_a_la_preuve.png` | Carré 1080 × 1080 | LinkedIn, Facebook |
| `04_pilotez_la_securite.png` | Carré 1080 × 1080 | LinkedIn (cible : responsables HSE) |
| `05_story_verticale.png` | Vertical 1080 × 1920 | Story Instagram, statut WhatsApp, TikTok |

Toutes les captures sont de **vraies captures de l'appli** avec des données de test fictives (« Chantier Test », « Marc »).

---

## 6. Textes prêts à publier

### 6.1 LinkedIn — post de lancement (avec le visuel 01)

> 🦺 Dans beaucoup d'usines et de chantiers, un danger repéré par un ouvrier finit… dans une conversation à la machine à café.
>
> Nous avons créé **SafeWork**, une application Android qui permet de **signaler un danger en moins de 30 secondes** :
> 📸 une photo, 📍 la position, ⚠️ la gravité, et le responsable sécurité est prévenu tout de suite.
>
> Ce qui la rend différente :
> ✅ l'IA lit la photo et pré-remplit le signalement (l'humain vérifie toujours) ;
> ✅ elle fonctionne même sans réseau ;
> ✅ chaque incident est suivi jusqu'à sa résolution, avec une photo de preuve ;
> ✅ un tableau de bord montre les zones à risque.
>
> Projet réalisé par Yassine Aounallah et Yassine Laribi dans le cadre de notre mini-projet de développement Android.
> Vos retours de responsables HSE et de chefs de chantier nous intéressent beaucoup 👇
>
> #SantéSécuritéAuTravail #HSE #QHSE #Prévention #Android #IA

### 6.2 LinkedIn — post sur l'IA (avec le visuel 02)

> 🤖 « L'IA propose. L'humain décide. »
>
> Dans SafeWork, quand un ouvrier photographie un danger, deux IA travaillent ensemble :
> 1️⃣ **ML Kit**, directement sur le téléphone (même sans internet), reconnaît les objets ;
> 2️⃣ **Gemini** comprend la scène et propose le type de danger, la gravité et une description.
>
> Mais rien n'est envoyé sans validation humaine : chaque suggestion est modifiable. Et quand l'équipe corrige l'IA, ces corrections sont réutilisées pour les analyses suivantes.
>
> Sur notre test avec 16 vraies photos de dangers, l'IA a proposé le bon type 15 fois.
>
> #IA #SécuritéAuTravail #Prévention #Innovation

### 6.3 Facebook / Instagram (visuel 01 ou story 05)

> Un danger au travail ? 📸 Une photo, et c'est signalé en 30 secondes.
> SafeWork prévient tout de suite le responsable sécurité et suit le problème jusqu'à ce qu'il soit réglé ✅
> Gratuit • En français • Fonctionne sans réseau
> #sécurité #chantier #usine #prévention

### 6.4 E-mail de démarchage à un responsable HSE

> **Objet :** Signaler un danger en 30 secondes, depuis le terrain
>
> Bonjour [Prénom],
>
> Sur vos sites, combien de presque-accidents ne remontent jamais jusqu'à vous ?
>
> Nous avons développé **SafeWork**, une application Android gratuite :
> - vos équipes signalent un danger en moins de 30 secondes (photo, position, gravité) ;
> - vous êtes prévenu immédiatement, vous assignez une action avec une échéance ;
> - l'incident est clôturé avec une photo de preuve, et tout reste dans l'historique ;
> - un tableau de bord vous montre les zones et les types de risques.
>
> Seriez-vous d'accord pour une démonstration de 15 minutes, ou pour la tester avec une équipe pendant 2 semaines ?
>
> Bien cordialement,
> [Nom] — [Téléphone]

> ⚠️ N'envoyer qu'à des personnes qui acceptent d'être contactées (RGPD : prospection B2B ciblée et lien de désinscription).

### 6.5 Flyer A5 (à imprimer pour une salle de pause)

> **UN DANGER ? SIGNALEZ-LE EN 30 SECONDES.**
> 1. Ouvrez SafeWork
> 2. Appuyez sur « SIGNALER UN DANGER »
> 3. Prenez une photo, envoyez.
> Votre responsable sécurité est prévenu tout de suite.
> *En cas de danger grave et immédiat : alertez d'abord les secours (112).*

---

## 7. Script vidéo de 30 secondes (TikTok, Reels, YouTube Shorts)

| Temps | Image | Voix / texte à l'écran |
|---|---|---|
| 0–3 s | Gros plan : un câble dénudé au sol | « Ce câble, tout le monde l'a vu. Personne ne l'a signalé. » |
| 3–8 s | Un ouvrier sort son téléphone, appuie sur le gros bouton orange | « Avec SafeWork, ça prend 30 secondes. » |
| 8–14 s | Photo prise, l'IA remplit « Risque électrique, Élevée » | « L'IA reconnaît le danger. Vous vérifiez, vous envoyez. » |
| 14–20 s | Téléphone du responsable : notification | « Le responsable sécurité est prévenu tout de suite. » |
| 20–26 s | Action assignée, puis photo de preuve, puis statut « Résolu » | « Il agit, et le problème est réglé, preuve à l'appui. » |
| 26–30 s | Logo SafeWork + slogan | « SafeWork. Un danger ? Signalé en 30 secondes. » |

**Tournage :** l'écran de l'appli peut être filmé avec l'enregistreur d'écran du téléphone (Samsung : panneau rapide → « Enregistreur d'écran »).

---

## 8. Plan de lancement en 4 étapes (gratuit)

| Étape | Action | Objectif |
|---|---|---|
| 1. Soutenance | Démo en direct + visuels dans les slides | Convaincre le jury |
| 2. Pilote | 1 ou 2 entreprises proches (stage, famille, entreprise locale) testent 2 semaines | Premiers vrais retours, premiers vrais chiffres |
| 3. Contenu | 1 post LinkedIn par semaine (visuels 01 → 04), vidéo de 30 s | Se faire connaître des responsables HSE |
| 4. Diffusion | Page de présentation (Firebase Hosting gratuit) + APK téléchargeable, puis Google Play si décision prise | Rendre l'installation facile |

**À mesurer pendant le pilote** (pour avoir enfin des chiffres vrais) : nombre de signalements par semaine, temps moyen de résolution, part des incidents clôturés avec preuve, avis des utilisateurs.

---

## 9. Avant de publier quoi que ce soit en public

- [ ] Vérifier que le nom « SafeWork » est libre (INPI / EUIPO) : des organismes publics australiens l'utilisent déjà.
- [ ] Mettre en ligne la politique de confidentialité.
- [ ] Ne publier que des captures avec des données fictives (jamais de vrais noms d'employés).
- [ ] Rappeler partout que l'appli ne remplace pas les secours.
