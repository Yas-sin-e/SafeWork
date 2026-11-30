// Tests des règles de sécurité Firestore (firestore.rules) sur l'émulateur local.
// Lancer :  npm test   (dans le dossier tests-regles)
import { readFileSync } from "node:fs";
import { after, before, beforeEach, describe, test } from "node:test";
import { assertFails, assertSucceeds, initializeTestEnvironment } from "@firebase/rules-unit-testing";
import { deleteDoc, doc, getDoc, setDoc, Timestamp, updateDoc, writeBatch } from "firebase/firestore";

let env;
const E1 = "chantier1";
const E2 = "chantier2";
const demain = () => Timestamp.fromMillis(Date.now() + 86_400_000);
const hier = () => Timestamp.fromMillis(Date.now() - 86_400_000);

/** Base Firestore vue par un utilisateur connecté (uid) ou anonyme (null). */
const db = (uid) => (uid ? env.authenticatedContext(uid, { email: `${uid}@test.fr` }) : env.unauthenticatedContext()).firestore();

/** Données de départ écrites sans règles : 2 entreprises, des membres, un incident ouvert. */
async function seed() {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const d = ctx.firestore();
    await setDoc(doc(d, "entreprises", E1), { nom: "Chantier 1", plan: "GRATUIT", adminId: "admin1" });
    await setDoc(doc(d, "entreprises", E2), { nom: "Chantier 2", plan: "GRATUIT", adminId: "admin2" });
    const u = (role, eid, actif = true) => ({ nom: role, role, entrepriseId: eid, actif });
    await setDoc(doc(d, "utilisateurs/admin1"), u("ADMIN", E1));
    await setDoc(doc(d, "utilisateurs/resp1"), u("RESPONSABLE", E1));
    await setDoc(doc(d, "utilisateurs/ouvrier1"), u("OUVRIER", E1));
    await setDoc(doc(d, "utilisateurs/desactive1"), u("OUVRIER", E1, false));
    await setDoc(doc(d, "utilisateurs/admin2"), u("ADMIN", E2));
    await setDoc(doc(d, "invitations/CODEOK12"), { entrepriseId: E1, role: "OUVRIER", dateExpiration: demain(), utilisationsMax: 5, utilisations: 0 });
    await setDoc(doc(d, "invitations/EXPIRE12"), { entrepriseId: E1, role: "OUVRIER", dateExpiration: hier(), utilisationsMax: 5, utilisations: 0 });
    await setDoc(doc(d, `entreprises/${E1}/incidents/inc1`), incident("ouvrier1"));
    await setDoc(doc(d, `entreprises/${E1}/incidents/inc1/historique/OUVERT`), { nouveauStatut: "OUVERT", parId: "ouvrier1" });
  });
}

function incident(auteurId, statut = "OUVERT") {
  return { entrepriseId: E1, auteurId, statut, type: "ELECTRIQUE", gravite: "CRITIQUE", description: "Câble dénudé", zoneNom: "Zone A" };
}

/** Écriture groupée d'un signalement : incident + historique « OUVERT ». */
function signaler(d, id, data) {
  const b = writeBatch(d);
  b.set(doc(d, `entreprises/${E1}/incidents/${id}`), data);
  b.set(doc(d, `entreprises/${E1}/incidents/${id}/historique/OUVERT`), { nouveauStatut: "OUVERT", parId: data.auteurId });
  return b.commit();
}

/** Changement de statut par batch : incident + historique au nom du nouveau statut. */
function changerStatut(d, uid, nouveau, extra = {}) {
  const b = writeBatch(d);
  b.update(doc(d, `entreprises/${E1}/incidents/inc1`), { statut: nouveau, ...extra });
  b.set(doc(d, `entreprises/${E1}/incidents/inc1/historique/${nouveau}`), { nouveauStatut: nouveau, parId: uid });
  return b.commit();
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-safework",
    firestore: { rules: readFileSync("../firestore.rules", "utf8"), host: "127.0.0.1", port: 8080 },
  });
});
after(async () => env.cleanup());
beforeEach(async () => { await env.clearFirestore(); await seed(); });

