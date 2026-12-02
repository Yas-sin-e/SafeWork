/**
 * Cloudflare Worker SafeWork — notifications push SANS Cloud Functions (plan gratuit, sans carte).
 *
 * POST /notifier   { type, entrepriseId, incidentId }   +   Authorization: Bearer <jeton Firebase>
 *  1. vérifie le jeton Firebase de l'appelant (clés publiques Google) ;
 *  2. limite à 30 appels par minute et par utilisateur ;
 *  3. vérifie dans Firestore (API REST) que l'appelant est membre actif de l'entreprise ;
 *  4. trouve les destinataires : responsables (nouvel incident), auteur (changement de statut),
 *     personne assignée (action corrective) ;
 *  5. envoie la notification avec FCM HTTP v1 et supprime les jetons d'appareils invalides.
 * La clé du compte de service est un SECRET du Worker (wrangler secret put), jamais dans Git ni l'APK.
 */

export interface Env {
  FIREBASE_PROJECT_ID: string;
  /** JSON complet du compte de service Firebase (secret). */
  FIREBASE_SERVICE_ACCOUNT: string;
  /** Stockage clé-valeur gratuit : jeton OAuth en cache + compteur anti-abus. */
  CACHE: KVNamespace;
}

import { demandeValide, type Demande } from "./validation";

export default {
  async fetch(requete: Request, env: Env): Promise<Response> {
    const url = new URL(requete.url);
    if (requete.method !== "POST" || url.pathname !== "/notifier") {
      return json({ erreur: "Introuvable" }, 404);
    }
    try {
      // 1. Qui appelle ?
      const jeton = (requete.headers.get("Authorization") || "").replace("Bearer ", "");
      const uid = await verifierJetonFirebase(jeton, env.FIREBASE_PROJECT_ID);
      if (!uid) return json({ erreur: "Jeton invalide" }, 401);

      // 2. Anti-abus : 30 appels / minute / utilisateur
      if (!(await sousLaLimite(env, uid))) return json({ erreur: "Trop de demandes" }, 429);

      let demande: Partial<Demande> | null = null;
      try { demande = (await requete.json()) as Partial<Demande>; } catch { /* corps illisible */ }
      if (!demandeValide(demande)) {
        return json({ erreur: "Paramètres invalides" }, 400);
      }

      const acces = await jetonGoogle(env);
      const fs = new Firestore(env.FIREBASE_PROJECT_ID, acces);

      // 3. L'appelant est-il membre actif de cette entreprise ?
      const appelant = await fs.lire(`utilisateurs/${uid}`);
      if (!appelant || appelant.entrepriseId !== demande.entrepriseId || appelant.actif !== true) {
        return json({ erreur: "Accès refusé" }, 403);
      }

      // 4. Destinataires et message
      const incident = await fs.lire(`entreprises/${demande.entrepriseId}/incidents/${demande.incidentId}`);
      if (!incident) return json({ erreur: "Incident introuvable" }, 404);
      const { destinataires, titre, message } = await choisirDestinataires(fs, demande, incident);

      // 5. Envoi à chaque appareil de chaque destinataire (sauf l'appelant lui-même)
      let envoyes = 0;
      for (const dest of destinataires.filter((d) => d !== uid)) {
        for (const jetonAppareil of await fs.listerIds(`utilisateurs/${dest}/tokens`)) {
          const ok = await envoyerFcm(env.FIREBASE_PROJECT_ID, acces, jetonAppareil, titre, message, {
            incidentId: demande.incidentId,
            gravite: String(incident.gravite || ""),
          });
          if (ok === "invalide") await fs.supprimer(`utilisateurs/${dest}/tokens/${jetonAppareil}`);
          if (ok === "ok") envoyes++;
        }
      }
      return json({ envoyes });
    } catch (e) {
      // Le détail reste dans les journaux du Worker, jamais dans la réponse
      console.error("notifier", e);
      return json({ erreur: "Erreur interne" }, 500);
    }
  },
};

// =====================================================================================
// Destinataires
// =====================================================================================

