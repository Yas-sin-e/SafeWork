"""Logo SafeWork « Parole » : un triangle de danger en forme de bulle de discussion, avec « … » dedans.
Idée : chaque ouvrier peut dire le danger.

Ce script calcule la forme une seule fois (contour arrondi exact, vrais trous pour les 3 points)
puis écrit les fichiers SVG (docs/identite/) et les icônes Android (res/drawable/).
Lancer depuis la racine du projet : python docs/identite/generer_logo.py
"""
import math
import os

ICI = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath(os.path.join(ICI, "..", "..", "app", "src", "main", "res", "drawable"))

ORANGE, NAVY = "#FF7A00", "#0F2340"

# --- Géométrie de base (canevas 256) : triangle équilatéral (60° exacts) + queue de bulle ---
POLYGONE = [(128, 38), (216.9, 192), (124, 192), (78.4, 228), (88, 192), (39.1, 192)]
RAYON = 10            # arrondi des angles (= trait de 20 à jointure ronde)
POINTS = [(92, 156), (128, 156), (164, 156)]
RAYON_POINT = 14
DECALAGE_Y = -7       # centrage optique : la forme remonte un peu


def contour_arrondi(poly, r):
    """Agrandit le polygone de r : arc aux angles saillants, angle vif aux angles rentrants (comme un trait à jointure ronde)."""
    n = len(poly)
    aire = sum(poly[i][0] * poly[(i + 1) % n][1] - poly[(i + 1) % n][0] * poly[i][1] for i in range(n))
    sens = 1 if aire > 0 else -1          # sens du parcours (y vers le bas)

    def normale(a, b):                     # normale extérieure du côté a→b
        dx, dy = b[0] - a[0], b[1] - a[1]
        l = math.hypot(dx, dy)
        return (sens * dy / l, -sens * dx / l)

    segs = []
    for i in range(n):
        a, b = poly[i], poly[(i + 1) % n]
        nx, ny = normale(a, b)
        segs.append(((a[0] + nx * r, a[1] + ny * r), (b[0] + nx * r, b[1] + ny * r), (nx, ny)))

    cmds = []
    for i in range(n):
        prec, cour = segs[i - 1], segs[i]
        v = poly[i]
        cross = (prec[1][0] - prec[0][0]) * (cour[1][1] - cour[0][1]) - (prec[1][1] - prec[0][1]) * (cour[1][0] - cour[0][0])
        saillant = (cross * sens) > 0
        if saillant:
            depart, arrivee = prec[1], cour[0]
            cmds.append(("L", depart))
            cmds.append(("A", arrivee, 1 if sens > 0 else 0))
        else:
            # intersection des deux côtés décalés
            (x1, y1), (x2, y2) = prec[0], prec[1]
            (x3, y3), (x4, y4) = cour[0], cour[1]
            d = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4)
            t = ((x1 - x3) * (y3 - y4) - (y1 - y3) * (x3 - x4)) / d
            cmds.append(("L", (x1 + t * (x2 - x1), y1 + t * (y2 - y1))))
    return cmds


def chemin(echelle=1.0, dx=0.0, dy=0.0):
    """Chemin SVG / VectorDrawable : contour + 3 trous (à remplir en evenOdd)."""
    f = lambda p: (round((p[0]) * echelle + dx, 2), round((p[1] + DECALAGE_Y) * echelle + dy, 2))
    cmds = contour_arrondi(POLYGONE, RAYON)
    morceaux = []
    for k, c in enumerate(cmds):
        x, y = f(c[1])
        if c[0] == "L":
            morceaux.append(("M" if k == 0 else "L") + f"{x},{y}")
        else:
            rr = round(RAYON * echelle, 2)
            morceaux.append(f"A{rr},{rr} 0 0,{c[2]} {x},{y}")
    morceaux.append("Z")
    rp = round(RAYON_POINT * echelle, 2)
    for p in POINTS:
        cx, cy = f(p)
        morceaux.append(f"M{round(cx - rp, 2)},{cy} A{rp},{rp} 0 1,0 {round(cx + rp, 2)},{cy} A{rp},{rp} 0 1,0 {round(cx - rp, 2)},{cy} Z")
    return " ".join(morceaux)