describe("Isolation des entreprises", () => {
  test("un anonyme ne lit rien", () => assertFails(getDoc(doc(db(null), `entreprises/${E1}/incidents/inc1`))));
  test("un membre lit les incidents de son entreprise", () => assertSucceeds(getDoc(doc(db("ouvrier1"), `entreprises/${E1}/incidents/inc1`))));
  test("un admin d'une autre entreprise ne lit pas", () => assertFails(getDoc(doc(db("admin2"), `entreprises/${E1}/incidents/inc1`))));
  test("un membre désactivé ne lit plus", () => assertFails(getDoc(doc(db("desactive1"), `entreprises/${E1}/incidents/inc1`))));
});

describe("Créer ou rejoindre une entreprise", () => {
  test("nouvel utilisateur : crée son entreprise et devient ADMIN (batch)", async () => {
    const d = db("nouveau");
    const b = writeBatch(d);
    b.set(doc(d, "entreprises/neuve"), { nom: "Neuve", plan: "GRATUIT", adminId: "nouveau" });
    b.set(doc(d, "utilisateurs/nouveau"), { nom: "N", role: "ADMIN", entrepriseId: "neuve", actif: true });
    await assertSucceeds(b.commit());
  });
  test("impossible de se déclarer ADMIN d'une entreprise existante", () =>
    assertFails(setDoc(doc(db("pirate"), "utilisateurs/pirate"), { nom: "P", role: "ADMIN", entrepriseId: E1, actif: true })));
  test("rejoindre avec un code valide (rôle du code + compteur +1)", async () => {
    const d = db("nouveau");
    const b = writeBatch(d);
    b.set(doc(d, "utilisateurs/nouveau"), { nom: "N", role: "OUVRIER", entrepriseId: E1, actif: true, codeInvitationUtilise: "CODEOK12" });
    b.update(doc(d, "invitations/CODEOK12"), { utilisations: 1 });
    await assertSucceeds(b.commit());
  });
  test("refusé si on choisit un autre rôle que celui du code", async () => {
    const d = db("nouveau");
    const b = writeBatch(d);
    b.set(doc(d, "utilisateurs/nouveau"), { nom: "N", role: "RESPONSABLE", entrepriseId: E1, actif: true, codeInvitationUtilise: "CODEOK12" });
    b.update(doc(d, "invitations/CODEOK12"), { utilisations: 1 });
    await assertFails(b.commit());
  });
  test("refusé avec un code expiré", async () => {
    const d = db("nouveau");
    const b = writeBatch(d);
    b.set(doc(d, "utilisateurs/nouveau"), { nom: "N", role: "OUVRIER", entrepriseId: E1, actif: true, codeInvitationUtilise: "EXPIRE12" });
    b.update(doc(d, "invitations/EXPIRE12"), { utilisations: 1 });
    await assertFails(b.commit());
  });
  test("refusé sans incrémenter le compteur", () =>
    assertFails(setDoc(doc(db("nouveau"), "utilisateurs/nouveau"), { nom: "N", role: "OUVRIER", entrepriseId: E1, actif: true, codeInvitationUtilise: "CODEOK12" })));
});

describe("Profil et rôles", () => {
  test("on peut changer son nom", () => assertSucceeds(updateDoc(doc(db("ouvrier1"), "utilisateurs/ouvrier1"), { nom: "Marc" })));
  test("on ne peut PAS changer son propre rôle", () => assertFails(updateDoc(doc(db("ouvrier1"), "utilisateurs/ouvrier1"), { role: "ADMIN" })));
  test("l'admin change le rôle d'un membre", () => assertSucceeds(updateDoc(doc(db("admin1"), "utilisateurs/ouvrier1"), { role: "RESPONSABLE" })));
  test("un responsable ne change pas les rôles", () => assertFails(updateDoc(doc(db("resp1"), "utilisateurs/ouvrier1"), { role: "RESPONSABLE" })));
  test("l'admin d'une autre entreprise ne touche pas aux membres", () => assertFails(updateDoc(doc(db("admin2"), "utilisateurs/ouvrier1"), { actif: false })));
});