async function choisirDestinataires(fs: Firestore, d: Demande, incident: Record<string, unknown>) {
  if (d.type === "NOUVEL_INCIDENT") {
    const responsables = await fs.requeteResponsables(d.entrepriseId);
    const critique = incident.gravite === "CRITIQUE";
    return {
      destinataires: responsables,
      titre: critique ? "⚠️ Incident CRITIQUE signalé" : "Nouvel incident signalé",
      message: `Un danger a été signalé (${incident.zoneNom || "zone inconnue"}).`,
    };
  }
  if (d.type === "ACTION_ASSIGNEE") {
    const action = await fs.lire(`entreprises/${d.entrepriseId}/incidents/${d.incidentId}/actions/principale`);
    return {
      destinataires: action?.assigneA ? [String(action.assigneA)] : [],
      titre: "Action corrective assignée",
      message: `Une action vous a été assignée (${incident.zoneNom || ""}).`,
    };
  }
  // CHANGEMENT_STATUT : on prévient l'ouvrier qui a signalé
  const libelles: Record<string, string> = { OUVERT: "Ouvert", EN_TRAITEMENT: "En traitement", CLOS: "Résolu" };
  return {
    destinataires: incident.auteurId ? [String(incident.auteurId)] : [],
    titre: "Votre signalement a avancé",
    message: `Statut : « ${libelles[String(incident.statut)] || incident.statut} ».`,
  };
}

// =====================================================================================
// Vérification du jeton Firebase (RS256, clés publiques de Google)
// =====================================================================================

const URL_CLES = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

async function verifierJetonFirebase(jeton: string, projet: string): Promise<string | null> {
  const morceaux = jeton.split(".");
  if (morceaux.length !== 3) return null;
  // Jeton mal formé (base64 ou JSON illisible) = jeton invalide, pas une erreur serveur
  let entete: { alg?: string; kid?: string };
  let contenu: { aud?: string; iss?: string; exp?: number; sub?: string };
  try {
    entete = JSON.parse(texteBase64Url(morceaux[0]));
    contenu = JSON.parse(texteBase64Url(morceaux[1]));
  } catch {
    return null;
  }
  const maintenant = Math.floor(Date.now() / 1000);
  if (entete.alg !== "RS256" || contenu.aud !== projet
      || contenu.iss !== `https://securetoken.google.com/${projet}`
      || !contenu.exp || contenu.exp < maintenant || !contenu.sub) return null;

  const cles = (await (await fetch(URL_CLES, { cf: { cacheTtl: 3600 } } as RequestInit)).json()) as { keys: JsonWebKey[] };
  const jwk = cles.keys.find((k) => (k as { kid?: string }).kid === entete.kid);
  if (!jwk) return null;
  const cle = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  const valide = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cle, octetsBase64Url(morceaux[2]),
    new TextEncoder().encode(`${morceaux[0]}.${morceaux[1]}`));
  return valide ? String(contenu.sub) : null;
}

// =====================================================================================
// Jeton OAuth du compte de service (mis en cache 50 min dans KV)
// =====================================================================================

