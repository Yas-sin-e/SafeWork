// Tests de sécurité du Worker : les identifiants reçus ne doivent jamais sortir de l'entreprise de l'appelant.
// Lancer : npm test   (Node 22.6+ : exécute directement le TypeScript)
import { test } from "node:test";
import assert from "node:assert/strict";
import { idValide, demandeValide } from "../src/validation.ts";

test("un identifiant Firestore automatique est accepté", () => {
  assert.equal(idValide("Ab3dEf6hIj9kLm2nOp5q"), true);
});

test("les identifiants qui changent le chemin de l'API sont refusés", () => {
  for (const id of ["../../AUTRE/incidents/X", "%2e%2e/%2e%2e/AUTRE", "x/actions/principale", "a b", "é"]) {
    assert.equal(idValide(id), false, id);
  }
});

test("les valeurs vides, trop longues ou d'un autre type sont refusées", () => {
  for (const id of ["", "a".repeat(129), null, undefined, 42, {}]) {
    assert.equal(idValide(id), false, String(id));
  }
});

test("une demande n'est valide qu'avec un type connu et des identifiants sûrs", () => {
  const bonne = { type: "NOUVEL_INCIDENT", entrepriseId: "E1", incidentId: "I1" };
  assert.equal(demandeValide(bonne), true);
  assert.equal(demandeValide({ ...bonne, type: "AUTRE" }), false);
  assert.equal(demandeValide({ ...bonne, incidentId: "../../AUTRE/incidents/X" }), false);
  assert.equal(demandeValide({ ...bonne, entrepriseId: "" }), false);
  assert.equal(demandeValide(null), false);
});
