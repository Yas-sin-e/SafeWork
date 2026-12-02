# Identité visuelle SafeWork

## Le symbole « Parole »

![Icône SafeWork](rendus/safework-icone-app.png)

**L'idée en une phrase :** un triangle de danger en forme de bulle de discussion, avec « … » dedans. *Chaque ouvrier peut dire le danger.*

- Le **triangle** est le signe universel du danger.
- La **bulle** dit « signaler, prendre la parole » : c'est l'action principale de l'appli.
- Les **trois points** évoquent un message en train d'être écrit, et aussi les 3 étapes du suivi (Ouvert → En traitement → Résolu).

Il remplace l'ancien bouclier avec un « ! », trop proche de ce qu'utilisent la plupart des applis de sécurité.
Les 3 pistes étudiées sont dans [`pistes-icone.png`](pistes-icone.png) et [`pistes-icone-couleur.png`](pistes-icone-couleur.png).

## Couleurs

| Rôle | Couleur | Code |
|---|---|---|
| Symbole, boutons principaux | Orange sécurité | `#FF7A00` |
| Fond de l'icône, thème sombre | Bleu marine | `#0F2340` |

Une seule couleur à la fois pour le symbole : orange, noir ou blanc. Pas de dégradé, pas d'ombre.

## Fichiers

| Fichier | Usage |
|---|---|
| `safework-symbole-orange.svg` | Usage normal, sur fond sombre ou clair |
| `safework-symbole-noir.svg` / `safework-symbole-blanc.svg` | Impression une couleur, fond photo |
| `safework-icone-app.svg` / `rendus/safework-icone-app.png` (512 px) | Icône carrée : rapport, slides, présentation |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | Icône adaptative Android (dans le cercle sûr de 66 dp) |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | Icône à thème (Android 13+) |
| `app/src/main/res/drawable/ic_logo.xml` | En-tête des écrans, écran de connexion |
| `app/src/main/res/drawable/ic_signaler.xml` | Gros bouton « SIGNALER UN DANGER » |

**Tous ces fichiers sont générés** par [`generer_logo.py`](generer_logo.py) à partir d'une seule géométrie (triangle à 60° exacts, angles arrondis, 3 vrais trous). Pour modifier le logo, modifier le script puis le relancer :

```
python docs/identite/generer_logo.py
```

## Règles d'usage

- **Taille minimale :** 16 px à l'écran (à cette taille, les trois points disparaissent, mais le triangle-bulle reste reconnaissable).
- **Espace libre autour :** au moins la largeur d'un des trois points de chaque côté.
- **Ne pas :** déformer, tourner, mettre un contour, remplir les trois points d'une autre couleur, ou poser l'orange sur un fond orange.

## Vérifications faites

- Audit SVG (skill `logo-design`) : 100/100, une couleur, aucun texte ni image intégrée.
- Testé à 64, 32 et 16 px, en noir sur blanc et en orange sur bleu marine.
- Dans l'appli : icône de l'écran d'accueil du téléphone, écran de démarrage, en-tête de chaque écran, thème sombre et clair.

> Le nom « SafeWork » est déjà utilisé par d'autres organismes (voir [`../08_PROTECTION_ANTI_COPIE.md`](../08_PROTECTION_ANTI_COPIE.md)). Avant un dépôt de marque, faire une recherche d'antériorité.
