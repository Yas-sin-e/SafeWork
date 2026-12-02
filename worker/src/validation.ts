/**
 * Validation des demandes reçues par le Worker (fichier séparé pour pouvoir le tester avec « npm test »).
 */

export type Demande = { type: string; entrepriseId: string; incidentId: string };

export const TYPES = ["NOUVEL_INCIDENT", "ACTION_ASSIGNEE", "CHANGEMENT_STATUT"];

/**
 * Identifiant Firestore sûr : lettres, chiffres, « _ » et « - » seulement (les identifiants automatiques
 * de Firestore font 20 caractères alphanumériques). Indispensable : ces valeurs sont mises dans l'URL de
 * l'API REST, et le Worker utilise le compte de service (qui ne passe pas par les règles Firestore).
 * Sans ce contrôle, un identifiant comme « ../../AUTRE/incidents/X » sortirait de l'entreprise de l'appelant.
 */
export function idValide(id: unknown): id is string {
  return typeof id === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(id);
}

/** La demande reçue est-elle complète et sans caractère dangereux ? */
export function demandeValide(d: Partial<Demande> | null): d is Demande {
  return !!d && typeof d.type === "string" && TYPES.includes(d.type)
    && idValide(d.entrepriseId) && idValide(d.incidentId);
}