describe("Signalement par l'ouvrier", () => {
  test("crée un incident OUVERT avec son historique", () => assertSucceeds(signaler(db("ouvrier1"), "inc2", incident("ouvrier1"))));
  test("refusé sans historique", () => assertFails(setDoc(doc(db("ouvrier1"), `entreprises/${E1}/incidents/inc3`), incident("ouvrier1"))));
  test("refusé si le statut n'est pas OUVERT", () => assertFails(signaler(db("ouvrier1"), "inc4", incident("ouvrier1", "CLOS"))));
  test("refusé au nom de quelqu'un d'autre", () => assertFails(signaler(db("ouvrier1"), "inc5", incident("resp1"))));
  test("modifie la description de son incident ouvert", () =>
    assertSucceeds(updateDoc(doc(db("ouvrier1"), `entreprises/${E1}/incidents/inc1`), { description: "Câble dénudé près de la porte" })));
  test("ne change PAS le statut", () => assertFails(changerStatut(db("ouvrier1"), "ouvrier1", "EN_TRAITEMENT")));
});

describe("Traitement par le responsable", () => {
  test("OUVERT → EN_TRAITEMENT avec historique", () => assertSucceeds(changerStatut(db("resp1"), "resp1", "EN_TRAITEMENT")));
  test("pas de saut OUVERT → CLOS", () => assertFails(changerStatut(db("resp1"), "resp1", "CLOS", { dateCloture: Timestamp.now(), dureeResolutionMinutes: 10 })));
  test("changement de statut refusé sans historique", () =>
    assertFails(updateDoc(doc(db("resp1"), `entreprises/${E1}/incidents/inc1`), { statut: "EN_TRAITEMENT" })));
  test("clôture refusée sans action terminée avec preuve", async () => {
    await env.withSecurityRulesDisabled((c) => updateDoc(doc(c.firestore(), `entreprises/${E1}/incidents/inc1`), { statut: "EN_TRAITEMENT" }));
    await assertFails(changerStatut(db("resp1"), "resp1", "CLOS", { dateCloture: Timestamp.now(), dureeResolutionMinutes: 10 }));
  });
  test("clôture acceptée avec preuve, date et durée", async () => {
    await env.withSecurityRulesDisabled(async (c) => {
      await updateDoc(doc(c.firestore(), `entreprises/${E1}/incidents/inc1`), { statut: "EN_TRAITEMENT" });
      await setDoc(doc(c.firestore(), `entreprises/${E1}/incidents/inc1/actions/principale`), { statut: "TERMINEE", preuvePhotoId: "p1" });
    });
    await assertSucceeds(changerStatut(db("resp1"), "resp1", "CLOS", { dateCloture: Timestamp.now(), dureeResolutionMinutes: 10 }));
  });
  test("action TERMINEE refusée sans preuve", () =>
    assertFails(setDoc(doc(db("resp1"), `entreprises/${E1}/incidents/inc1/actions/principale`), { statut: "TERMINEE" })));
  test("l'ouvrier ne crée pas d'action corrective", () =>
    assertFails(setDoc(doc(db("ouvrier1"), `entreprises/${E1}/incidents/inc1/actions/principale`), { statut: "A_FAIRE" })));
});

