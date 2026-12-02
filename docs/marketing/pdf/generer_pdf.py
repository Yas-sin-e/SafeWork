"""Génère les 2 PDF de présentation de SafeWork :
  - SafeWork_carrousel_LinkedIn.pdf : 8 pages 1080 x 1350 (format « document » de LinkedIn, à faire défiler)
  - SafeWork_plaquette_A4.pdf       : 2 pages A4 à envoyer par e-mail ou à imprimer
Seulement des faits vérifiés (voir docs/marketing/KIT_MARKETING.md, section 4) et de vraies captures de l'appli.
Lancer depuis la racine du projet : python docs/marketing/pdf/generer_pdf.py   (reportlab requis)
"""
import os

from PIL import Image
from reportlab.lib.colors import Color
from reportlab.lib.pagesizes import A4
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen import canvas

ICI = os.path.dirname(os.path.abspath(__file__))
RACINE = os.path.abspath(os.path.join(ICI, "..", "..", ".."))
SOURCES = os.path.join(RACINE, "docs", "marketing", "visuels", "sources")
CAPTURES = os.path.join(RACINE, "docs", "captures", "guide")
LOGO = os.path.join(RACINE, "docs", "identite", "rendus", "safework-symbole-orange.png")

pdfmetrics.registerFont(TTFont("Texte", r"C:\Windows\Fonts\arial.ttf"))
pdfmetrics.registerFont(TTFont("Gras", r"C:\Windows\Fonts\arialbd.ttf"))


def rgb(r, g, b):
    return Color(r / 255, g / 255, b / 255)


NAVY, NAVY2, RAYURE = rgb(15, 35, 64), rgb(22, 48, 90), rgb(18, 41, 74)
ORANGE, BLANC, GRIS = rgb(255, 122, 0), rgb(255, 255, 255), rgb(169, 182, 204)
CADRE, BORD = rgb(8, 18, 34), rgb(60, 80, 115)

ECRANS = {
    "accueil": (os.path.join(SOURCES, "m_accueil.png"), 0.0),
    "signalement": (os.path.join(SOURCES, "m_signalement.png"), 0.0),
    "liste": (os.path.join(SOURCES, "m_liste.png"), 0.0),
    "ia": (os.path.join(CAPTURES, "ia_actions_incendie.jpg"), 0.115),   # capture plus ancienne : en-tête enlevé
    "tableau": (os.path.join(CAPTURES, "ia_resume_tableau_bord.jpg"), 0.0),
}


# ----------------------------------------------------------------------------------------------
# Outils de dessin (repère reportlab : origine en bas à gauche)
# ----------------------------------------------------------------------------------------------

def fond(c, l, h, rayures=True):
    c.setFillColor(NAVY)
    c.rect(0, 0, l, h, stroke=0, fill=1)
    if rayures:  # rayures diagonales discrètes, comme les marquages de sécurité (même motif que les visuels)
        c.saveState()
        c.setStrokeColor(RAYURE)
        c.setLineWidth(l * 0.026)
        pas = l * 0.083
        x = -h
        while x < l:
            c.line(x, 0, x + h, h)
            x += pas
        c.restoreState()


def logo(c, x, y, taille, avec_nom=True, taille_nom=None):
    c.drawImage(ImageReader(LOGO), x, y, taille, taille, mask="auto")
    if avec_nom:
        c.setFillColor(BLANC)
        c.setFont("Gras", taille_nom or taille * 0.5)
        c.drawString(x + taille * 1.02, y + taille * 0.3, "SafeWork")


def lignes(c, x, y, textes, police, taille, couleur, interligne=1.2):
    c.setFillColor(couleur)
    c.setFont(police, taille)
    for t in textes:
        c.drawString(x, y, t)
        y -= taille * interligne
    return y


def puces(c, x, y, textes, taille, couleur=BLANC, interligne=1.65):
    for t in textes:
        c.setFillColor(ORANGE)
        c.circle(x + taille * 0.35, y + taille * 0.33, taille * 0.3, stroke=0, fill=1)
        c.setFillColor(couleur)
        c.setFont("Gras", taille)
        c.drawString(x + taille * 1.2, y, t)
        y -= taille * interligne
    return y


