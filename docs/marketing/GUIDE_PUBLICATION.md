# Guide de publication : où et comment publier SafeWork

> Tout est prêt à publier. **C'est toi qui publies** : je ne poste rien et je n'envoie aucun message à ta place.
> Règle d'or : seulement des faits vrais (voir le [kit marketing](KIT_MARKETING.md), section 4), jamais de faux chiffres ni de faux avis.

## 1. Les fichiers à utiliser

| Fichier | Format | Où |
|---|---|---|
| [`pdf/SafeWork_carrousel_LinkedIn.pdf`](pdf/SafeWork_carrousel_LinkedIn.pdf) | 8 pages 1080 × 1350 qu'on fait défiler | **Post « document » LinkedIn** (le format qui marche le mieux pour présenter un projet) |
| [`pdf/SafeWork_plaquette_A4.pdf`](pdf/SafeWork_plaquette_A4.pdf) | 2 pages A4 | Pièce jointe d'un e-mail, impression pour un salon, envoi à un responsable HSE ou au jury |
| [`visuels/01` à `04`](visuels/) | Carrés 1080 × 1080 | Posts Facebook, Instagram, LinkedIn (une image) |
| [`visuels/05_story_verticale.png`](visuels/05_story_verticale.png) | Vertical 1080 × 1920 | Story Instagram, statut WhatsApp, TikTok |

Pour modifier les PDF : changer [`pdf/generer_pdf.py`](pdf/generer_pdf.py) puis lancer `python docs/marketing/pdf/generer_pdf.py`.

## 2. Avant de publier (5 minutes)

- [ ] **Accord de Yassine Laribi** : son nom est dans les PDF. Il doit être d'accord, et vous pouvez publier tous les deux le même jour.
- [ ] **Profil LinkedIn à jour** : photo, titre (ex. « Étudiant en développement mobile · Créateur de SafeWork »), section « Projets » avec SafeWork.
- [ ] **Pas de lien de téléchargement public pour l'instant** : l'APK n'est pas diffusé publiquement. On invite donc à écrire en **message privé** pour une démo ou un pilote (c'est ce que disent les PDF).
- [ ] Pour une campagne publique à grande échelle (pas pour un post de présentation), vérifier d'abord le nom « SafeWork » : il est déjà utilisé par des organismes de sécurité au travail (voir [08_PROTECTION](../08_PROTECTION_ANTI_COPIE.md)).

## 3. Publier le carrousel sur LinkedIn (pas à pas)

1. Sur LinkedIn, clique sur **« Commencer un post »**.
2. Clique sur **« + »** (ou « Plus »), puis **« Ajouter un document »**.
3. Choisis `SafeWork_carrousel_LinkedIn.pdf`.
4. Donne un titre au document : **« SafeWork : un danger ? Signalé en 30 secondes »**.
5. Colle le texte du post (section 4.1 ou 4.2) au-dessus du document.
6. Clique sur **« Publier »**.
7. Pendant la première heure, **réponds à chaque commentaire** : c'est ce qui fait circuler le post.

**Quand ?** L'habitude sur LinkedIn est de publier du mardi au jeudi, entre 8 h et 10 h (heure du pays visé). C'est une habitude, pas une garantie : regarde ensuite tes statistiques.

## 4. Textes prêts à coller

### 4.1 LinkedIn en français (France et pays francophones)

> 🦺 Ce câble dénudé, tout le monde l'a vu. Personne ne l'a signalé.
>
> En France, 764 personnes sont mortes d'un accident du travail en 2024. Avant un accident, il y a souvent des dangers visibles que personne ne remonte : à l'oral, sur papier ou sur WhatsApp, le responsable sécurité l'apprend trop tard.
>
> Avec Yassine Laribi, nous avons créé **SafeWork**, une application Android qui permet de **signaler un danger en 30 secondes** :
> 📸 une photo
> 🤖 l'IA propose le type et la gravité (l'humain vérifie toujours)
> 🔔 le responsable est prévenu tout de suite, et suit le danger jusqu'à sa résolution, preuve à l'appui
>
> Elle marche sans réseau, elle est gratuite et 100 % en français.
>
> 👉 Nous cherchons **2 entreprises pilotes** (industrie, BTP, logistique) pour la tester pendant 2 semaines. Responsable HSE, chef de chantier, gérant de PME : écrivez-nous en message privé, ou dites-nous en commentaire ce qui manque à votre outil actuel.
>
> #SantéSécuritéAuTravail #QHSE #HSE #Prévention #BTP #Industrie #Android

### 4.2 LinkedIn en anglais (tous les autres pays)

> 🦺 Everyone saw that exposed cable. Nobody reported it.
>
> Close to 3 million people die every year from work-related accidents and diseases, according to the ILO. Many accidents are preceded by hazards that nobody reports, because reporting is slow, done on paper, or never followed up.
>
> With Yassine Laribi, we built **SafeWork**, an Android app to **report a workplace hazard in 30 seconds**:
> 📸 take a photo
> 🤖 AI suggests the hazard type and severity (a human always confirms)
> 🔔 the safety manager is notified instantly and tracks the hazard until it is fixed, with photo proof
>
> It works offline and it is free. The interface is in French for now; other languages are on our roadmap.
>
> 👉 We'd love feedback from EHS professionals: what does your current hazard reporting process look like? Comments and DMs welcome.
>
> #WorkplaceSafety #EHS #OSH #NearMiss #HSE #SafetyFirst #Android