describe("Photos, zones, invitations, notifications", () => {
  test("photo de moins de 280 000 caractères acceptée", () =>
    assertSucceeds(setDoc(doc(db("ouvrier1"), `entreprises/${E1}/photos/p1`), { base64: "a".repeat(1000), auteurId: "ouvrier1", type: "INCIDENT" })));
  test("photo trop grande refusée", () =>
    assertFails(setDoc(doc(db("ouvrier1"), `entreprises/${E1}/photos/p2`), { base64: "a".repeat(300000), auteurId: "ouvrier1", type: "INCIDENT" })));
  test("un ouvrier n'ajoute pas de photo de preuve", () =>
    assertFails(setDoc(doc(db("ouvrier1"), `entreprises/${E1}/photos/p3`), { base64: "a", auteurId: "ouvrier1", type: "PREUVE" })));
  describe("Remplacement d'une photo de preuve", () => {
    const P = (id) => `entreprises/${E1}/photos/${id}`;
    const ACTION = `entreprises/${E1}/incidents/inc1/actions/principale`;
    beforeEach(() => env.withSecurityRulesDisabled(async (c) => {
      const d = c.firestore();
      await setDoc(doc(d, ACTION), { statut: "TERMINEE", preuvePhotoId: "ancienne" });
      await setDoc(doc(d, P("ancienne")), { base64: "a", auteurId: "resp1", type: "PREUVE", incidentId: "inc1" });
      await setDoc(doc(d, P("orpheline")), { base64: "a", auteurId: "resp1", type: "PREUVE", incidentId: "inc1" });
      await setDoc(doc(d, P("photoIncident")), { base64: "a", auteurId: "ouvrier1", type: "INCIDENT", incidentId: "inc1" });
    }));
    test("nouvelle preuve + suppression de l'ancienne dans le même batch", () => {
      const d = db("resp1");
      const b = writeBatch(d);
      b.set(doc(d, P("nouvelle")), { base64: "b", auteurId: "resp1", type: "PREUVE", incidentId: "inc1" });
      b.set(doc(d, ACTION), { preuvePhotoId: "nouvelle", statut: "TERMINEE" }, { merge: true });
      b.delete(doc(d, P("ancienne")));
      return assertSucceeds(b.commit());
    });
    test("la preuve actuelle ne peut pas être supprimée", () => assertFails(deleteDoc(doc(db("resp1"), P("ancienne")))));
    test("une ancienne preuve sans lien peut être nettoyée par un responsable", () =>
      assertSucceeds(deleteDoc(doc(db("resp1"), P("orpheline")))));
    test("un ouvrier ne supprime pas de preuve", () => assertFails(deleteDoc(doc(db("ouvrier1"), P("orpheline")))));
    test("une photo d'incident n'est jamais supprimée", () => assertFails(deleteDoc(doc(db("admin1"), P("photoIncident")))));
  });
  test("seul l'admin ajoute une zone", async () => {
    await assertSucceeds(setDoc(doc(db("admin1"), `entreprises/${E1}/zones/z1`), { nom: "Quai", actif: true }));
    await assertFails(setDoc(doc(db("resp1"), `entreprises/${E1}/zones/z2`), { nom: "Quai", actif: true }));
  });
  test("seul l'admin crée un code d'invitation pour SON entreprise", async () => {
    const inv = { entrepriseId: E1, role: "OUVRIER", dateExpiration: demain(), utilisationsMax: 5, utilisations: 0 };
    await assertSucceeds(setDoc(doc(db("admin1"), "invitations/NOUVEAU1"), inv));
    await assertFails(setDoc(doc(db("resp1"), "invitations/NOUVEAU2"), inv));
    await assertFails(setDoc(doc(db("admin2"), "invitations/NOUVEAU3"), inv));
  });
  test("notification à un membre de la même entreprise", () =>
    assertSucceeds(setDoc(doc(db("ouvrier1"), "notifications/resp1/items/n1"), { titre: "t", message: "m", entrepriseId: E1, lue: false })));
  test("pas de notification vers une autre entreprise", () =>
    assertFails(setDoc(doc(db("ouvrier1"), "notifications/admin2/items/n1"), { titre: "t", message: "m", entrepriseId: E1, lue: false })));
  test("on ne lit pas les notifications des autres", () => assertFails(getDoc(doc(db("ouvrier1"), "notifications/resp1/items/n1"))));
  test("suppression de son propre compte", () => assertSucceeds(deleteDoc(doc(db("ouvrier1"), "utilisateurs/ouvrier1"))));
});