def telephone(c, ecran, x, y, largeur):
    """Vraie capture de l'appli dans un cadre de téléphone (x, y = coin bas gauche du cadre)."""
    chemin, rogner = ECRANS[ecran]
    img = Image.open(chemin).convert("RGB")
    if rogner:
        img = img.crop((0, int(img.height * rogner), img.width, img.height))
    bord = largeur * 0.035
    l_ecran = largeur - 2 * bord
    h_ecran = l_ecran * img.height / img.width
    hauteur = h_ecran + 2 * bord
    rayon = largeur * 0.12
    c.saveState()
    c.setFillColor(Color(0, 0, 0, alpha=0.35))
    c.roundRect(x + largeur * 0.03, y - largeur * 0.04, largeur, hauteur, rayon, stroke=0, fill=1)
    c.setFillColor(CADRE)
    c.setStrokeColor(BORD)
    c.setLineWidth(largeur * 0.008)
    c.roundRect(x, y, largeur, hauteur, rayon, stroke=1, fill=1)
    p = c.beginPath()
    p.roundRect(x + bord, y + bord, l_ecran, h_ecran, rayon - bord)
    c.clipPath(p, stroke=0, fill=0)
    c.drawImage(ImageReader(img), x + bord, y + bord, l_ecran, h_ecran)
    c.restoreState()
    return hauteur


# ----------------------------------------------------------------------------------------------
# 1. Carrousel LinkedIn : 8 pages de 1080 x 1350
# ----------------------------------------------------------------------------------------------

L, H = 1080, 1350
TOTAL = 8


def entete(c, n):
    logo(c, 70, H - 140, 72, taille_nom=40)
    c.setFillColor(GRIS)
    c.setFont("Texte", 30)
    c.drawRightString(L - 70, H - 108, f"{n} / {TOTAL}")


def glissez(c):
    """En bas à gauche : à droite, il y a souvent une capture de l'appli."""
    c.setFillColor(ORANGE)
    c.setFont("Gras", 34)
    c.drawString(70, 60, "Glissez →")