async function jetonGoogle(env: Env): Promise<string> {
  const enCache = await env.CACHE.get("jeton_google");
  if (enCache) return enCache;

  const compte = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT) as { client_email: string; private_key: string };
  const maintenant = Math.floor(Date.now() / 1000);
  const entete = base64UrlTexte(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const contenu = base64UrlTexte(JSON.stringify({
    iss: compte.client_email,
    scope: "https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: maintenant,
    exp: maintenant + 3600,
  }));
  const pem = compte.private_key.replace(/-----[^-]+-----/g, "").replace(/\s/g, "");
  const cle = await crypto.subtle.importKey("pkcs8", octetsBase64(pem),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", cle, new TextEncoder().encode(`${entete}.${contenu}`));
  const assertion = `${entete}.${contenu}.${base64UrlOctets(new Uint8Array(signature))}`;

  const reponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${assertion}`,
  });
  const donnees = (await reponse.json()) as { access_token?: string };
  if (!reponse.ok || !donnees.access_token) throw new Error(`jeton Google refusé (${reponse.status})`);
  await env.CACHE.put("jeton_google", donnees.access_token, { expirationTtl: 3000 });
  return donnees.access_token;
}

async function sousLaLimite(env: Env, uid: string): Promise<boolean> {
  const cle = `limite_${uid}_${Math.floor(Date.now() / 60000)}`;
  const n = Number((await env.CACHE.get(cle)) || "0");
  if (n >= 30) return false;
  await env.CACHE.put(cle, String(n + 1), { expirationTtl: 120 });
  return true;
}

// =====================================================================================
// Firestore (API REST) et FCM HTTP v1
// =====================================================================================

class Firestore {
  private base: string;
  constructor(projet: string, private acces: string) {
    this.base = `https://firestore.googleapis.com/v1/projects/${projet}/databases/(default)/documents`;
  }

  private entetes() { return { Authorization: `Bearer ${this.acces}`, "Content-Type": "application/json" }; }

  /** Lit un document et renvoie ses champs simplifiés (null s'il n'existe pas). */
  async lire(chemin: string): Promise<Record<string, unknown> | null> {
    const r = await fetch(`${this.base}/${chemin}`, { headers: this.entetes() });
    if (!r.ok) return null;
    return simplifier(((await r.json()) as { fields?: Record<string, unknown> }).fields || {});
  }

  /** Identifiants des documents d'une collection (ici : les jetons d'appareils). */
  async listerIds(chemin: string): Promise<string[]> {
    const r = await fetch(`${this.base}/${chemin}?pageSize=20&mask.fieldPaths=plateforme`, { headers: this.entetes() });
    if (!r.ok) return [];
    const docs = ((await r.json()) as { documents?: { name: string }[] }).documents || [];
    return docs.map((d) => d.name.split("/").pop() as string);
  }

  async supprimer(chemin: string): Promise<void> {
    await fetch(`${this.base}/${chemin}`, { method: "DELETE", headers: this.entetes() });
  }

  /** uid des responsables et admins actifs de l'entreprise. */
  async requeteResponsables(entrepriseId: string): Promise<string[]> {
    const r = await fetch(`${this.base}:runQuery`, {
      method: "POST",
      headers: this.entetes(),
      body: JSON.stringify({
        structuredQuery: {
          from: [{ collectionId: "utilisateurs" }],
          where: { fieldFilter: { field: { fieldPath: "entrepriseId" }, op: "EQUAL", value: { stringValue: entrepriseId } } },
          limit: 100,
        },
      }),
    });
    const lignes = (await r.json()) as { document?: { name: string; fields: Record<string, unknown> } }[];
    const responsables: string[] = [];
    for (const ligne of lignes) {
      if (!ligne.document) continue;
      const u = simplifier(ligne.document.fields);
      if ((u.role === "RESPONSABLE" || u.role === "ADMIN") && u.actif === true) {
        responsables.push(ligne.document.name.split("/").pop() as string);
      }
    }
    return responsables;
  }
}

async function envoyerFcm(projet: string, acces: string, jeton: string, titre: string, message: string,
                          donnees: Record<string, string>): Promise<"ok" | "invalide" | "erreur"> {
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${projet}/messages:send`, {
    method: "POST",
    headers: { Authorization: `Bearer ${acces}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      message: {
        token: jeton,
        notification: { title: titre, body: message },
        data: { ...donnees, titre, message },
        android: {
          priority: donnees.gravite === "CRITIQUE" ? "HIGH" : "NORMAL",
          notification: { channel_id: donnees.gravite === "CRITIQUE" ? "incidents_critiques" : "mises_a_jour" },
        },
      },
    }),
  });
  if (r.ok) return "ok";
  return r.status === 404 || r.status === 400 ? "invalide" : "erreur";
}

// =====================================================================================
// Outils
// =====================================================================================

/** Transforme les valeurs typées de l'API REST ({stringValue: "x"}) en valeurs simples. */
function simplifier(champs: Record<string, unknown>): Record<string, unknown> {
  const r: Record<string, unknown> = {};
  for (const [nom, v] of Object.entries(champs)) {
    const valeur = v as Record<string, unknown>;
    r[nom] = valeur.stringValue ?? valeur.booleanValue ?? valeur.integerValue ?? valeur.doubleValue ?? valeur.timestampValue ?? null;
  }
  return r;
}

function json(corps: unknown, statut = 200): Response {
  return new Response(JSON.stringify(corps), { status: statut, headers: { "Content-Type": "application/json" } });
}

function texteBase64Url(s: string): string { return new TextDecoder().decode(octetsBase64Url(s)); }
function octetsBase64Url(s: string): Uint8Array { return octetsBase64(s.replace(/-/g, "+").replace(/_/g, "/")); }
function octetsBase64(s: string): Uint8Array {
  const bin = atob(s + "===".slice((s.length + 3) % 4));
  return Uint8Array.from(bin, (c) => c.charCodeAt(0));
}
function base64UrlOctets(o: Uint8Array): string {
  return btoa(String.fromCharCode(...o)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}
function base64UrlTexte(s: string): string { return base64UrlOctets(new TextEncoder().encode(s)); }
