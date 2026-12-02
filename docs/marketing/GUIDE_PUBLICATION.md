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

- [ ] **Relire le PDF une dernière fois** : nom, chiffres, captures.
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

> Sur un chantier ou dans un atelier, un câble dénudé peut rester au sol des jours entiers : chacun pense que quelqu'un d'autre l'a déjà signalé. En France, 783 personnes sont mortes d'un accident du travail en 2025 (Assurance Maladie, octobre 2026), et avant un accident il y a souvent un danger que personne n'a fait remonter.
>
> J'ai développé SafeWork, une application Android pour signaler un danger en 30 secondes. L'ouvrier prend une photo, l'IA propose le type de danger et la gravité, il vérifie et il envoie. Le responsable sécurité reçoit une notification, assigne une action avec une échéance et clôture le dossier avec une photo de preuve.
>
> L'appli fonctionne sans réseau, elle est gratuite et entièrement en français. Lors d'un test sur 16 vraies photos de dangers, l'IA a proposé le bon type 15 fois.
>
> Je cherche deux entreprises (industrie, BTP, logistique) prêtes à la tester avec une équipe pendant deux semaines. Si vous êtes responsable HSE, chef de chantier ou gérant de PME, écrivez-moi en message privé. Et si vous avez déjà un outil, dites-moi en commentaire ce qui lui manque.
>
> Les 8 pages ci-dessous montrent l'appli écran par écran.
>
> #SantéSécuritéAuTravail #QHSE #HSE #Prévention #BTP #Industrie

### 4.2 LinkedIn en anglais (tous les autres pays)

> On a building site, an exposed cable can sit on the floor for days because everyone assumes someone else has already reported it. The ILO estimates that close to 3 million people die every year from work-related accidents and diseases, and an accident is often preceded by a hazard nobody reported.
>
> I built SafeWork, an Android app for reporting a workplace hazard in 30 seconds. A worker takes a photo, the AI suggests the hazard type and severity, the worker checks it and sends it. The safety manager gets a notification, assigns a corrective action with a deadline, and closes the case with a photo as proof.
>
> It works offline and it's free. The interface is in French for now, and other languages are planned. In a test on 16 real hazard photos, the AI suggested the right type 15 times.
>
> If you work in EHS, how do people report hazards on your sites today? I'd like to hear what works and what doesn't, in the comments or by message.
>
> #WorkplaceSafety #EHS #OSH #NearMiss #HSE

> Le carrousel PDF est en français : en anglais, publie plutôt **une image** (visuel 01) avec ce texte.

### 4.3 Groupe Facebook (BTP, QHSE, prévention)

> Bonjour à tous. J'ai développé SafeWork, une appli Android gratuite pour signaler un danger au travail en 30 secondes : une photo, l'IA propose le type et la gravité, et le responsable suit le danger jusqu'à ce qu'il soit réglé. Je cherche des avis de gens du terrain : qu'est-ce qui vous empêche aujourd'hui de signaler un danger ? Si ce message n'est pas autorisé dans le groupe, dites-le-moi et je le retire.

### 4.4 Message privé à un responsable HSE (seulement à quelqu'un qui a réagi à ton post)

> Bonjour [Prénom], merci d'avoir réagi à mon post sur SafeWork. Votre avis de professionnel m'intéresse : seriez-vous d'accord pour un appel de 15 minutes, ou pour tester l'appli avec une équipe pendant deux semaines ? Je vous joins la plaquette de deux pages. Bonne journée, Yassine

## 5. Où publier

### France

| Où | Format | Pourquoi | Attention |
|---|---|---|---|
| **LinkedIn** (ton profil) | Carrousel PDF + texte 4.1 | Les responsables HSE, QHSE et chefs de chantier y sont | Publier depuis ton vrai profil, pas depuis une fausse page entreprise |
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
| 1 | Carrousel PDF sur LinkedIn (ton profil, texte 4.1). Répondre à tous les commentaires |
| 2 | Visuel 02 (IA) sur LinkedIn + post en anglais (4.2). Partage dans 2 ou 3 groupes |
| 3 | Vidéo de 30 s (TikTok, Reels, Shorts) + story 05. Plaquette envoyée aux personnes intéressées |
| 4 | Bilan : combien de messages, combien de candidats pilotes ? Post « ce qu'on a appris » avec les vrais retours |

## 7. Règles à respecter

- **Pas de spam** : pas de messages privés à des inconnus en masse, pas le même post copié partout.
- **RGPD** : écrire en privé seulement à des personnes qui ont montré de l'intérêt ; respecter un refus.
- **Pas de faux** : pas de faux avis, pas de faux clients, pas de chiffre inventé (« −50 % d'accidents »).
- **Sécurité d'abord** : rappeler que l'appli ne remplace pas les secours (c'est déjà écrit dans les PDF).
- **Photos** : seulement des données de test fictives (« Chantier Test », « Marc ») ; jamais le vrai nom d'un employé ni une photo prise chez un client sans son accord.