def carrousel(chemin):
    c = canvas.Canvas(chemin, pagesize=(L, H))
    c.setTitle("SafeWork : un danger ? Signalé en 30 secondes")
    c.setAuthor("Yassine Aounallah et Yassine Laribi")
    c.setSubject("Application Android de signalement des dangers au travail")

    # 1. Couverture
    fond(c, L, H)
    c.drawImage(ImageReader(LOGO), (L - 300) / 2, H - 470, 300, 300, mask="auto")
    lignes(c, 90, H - 640, ["Un danger ?", "Signalé en", "30 secondes."], "Gras", 112, BLANC, 1.08)
    c.setFillColor(ORANGE)
    c.rect(90, H - 1010, 160, 12, stroke=0, fill=1)
    lignes(c, 90, H - 1080, ["SafeWork, l'application Android qui permet à chaque", "ouvrier de signaler un danger, et au responsable",
                             "sécurité de le suivre jusqu'à sa résolution."], "Texte", 38, GRIS, 1.35)
    glissez(c)
    c.showPage()

    # 2. Le problème
    fond(c, L, H)
    entete(c, 2)
    c.setFillColor(ORANGE)
    c.setFont("Gras", 260)
    c.drawString(80, H - 470, "764")
    lignes(c, 90, H - 560, ["décès par accident du travail", "en France en 2024."], "Gras", 64, BLANC, 1.15)
    lignes(c, 90, H - 730, ["Source : Assurance Maladie – Risques professionnels,", "rapport annuel 2024."], "Texte", 28, GRIS, 1.3)
    lignes(c, 90, H - 900, ["Et combien de dangers jamais signalés ?", ""], "Gras", 46, BLANC)
    lignes(c, 90, H - 980, ["À l'oral, sur papier ou sur WhatsApp : le responsable", "sécurité l'apprend trop tard, et rien n'est tracé."],
           "Texte", 38, GRIS, 1.35)
    glissez(c)
    c.showPage()

    # 3. La solution
    fond(c, L, H)
    entete(c, 3)
    lignes(c, 70, H - 270, ["3 gestes,", "30 secondes."], "Gras", 84, BLANC, 1.1)
    y = H - 520
    for i, (titre, detail) in enumerate([("Une photo", "du danger"), ("L'IA pré-remplit", "le type et la gravité"),
                                         ("Envoyer", "le responsable est prévenu")]):
        c.setFillColor(ORANGE)
        c.circle(110, y + 22, 40, stroke=0, fill=1)
        c.setFillColor(NAVY)
        c.setFont("Gras", 46)
        c.drawCentredString(110, y + 6, str(i + 1))
        lignes(c, 175, y + 18, [titre], "Gras", 40, BLANC)
        lignes(c, 175, y - 30, [detail], "Texte", 30, GRIS)
        y -= 175
    telephone(c, "accueil", 590, -260, 430)
    glissez(c)
    c.showPage()

    # 4. L'IA
    fond(c, L, H)
    entete(c, 4)
    lignes(c, 70, H - 270, ["L'IA propose.", "L'humain décide."], "Gras", 80, BLANC, 1.1)
    puces(c, 70, H - 500, ["Sur le téléphone, même sans réseau", "Type, gravité et actions proposés",
                           "Tout reste modifiable", "Apprend des corrections de l'équipe"], 34)
    c.setFillColor(NAVY2)
    c.roundRect(70, 110, 470, 260, 28, stroke=0, fill=1)
    lignes(c, 100, 310, ["Notre test sur", "16 vraies photos :"], "Texte", 32, GRIS, 1.25)
    lignes(c, 100, 175, ["15 / 16"], "Gras", 84, ORANGE)
    lignes(c, 100, 135, ["bien classées"], "Texte", 30, GRIS)
    telephone(c, "ia", 590, -180, 430)
    glissez(c)
    c.showPage()

    # 5. Le suivi
    fond(c, L, H)
    entete(c, 5)
    lignes(c, 70, H - 270, ["Du signalement", "à la preuve."], "Gras", 80, BLANC, 1.1)
    # mini barre d'étapes, comme dans l'appli
    xs = [110, 300, 490]
    c.setStrokeColor(ORANGE)
    c.setLineWidth(8)
    c.line(xs[0], H - 470, xs[2], H - 470)
    for x, nom in zip(xs, ["Ouvert", "En traitement", "Résolu"]):
        c.setFillColor(ORANGE)
        c.circle(x, H - 470, 20, stroke=0, fill=1)
        c.setFillColor(BLANC)
        c.setFont("Gras", 26)
        c.drawCentredString(x, H - 525, nom)
    puces(c, 70, H - 640, ["Action, responsable, échéance", "Photo de preuve obligatoire",
                           "Historique complet", "Notifié à chaque étape"], 34)
    telephone(c, "liste", 590, -330, 430)
    glissez(c)
    c.showPage()

    # 6. Le pilotage
    fond(c, L, H)
    entete(c, 6)
    lignes(c, 70, H - 270, ["Pilotez", "votre site."], "Gras", 84, BLANC, 1.1)
    puces(c, 70, H - 500, ["Incidents par zone et par gravité", "Temps moyen de résolution",
                           "Résumé automatique par l'IA", "Mis à jour en temps réel"], 34)
    lignes(c, 70, 200, ["Pour les responsables HSE,", "QHSE et les chefs de chantier."], "Texte", 32, GRIS, 1.35)
    telephone(c, "tableau", 590, -120, 430)
    glissez(c)
    c.showPage()

    # 7. Pensé pour le terrain
    fond(c, L, H)
    entete(c, 7)
    lignes(c, 70, H - 270, ["Pensé pour", "le terrain."], "Gras", 84, BLANC, 1.1)
    cartes = [("Sans réseau", "Envoi automatique au retour du réseau"),
              ("Un gros bouton", "Et une vibration quand c'est envoyé"),
              ("Très lisible", "Même avec une très grande police"),
              ("Données protégées", "Chaque entreprise ne voit que les siennes"),
              ("100 % en français", "Pensé pour les équipes francophones"),
              ("Gratuit", "Sans carte bancaire")]
    lc, hc, ex, ey = 455, 220, 40, 34
    for i, (titre, detail) in enumerate(cartes):
        x = 70 + (i % 2) * (lc + ex)
        y = H - 640 - (i // 2) * (hc + ey)
        c.setFillColor(NAVY2)
        c.roundRect(x, y, lc, hc, 26, stroke=0, fill=1)
        c.setFillColor(ORANGE)
        c.rect(x + 34, y + hc - 52, 54, 8, stroke=0, fill=1)
        lignes(c, x + 34, y + hc - 105, [titre], "Gras", 38, BLANC)
        # détail sur 2 lignes si besoin
        mots, l1, l2 = detail.split(), "", ""
        for m in mots:
            if c.stringWidth((l1 + " " + m).strip(), "Texte", 27) < lc - 68 and not l2:
                l1 = (l1 + " " + m).strip()
            else:
                l2 = (l2 + " " + m).strip()
        lignes(c, x + 34, y + hc - 150, [l1, l2], "Texte", 27, GRIS, 1.3)
    glissez(c)
    c.showPage()

    # 8. Appel à l'action
    fond(c, L, H)
    entete(c, 8)
    lignes(c, 70, H - 300, ["On cherche", "2 entreprises", "pilotes."], "Gras", 100, BLANC, 1.08)
    lignes(c, 70, H - 690, ["Responsable HSE, chef de chantier, gérant de PME :", "testez SafeWork avec votre équipe pendant",
                            "2 semaines, gratuitement."], "Texte", 38, GRIS, 1.35)
    c.setFillColor(ORANGE)
    c.roundRect(70, H - 1000, 700, 110, 55, stroke=0, fill=1)
    c.setFillColor(NAVY)
    c.setFont("Gras", 42)
    c.drawCentredString(420, H - 958, "Écrivez-nous en message privé")
    lignes(c, 70, 230, ["Projet de Yassine Aounallah et Yassine Laribi"], "Gras", 30, BLANC)
    lignes(c, 70, 150, ["SafeWork aide à signaler les dangers. Il ne remplace pas les secours :",
                        "en cas de danger grave et immédiat, appelez le 112."], "Texte", 24, GRIS, 1.35)
    c.showPage()
    c.save()


# ----------------------------------------------------------------------------------------------
# 2. Plaquette A4 (2 pages, texte sélectionnable)
# ----------------------------------------------------------------------------------------------

def paragraphe(c, x, y, texte, police, taille, couleur, largeur, interligne=1.35):
    """Écrit un texte en le coupant aux mots pour tenir dans la largeur ; renvoie le y suivant."""
    c.setFillColor(couleur)
    c.setFont(police, taille)
    ligne = ""
    for mot in texte.split():
        essai = (ligne + " " + mot).strip()
        if c.stringWidth(essai, police, taille) <= largeur:
            ligne = essai
        else:
            c.drawString(x, y, ligne)
            y -= taille * interligne
            ligne = mot
    if ligne:
        c.drawString(x, y, ligne)
        y -= taille * interligne
    return y


def plaquette(chemin):
    l, h = A4
    c = canvas.Canvas(chemin, pagesize=A4)
    c.setTitle("SafeWork : présentation")
    c.setAuthor("Yassine Aounallah et Yassine Laribi")
    m = 44
    texte_fonce, gris_fonce = rgb(15, 35, 64), rgb(80, 95, 120)

    # --- Page 1 ---
    c.setFillColor(rgb(245, 247, 251))
    c.rect(0, 0, l, h, stroke=0, fill=1)
    c.saveState()
    p = c.beginPath()
    p.rect(0, h - 300, l, 300)
    c.clipPath(p, stroke=0, fill=0)
    fond(c, l, h)
    c.restoreState()
    logo(c, m, h - 86, 40, taille_nom=22)
    lignes(c, m, h - 150, ["Un danger ?", "Signalé en 30 secondes."], "Gras", 32, BLANC, 1.15)
    colonne = 310   # largeur du texte à gauche ; à droite, une vraie capture de l'appli
    paragraphe(c, m, h - 225, "SafeWork permet à chaque ouvrier de signaler un danger avec une photo, et au responsable "
               "sécurité de le suivre jusqu'à sa résolution, avec l'aide de l'IA.", "Texte", 12, GRIS, colonne)
    telephone(c, "accueil", l - m - 165, 245, 165)

    y = h - 345
    lignes(c, m, y, ["Le problème"], "Gras", 16, texte_fonce)
    y = paragraphe(c, m, y - 20, "En France, 764 personnes sont mortes d'un accident du travail en 2024 (Assurance Maladie). "
                   "Avant un accident, il y a souvent des dangers visibles et des presque-accidents que personne ne signale : "
                   "à l'oral, sur papier ou sur WhatsApp, le responsable l'apprend trop tard et rien n'est tracé.",
                   "Texte", 11, gris_fonce, colonne)

    y -= 14
    lignes(c, m, y, ["Comment ça marche"], "Gras", 16, texte_fonce)
    y -= 26
    for i, t in enumerate(["L'ouvrier prend une photo du danger.",
                           "L'IA propose le type, la gravité et une description (modifiables).",
                           "Le responsable est prévenu tout de suite et assigne une action avec une échéance.",
                           "L'incident est clos avec une photo de preuve ; tout reste dans l'historique."]):
        c.setFillColor(ORANGE)
        c.circle(m + 9, y + 4, 9, stroke=0, fill=1)
        c.setFillColor(BLANC)
        c.setFont("Gras", 11)
        c.drawCentredString(m + 9, y, str(i + 1))
        y = paragraphe(c, m + 26, y, t, "Texte", 11, gris_fonce, colonne - 26) - 6

    # Bande de 4 chiffres vérifiés
    chiffres = [("30 s", "pour signaler un danger"), ("15 / 16", "photos réelles bien classées par l'IA (notre test)"),
                ("42 tests", "vérifient les règles de sécurité des données"), ("0 €", "gratuit, sans carte bancaire")]
    ecart = 12
    lc = (l - 2 * m - 3 * ecart) / 4
    for k, (gros, petit) in enumerate(chiffres):
        x = m + k * (lc + ecart)
        c.setFillColor(NAVY)
        c.roundRect(x, 60, lc, 150, 12, stroke=0, fill=1)
        lignes(c, x + 14, 60 + 150 - 46, [gros], "Gras", 26, ORANGE)
        paragraphe(c, x + 14, 60 + 150 - 76, petit, "Texte", 10, GRIS, lc - 28)
    c.showPage()

    # --- Page 2 ---
    c.setFillColor(rgb(245, 247, 251))
    c.rect(0, 0, l, h, stroke=0, fill=1)
    logo(c, m, h - 70, 30, avec_nom=False)
    lignes(c, m + 40, h - 60, ["Ce qui rend SafeWork différent"], "Gras", 20, texte_fonce)
    blocs = [
        ("IA qui aide, humain qui décide", "ML Kit reconnaît les objets sur le téléphone, même sans réseau ; Gemini propose le type, "
         "la gravité et des actions correctives. Tout reste modifiable, et l'IA réutilise les corrections de l'équipe. "
         "Sur notre test avec 16 vraies photos de dangers, le bon type a été proposé 15 fois."),
        ("Suivi complet", "Ouvert → En traitement → Résolu, action corrective avec responsable et échéance, photo de preuve "
         "obligatoire pour clôturer, historique daté, notification à chaque étape."),
        ("Tableau de bord", "Incidents par zone et par gravité, temps moyen de résolution, évolution dans le temps, résumé "
         "automatique (seulement des chiffres, aucune donnée personnelle envoyée à l'IA)."),
        ("Pensé pour le terrain", "Fonctionne sans réseau, gros bouton orange, vibration de confirmation, lisible même avec une "
         "très grande police, thème sombre et clair, 100 % en français."),
        ("Données protégées", "Chaque entreprise ne voit que ses propres données : règles de sécurité vérifiées par 42 tests "
         "automatiques. Les secrets restent sur le serveur, jamais dans l'application."),
    ]
    y = h - 110
    for titre, texte in blocs:
        c.setFillColor(ORANGE)
        c.rect(m, y - 2, 4, 16, stroke=0, fill=1)
        lignes(c, m + 14, y, [titre], "Gras", 13, texte_fonce)
        y = paragraphe(c, m + 14, y - 18, texte, "Texte", 10.5, gris_fonce, l - 2 * m - 14) - 12

    # Pour qui
    y -= 6
    lignes(c, m, y, ["Pour qui ?"], "Gras", 16, texte_fonce)
    y = paragraphe(c, m, y - 20, "PME industrielles, BTP et chantiers, logistique et entrepôts, agroalimentaire, maintenance : "
                   "toutes les équipes où un danger repéré sur le terrain doit remonter vite jusqu'au responsable sécurité.",
                   "Texte", 11, gris_fonce, l - 2 * m)

    # Démarrer en 3 étapes (le vrai parcours de l'appli : entreprise, code d'invitation, signalements)
    y -= 12
    lignes(c, m, y, ["Démarrer en 3 étapes"], "Gras", 16, texte_fonce)
    y -= 22
    etapes = [("1", "Le gérant crée l'entreprise", "et ses zones (atelier, quai, chantier…)."),
              ("2", "Il partage un code d'invitation", "qui donne à chacun son rôle : ouvrier ou responsable."),
              ("3", "L'équipe installe l'appli", "et signale les dangers dès le premier jour.")]
    lc = (l - 2 * m - 2 * 12) / 3
    for k, (n, titre, detail) in enumerate(etapes):
        x = m + k * (lc + 12)
        c.setFillColor(BLANC)
        c.setStrokeColor(rgb(220, 226, 236))
        c.roundRect(x, y - 92, lc, 100, 10, stroke=1, fill=1)
        c.setFillColor(ORANGE)
        c.circle(x + 22, y - 12, 11, stroke=0, fill=1)
        c.setFillColor(BLANC)
        c.setFont("Gras", 12)
        c.drawCentredString(x + 22, y - 16, n)
        yy = paragraphe(c, x + 40, y - 16, titre, "Gras", 11, texte_fonce, lc - 52)
        paragraphe(c, x + 14, yy - 6, detail, "Texte", 10, gris_fonce, lc - 28)

    # Encadré pilote
    hb = 150
    c.setFillColor(NAVY)
    c.roundRect(m, 60, l - 2 * m, hb, 14, stroke=0, fill=1)
    lignes(c, m + 24, 60 + hb - 38, ["On cherche 2 entreprises pilotes"], "Gras", 18, BLANC)
    paragraphe(c, m + 24, 60 + hb - 64, "Testez SafeWork gratuitement avec votre équipe pendant 2 semaines. Nous mesurons avec "
               "vous le nombre de signalements et le temps de résolution, avant et après.", "Texte", 11, GRIS, l - 2 * m - 48)
    c.setFillColor(ORANGE)
    c.setFont("Gras", 12)
    c.drawString(m + 24, 60 + 22, "Contact : message privé sur LinkedIn · Yassine Aounallah et Yassine Laribi")
    c.setFillColor(gris_fonce)
    c.setFont("Texte", 8.5)
    c.drawString(m, 36, "SafeWork aide à signaler les dangers ; il ne remplace pas les secours. En cas de danger grave et immédiat : 112.")
    c.showPage()
    c.save()


if __name__ == "__main__":
    carrousel(os.path.join(ICI, "SafeWork_carrousel_LinkedIn.pdf"))
    plaquette(os.path.join(ICI, "SafeWork_plaquette_A4.pdf"))
    print("ok : 2 PDF dans", ICI)