> Le carrousel PDF est en français : en anglais, publie plutôt **une image** (visuel 01) ou le PDF avec ce texte, en précisant que l'appli est en français pour l'instant.

### 4.3 Groupe Facebook (BTP, QHSE, prévention)

> Bonjour à tous 👋 Nous sommes deux étudiants en développement mobile et nous avons créé SafeWork, une appli Android gratuite pour signaler un danger au travail en 30 secondes (photo, IA qui propose le type et la gravité, suivi jusqu'à la résolution).
> Nous cherchons des retours de gens du terrain : qu'est-ce qui vous empêche aujourd'hui de signaler un danger ? Merci d'avance 🙏
> (Si ce message n'est pas autorisé dans le groupe, dites-le-moi et je le retire.)

### 4.4 Message privé à un responsable HSE (seulement à quelqu'un qui a réagi à ton post)

> Bonjour [Prénom], merci pour votre réaction à notre post sur SafeWork ! Je serais ravi d'avoir votre avis de professionnel : seriez-vous d'accord pour un appel de 15 minutes, ou pour tester l'appli avec une équipe pendant 2 semaines ? Je vous joins notre plaquette (2 pages). Bonne journée, [Ton prénom]

## 5. Où publier

### France

| Où | Format | Pourquoi | Attention |
|---|---|---|---|
| **LinkedIn** (ton profil + celui de Yassine Laribi) | Carrousel PDF + texte 4.1 | Les responsables HSE, QHSE et chefs de chantier y sont | Publier depuis vos profils, pas depuis une fausse page entreprise |
| **Groupes LinkedIn** | Texte 4.1 + PDF | Tape « QHSE », « HSE », « prévention des risques », « BTP » dans la recherche, onglet « Groupes » | Lire les règles de chaque groupe ; ne pas poster le même message dans 20 groupes le même jour |
| **Groupes Facebook** BTP / chantier / QHSE | Texte 4.3 + visuel 01 | Beaucoup de gens de terrain | Certains groupes interdisent la promotion : demander à l'admin |
| **Ton école / IUT** | Plaquette A4, carrousel | Réseau des anciens, enseignants, incubateur de l'école | Demander au service communication ou à l'incubateur |
| **Statut étudiant-entrepreneur (réseau PEPITE)** | Plaquette A4 | Accompagnement gratuit des étudiants qui créent un projet | Se renseigner auprès du PEPITE de ton établissement |
| **Salon Préventica** (prévention et santé au travail) | Plaquette A4 imprimée | Rencontrer des préventeurs et responsables HSE en vrai | Y aller comme visiteur pour échanger, vérifier dates et lieu sur le site officiel |

### Pays francophones (Belgique, Suisse, Québec, Maghreb, Afrique de l'Ouest)

- **Le même post LinkedIn en français (4.1)** : il est vu dans tous ces pays, et l'appli est déjà 100 % en français.
- Ajoute des hashtags locaux selon ton réseau (ex. #Québec, #Maroc, #Tunisie, #Sénégal, #Belgique).
- Les groupes LinkedIn et Facebook de prévention / QHSE de chaque pays : même méthode de recherche que pour la France.

### International

| Où | Format | Attention |
|---|---|---|
| **LinkedIn en anglais** | Texte 4.2 + visuel 01 | Dire que l'interface est en français pour l'instant |
| **Reddit** : communautés de développeurs Android et de sécurité au travail | Texte court + 1 capture | Chaque communauté a ses règles (souvent un jour ou un fil dédié aux projets) : les lire avant |
| **X / Twitter** avec #buildinpublic | Visuels 01 à 04, un par jour | Raconter la création du projet plutôt que vendre |
| **TikTok, Instagram Reels, YouTube Shorts** | Vidéo de 30 s (script dans le [kit](KIT_MARKETING.md), section 7) + story 05 | Filmer de vraies personnes seulement avec leur accord, jamais un vrai chantier sans autorisation |
| **Product Hunt, Indie Hackers** | Plus tard | Il faut d'abord une page publique et un lien de téléchargement |

## 6. Plan sur 4 semaines

| Semaine | Action |
|---|---|
| 1 | Carrousel PDF sur LinkedIn (vos 2 profils, texte 4.1). Répondre à tous les commentaires |
| 2 | Visuel 02 (IA) sur LinkedIn + post en anglais (4.2). Partage dans 2 ou 3 groupes |
| 3 | Vidéo de 30 s (TikTok, Reels, Shorts) + story 05. Plaquette envoyée aux personnes intéressées |
| 4 | Bilan : combien de messages, combien de candidats pilotes ? Post « ce qu'on a appris » avec les vrais retours |

## 7. Règles à respecter

- **Pas de spam** : pas de messages privés à des inconnus en masse, pas le même post copié partout.
- **RGPD** : écrire en privé seulement à des personnes qui ont montré de l'intérêt ; respecter un refus.
- **Pas de faux** : pas de faux avis, pas de faux clients, pas de chiffre inventé (« −50 % d'accidents »).
- **Sécurité d'abord** : rappeler que l'appli ne remplace pas les secours (c'est déjà écrit dans les PDF).
- **Photos** : seulement des données de test fictives (« Chantier Test », « Marc ») ; jamais le vrai nom d'un employé ni une photo prise chez un client sans son accord.