def boite():
    xs, ys = [p[0] for p in POLYGONE], [p[1] + DECALAGE_Y for p in POLYGONE]
    return min(xs) - RAYON, min(ys) - RAYON, max(xs) + RAYON, max(ys) + RAYON


def svg(fichier, couleur, fond=None, titre="SafeWork"):
    rect = f'<rect width="256" height="256" rx="56" fill="{fond}"/>' if fond else ""
    contenu = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256" width="256" height="256" role="img" '
               f'aria-labelledby="t"><title id="t">{titre}</title>{rect}'
               f'<path fill="{couleur}" fill-rule="evenodd" d="{chemin()}"/></svg>\n')
    open(os.path.join(ICI, fichier), "w", encoding="utf-8").write(contenu)


def vecteur(fichier, commentaire, taille_dp, viewport, d, couleur):
    largeur, hauteur = viewport
    contenu = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- {commentaire}
     Généré par docs/identite/generer_logo.py : ne pas modifier à la main. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{taille_dp[0]}dp" android:height="{taille_dp[1]}dp"
    android:viewportWidth="{largeur}" android:viewportHeight="{hauteur}">
    <path android:fillColor="{couleur}" android:fillType="evenOdd"
        android:pathData="{d}" />
</vector>
'''
    open(os.path.join(RES, fichier), "w", encoding="utf-8", newline="\n").write(contenu)


if __name__ == "__main__":
    # 1. Masters SVG
    svg("safework-symbole-orange.svg", ORANGE, titre="SafeWork, symbole")
    svg("safework-symbole-noir.svg", "#000000", titre="SafeWork, symbole noir")
    svg("safework-symbole-blanc.svg", "#FFFFFF", titre="SafeWork, symbole blanc")
    svg("safework-icone-app.svg", ORANGE, fond=NAVY, titre="SafeWork, icône d'application")

    x0, y0, x1, y1 = boite()
    l, h = x1 - x0, y1 - y0

    # 2. Icône adaptative (108 dp, la forme reste dans le cercle sûr de 66 dp de diamètre)
    centre = 128
    rayon_max = max(math.hypot(px - centre, (py + DECALAGE_Y) - centre) for px, py in POLYGONE) + RAYON
    echelle = 31.0 / rayon_max                    # marge : 31 dp sur 33
    d_icone = chemin(echelle, 54 - centre * echelle, 54 - centre * echelle)
    vecteur("ic_launcher_foreground.xml", "Icône SafeWork « Parole » : triangle de danger qui parle, dans la zone sûre de l'icône adaptative.",
            (108, 108), (108, 108), d_icone, ORANGE)
    vecteur("ic_launcher_monochrome.xml", "Icône monochrome (Android 13+ : le système la colore avec le thème de l'utilisateur).",
            (108, 108), (108, 108), d_icone, "#FFFFFFFF")

    # 3. Logo des écrans (recadré sur la forme) et icône du bouton « SIGNALER UN DANGER »
    d_logo = chemin(1.0, -x0, -y0)
    vecteur("ic_logo.xml", "Logo SafeWork « Parole » recadré : en-tête des écrans et écran de connexion.",
            (32, round(32 * h / l, 1)), (round(l, 2), round(h, 2)), d_logo, ORANGE)
    vecteur("ic_signaler.xml", "Icône du gros bouton « SIGNALER UN DANGER » : le symbole SafeWork (teinté par le bouton).",
            (24, round(24 * h / l, 1)), (round(l, 2), round(h, 2)), d_logo, "#FF000000")
    print(f"ok : boîte {l:.1f} x {h:.1f}, échelle icône {echelle:.3f}")
