"""Génère les visuels marketing SafeWork (posts 1080x1080 et story 1080x1920) à partir de vraies captures."""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

# Lancer depuis la racine du projet : python docs/marketing/visuels/generer_visuels.py (Pillow requis)
OUT = os.path.dirname(os.path.abspath(__file__))
S = os.path.join(OUT, "sources")                          # captures de l'appli (données de test fictives)
P = os.path.abspath(os.path.join(OUT, "..", "..", ".."))  # racine du projet

NAVY, NAVY2, ORANGE, BLANC, GRIS = (15, 35, 64), (22, 48, 90), (255, 122, 0), (255, 255, 255), (169, 182, 204)
F = r"C:\Windows\Fonts"
def police(taille, gras=True):
    return ImageFont.truetype(os.path.join(F, "arialbd.ttf" if gras else "arial.ttf"), taille)

# Logo : découpé dans une vraie capture de l'appli (bouclier + « SafeWork »)
accueil = Image.open(os.path.join(S, "m_accueil.png")).convert("RGB")
LOGO = accueil.crop((48, 150, 400, 265)).convert("RGBA")
_bg = LOGO.getpixel((2, 2))
LOGO.putdata([(r, g, b, 0) if abs(r - _bg[0]) + abs(g - _bg[1]) + abs(b - _bg[2]) < 40 else (r, g, b, 255)
              for (r, g, b, a) in LOGO.getdata()])

def telephone(capture, hauteur, rogner_haut=0.0):
    """Capture dans un cadre de téléphone arrondi avec ombre (rogner_haut : part du haut de l'écran à enlever)."""
    img = Image.open(capture).convert("RGB")
    if rogner_haut:
        img = img.crop((0, int(img.height * rogner_haut), img.width, img.height))
    l = int(img.width * hauteur / img.height)
    img = img.resize((l, hauteur), Image.LANCZOS)
    bord, r = 14, 48
    cadre = Image.new("RGBA", (l + 2 * bord, hauteur + 2 * bord), (0, 0, 0, 0))
    d = ImageDraw.Draw(cadre)
    d.rounded_rectangle((0, 0, cadre.width - 1, cadre.height - 1), r + bord, fill=(8, 18, 34, 255),
                        outline=(60, 80, 115, 255), width=3)
    masque = Image.new("L", img.size, 0)
    ImageDraw.Draw(masque).rounded_rectangle((0, 0, l - 1, hauteur - 1), r, fill=255)
    cadre.paste(img, (bord, bord), masque)
    ombre = Image.new("RGBA", (cadre.width + 80, cadre.height + 80), (0, 0, 0, 0))
    ImageDraw.Draw(ombre).rounded_rectangle((40, 50, cadre.width + 40, cadre.height + 50), r + bord, fill=(0, 0, 0, 140))
    ombre = ombre.filter(ImageFilter.GaussianBlur(22))
    ombre.alpha_composite(cadre, (40, 40))
    return ombre

def texte_lignes(d, xy, lignes, pol, couleur, interligne=1.18):
    x, y = xy
    for ligne in lignes:
        d.text((x, y), ligne, font=pol, fill=couleur)
        y += int(pol.size * interligne)
    return y

def fond(l, h):
    img = Image.new("RGB", (l, h), NAVY)
    d = ImageDraw.Draw(img)
    # bande diagonale discrète, rappel des marquages de sécurité
    for i in range(-h, l, 90):
        d.line((i, h, i + h, 0), fill=(18, 41, 74), width=28)
    return img

def post(nom, accroche, sous_titre, puces, capture, badge=None, rogner_haut=0.0):
    img = fond(1080, 1080)
    d = ImageDraw.Draw(img)
    l = LOGO.resize((264, 86)); img.paste(l, (60, 52), l)
    y = texte_lignes(d, (60, 180), accroche, police(64), BLANC, 1.12)
    d.rectangle((60, y + 14, 180, y + 22), fill=ORANGE)
    y = texte_lignes(d, (60, y + 50), sous_titre, police(31, False), GRIS, 1.3)
    y += 24
    for p in puces:
        d.ellipse((62, y + 9, 84, y + 31), fill=ORANGE)
        y = texte_lignes(d, (102, y), [p], police(30), BLANC, 1.55)
    tel = telephone(capture, 880, rogner_haut)
    img.paste(tel, (1080 - tel.width + 30, 1080 - tel.height + 230), tel)
    if badge:
        bp = police(30)
        lb = d.textlength(badge, font=bp) + 56
        d.rounded_rectangle((60, 980, 60 + lb, 1040), 30, fill=ORANGE)
        d.text((88, 993), badge, font=bp, fill=NAVY)
    img.save(os.path.join(OUT, nom), quality=92)
    print("ok", nom)

post("01_signaler_en_30_secondes.png",
     ["Un danger ?", "Signalé en", "30 secondes."],
     ["Photo, position et gravité :", "le responsable sécurité est", "prévenu tout de suite."],
     ["Un seul gros bouton", "Marche sans réseau", "100 % en français"],
     os.path.join(S, "m_accueil.png"), "Gratuit")

post("02_ia_propose_humain_decide.png",
     ["L'IA propose.", "L'humain", "décide."],
     ["L'IA lit la photo et suggère", "le type, la gravité et des", "actions correctives."],
     ["Suggestions modifiables", "Apprend des corrections", "de l'équipe"],
     os.path.join(P, "docs", "captures", "guide", "ia_actions_incendie.jpg"), "Suggestion à vérifier",
     rogner_haut=0.115)  # capture plus ancienne : on enlève son en-tête (ancien logo)

post("03_du_signalement_a_la_preuve.png",
     ["Du signalement", "à la preuve", "de résolution."],
     ["Chaque incident est suivi :", "Ouvert → En traitement →", "Résolu, avec photo de preuve."],
     ["Action, responsable, échéance", "Historique complet", "Notifications en temps réel"],
     os.path.join(S, "m_liste.png"), "Traçabilité totale")

post("04_pilotez_la_securite.png",
     ["Pilotez la", "sécurité de", "votre site."],
     ["Tableau de bord par zone et", "par gravité, temps moyen de", "résolution, résumé par l'IA."],
     ["Zones à risque en un coup d'œil", "Données isolées par entreprise", "Règles de sécurité testées"],
     os.path.join(P, "docs", "captures", "guide", "ia_resume_tableau_bord.jpg"), "Pour les responsables HSE")

# Story verticale (Instagram / WhatsApp / TikTok)
img = fond(1080, 1920)
d = ImageDraw.Draw(img)
l = LOGO.resize((352, 115)); img.paste(l, (364, 90), l)
y = 270
for ligne in ["Chaque presque-accident", "signalé, c'est un accident", "que l'on peut éviter."]:
    w = d.textlength(ligne, font=police(62))
    d.text(((1080 - w) / 2, y), ligne, font=police(62), fill=BLANC)
    y += 76
tel = telephone(os.path.join(S, "m_accueil.png"), 1080)
img.paste(tel, ((1080 - tel.width) // 2, 560), tel)
d.rounded_rectangle((140, 1720, 940, 1830), 55, fill=ORANGE)
cta = "Essayez SafeWork gratuitement"
w = d.textlength(cta, font=police(44))
d.text(((1080 - w) / 2, 1748), cta, font=police(44), fill=NAVY)
img.save(os.path.join(OUT, "05_story_verticale.png"), quality=92)
print("ok story")
