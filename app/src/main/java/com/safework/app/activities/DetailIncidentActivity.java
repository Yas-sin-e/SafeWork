package com.safework.app.activities;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityDetailIncidentBinding;
import com.safework.app.databinding.ViewInfoBinding;
import com.safework.app.ia.AIService;
import com.safework.app.models.ActionCorrective;
import com.safework.app.models.HistoriqueStatut;
import com.safework.app.models.Incident;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.DateUtils;
import com.safework.app.utils.ImageUtils;
import com.safework.app.utils.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Écran 6 — Détail de l'incident et action corrective.
 * Reçoit l'identifiant de l'incident dans l'Intent (« incidentId »).
 * Tout le monde voit la photo, le stepper, les informations et l'historique.
 * Le Responsable / l'Admin voit aussi la suggestion IA et peut assigner l'action, ajouter la preuve et clôturer.
 */
public class DetailIncidentActivity extends AppCompatActivity {

    private static final int MAX_REGENERATIONS = 3;

    private ActivityDetailIncidentBinding vue;
    private String incidentId;
    private Incident incident;
    private ActionCorrective action;
    private Utilisateur moi;
    private Bitmap photo;
    private Date echeance;
    private boolean photoDemandee, suggestionDemandee, actionAffichee;
    private final List<Utilisateur> membres = new ArrayList<>();
    private final List<ListenerRegistration> ecoutes = new ArrayList<>();
    private Uri uriPreuve;

    private final ActivityResultLauncher<Uri> appareilPhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> { if (ok) envoyerPreuve(); });

    /** Preuve choisie dans la galerie (ex. photo prise par l'ouvrier qui a fait la réparation). */
    private final ActivityResultLauncher<PickVisualMediaRequest> galeriePreuve =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) { uriPreuve = uri; envoyerPreuve(); }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityDetailIncidentBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);
        moi = FirebaseConfig.utilisateur;
        incidentId = getIntent().getStringExtra(Constantes.EXTRA_INCIDENT_ID);
        if (incidentId == null) { finish(); return; }

        vue.entete.btnRetour.setVisibility(View.VISIBLE);
        vue.entete.btnRetour.setOnClickListener(v -> finish());
        vue.infoAuteur.libelle.setText(R.string.detail_signale_par);
        vue.infoDate.libelle.setText(R.string.detail_date);
        vue.infoZone.libelle.setText(R.string.detail_zone);
        vue.infoAdresse.libelle.setText(R.string.detail_adresse);
        vue.infoDescription.libelle.setText(R.string.detail_description);
        vue.infoAction.libelle.setText(R.string.detail_action_titre);

        vue.photo.setOnClickListener(v -> agrandirPhoto());
        vue.btnEcheance.setOnClickListener(v -> choisirEcheance());
        vue.btnEnregistrerAction.setOnClickListener(v -> enregistrerAction());
        vue.btnPreuve.setOnClickListener(v -> prendrePreuve());
        vue.btnCloturer.setOnClickListener(v -> confirmerCloture());
        vue.btnUtiliserIA.setOnClickListener(v -> vue.saisieAction.setText(vue.texteIA.getText()));
        vue.btnRegenererIA.setOnClickListener(v -> regenererSuggestion());
    }

    /** Écoutes temps réel de l'incident, de son historique, de son action (et des membres pour l'assignation). */
    @Override
    protected void onStart() {
        super.onStart();
        if (vue == null || incidentId == null) return;
        ecoutes.add(FirebaseConfig.ecouterIncident(incidentId, new FirebaseConfig.Resultat<Incident>() {
            @Override public void succes(Incident i) { incident = i; afficherIncident(); }
            @Override public void echec(String message) { UiUtils.message(DetailIncidentActivity.this, message); }
        }));
        ecoutes.add(FirebaseConfig.ecouterHistorique(incidentId, new FirebaseConfig.Resultat<List<HistoriqueStatut>>() {
            @Override public void succes(List<HistoriqueStatut> liste) { afficherHistorique(liste); }
            @Override public void echec(String message) { }
        }));
        ecoutes.add(FirebaseConfig.ecouterAction(incidentId, new FirebaseConfig.Resultat<ActionCorrective>() {
            @Override public void succes(ActionCorrective a) { action = a; afficherAction(); }
            @Override public void echec(String message) { }
        }));
        if (moi.estGestionnaire()) {
            ecoutes.add(FirebaseConfig.ecouterMembres(new FirebaseConfig.Resultat<List<Utilisateur>>() {
                @Override public void succes(List<Utilisateur> liste) { remplirMembres(liste); }
                @Override public void echec(String message) { }
            }));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        for (ListenerRegistration e : ecoutes) e.remove();
        ecoutes.clear();
    }

    // =====================================================================================
    // Affichage
    // =====================================================================================

    private void afficherIncident() {
        String[] types = getResources().getStringArray(R.array.types);
        vue.type.setText(types[Constantes.position(Constantes.TYPES, incident.type)]);
        UiUtils.badgeGravite(vue.badgeGravite, incident.gravite);
        UiUtils.afficherStepper(vue.stepper.getRoot(), incident.statut);
        info(vue.infoAuteur, incident.auteurNom);
        info(vue.infoDate, DateUtils.dateHeure(incident.dateCreation));
        info(vue.infoZone, incident.zoneNom);
        info(vue.infoAdresse, incident.adresse != null ? incident.adresse
                : incident.latitude != null ? incident.latitude + ", " + incident.longitude : null);
        info(vue.infoDescription, incident.description);

        boolean clos = incident.estClos();
        vue.bandeauClos.setVisibility(clos ? View.VISIBLE : View.GONE);
        vue.bandeauClos.setText(getString(R.string.detail_clos_le, DateUtils.dateHeure(incident.dateCloture)));
        vue.sectionAction.setVisibility(moi.estGestionnaire() && !clos ? View.VISIBLE : View.GONE);
        vue.sectionCloture.setVisibility(Constantes.STATUT_EN_TRAITEMENT.equals(incident.statut) ? View.VISIBLE : View.GONE);
        vue.lectureSeule.setVisibility(moi.estGestionnaire() ? View.GONE : View.VISIBLE);
        boolean suggestionEnregistree = incident.suggestionIA != null && !incident.suggestionIA.isEmpty();
        vue.carteIA.setVisibility(moi.estGestionnaire() && (!clos || suggestionEnregistree) ? View.VISIBLE : View.GONE);
        vue.btnRegenererIA.setVisibility(clos ? View.GONE : View.VISIBLE);

        // La photo n'est chargée qu'une fois (elle ne change jamais).
        // Fluidité : si elle a déjà été vue, elle vient du cache mémoire (aucune lecture Firestore) ;
        // sinon on montre tout de suite la miniature, puis la vraie photo décodée en arrière-plan.
        if (incident.photoId != null && !photoDemandee) {
            photoDemandee = true;
            Bitmap dejaVue = ImageUtils.enCache(incident.photoId);
            if (dejaVue != null) {
                montrerPhoto(dejaVue);
                afficherSuggestion();
            } else {
                ImageUtils.decoder("mini_" + incident.id, incident.miniatureBase64, mini -> {
                    if (mini != null && photo == null) {
                        vue.photo.setImageBitmap(mini);
                        vue.photo.setVisibility(View.VISIBLE);
                    }
                });
                FirebaseConfig.chargerPhoto(incident.photoId, new FirebaseConfig.Resultat<String>() {
                    @Override public void succes(String base64) {
                        ImageUtils.decoder(incident.photoId, base64, image -> {
                            if (image != null) montrerPhoto(image);
                            afficherSuggestion();
                        });
                    }
                    @Override public void echec(String message) { afficherSuggestion(); }
                });
            }
        } else if (incident.photoId == null) {
            afficherSuggestion();
        }
    }

    /** Affiche la photo de preuve de l'action corrective. */
    private void montrerPreuve(Bitmap image) {
        vue.photoPreuve.setImageBitmap(image);
        vue.photoPreuve.setVisibility(View.VISIBLE);
    }

    /** Affiche la photo en pleine qualité (gardée aussi pour l'analyse IA). */
    private void montrerPhoto(Bitmap image) {
        photo = image;
        vue.photo.setImageBitmap(image);
        vue.photo.setVisibility(View.VISIBLE);
    }

    /** Ligne d'information : masquée si la valeur est vide. */
    private static void info(ViewInfoBinding ligne, String valeur) {
        boolean vide = valeur == null || valeur.trim().isEmpty();
        ligne.getRoot().setVisibility(vide ? View.GONE : View.VISIBLE);
        ligne.valeur.setText(valeur);
    }

    /** Historique : une ligne par changement de statut. */
    private void afficherHistorique(List<HistoriqueStatut> liste) {
        vue.listeHistorique.removeAllViews();
        String[] statuts = getResources().getStringArray(R.array.statuts);
        for (HistoriqueStatut h : liste) {
            TextView ligne = new TextView(this);
            ligne.setTextAppearance(R.style.TextAppearance_SafeWork_Body);
            String texte = getString(R.string.detail_historique_ligne,
                    statuts[Constantes.position(Constantes.STATUTS, h.nouveauStatut)], DateUtils.dateHeure(h.date), h.parNom);
            if (h.commentaire != null && !h.commentaire.isEmpty()) texte += "\n« " + h.commentaire + " »";
            ligne.setText(texte);
            ligne.setPadding(0, 8, 0, 8);
            vue.listeHistorique.addView(ligne);
        }
    }

    /** Action corrective : résumé pour tous, formulaire pré-rempli pour le responsable. */
    private void afficherAction() {
        if (action == null) { info(vue.infoAction, null); return; }
        info(vue.infoAction, action.description + "\n" + getString(R.string.detail_action_resume,
                action.assigneNom, DateUtils.date(action.echeance)));
        if (action.preuvePhotoId != null) {
            vue.btnPreuve.setText(R.string.detail_preuve_ok);
            String preuveId = action.preuvePhotoId;
            Bitmap dejaVue = ImageUtils.enCache(preuveId);
            if (dejaVue != null) {
                montrerPreuve(dejaVue);   // pas de nouvelle lecture Firestore à chaque mise à jour de l'action
            } else {
                FirebaseConfig.chargerPhoto(preuveId, new FirebaseConfig.Resultat<String>() {
                    @Override public void succes(String base64) {
                        ImageUtils.decoder(preuveId, base64, image -> { if (image != null) montrerPreuve(image); });
                    }
                    @Override public void echec(String message) { }
                });
            }
        }
        if (!actionAffichee) {   // on ne remplace pas ce que le responsable est en train de taper
            actionAffichee = true;
            vue.saisieAction.setText(action.description);
            echeance = action.echeance;
            if (echeance != null) vue.btnEcheance.setText(DateUtils.date(echeance));
            selectionnerAssigne();
        }
    }

    /** Spinner « Assigné à » : les membres actifs de l'entreprise. */
    private void remplirMembres(List<Utilisateur> liste) {
        membres.clear();
        for (Utilisateur u : liste) if (u.actif) membres.add(u);
        UiUtils.remplirSpinner(vue.spinnerAssigne, membres);
        selectionnerAssigne();
    }

    private void selectionnerAssigne() {
        if (action == null) return;
        for (int i = 0; i < membres.size(); i++) {
            if (membres.get(i).uid.equals(action.assigneA)) vue.spinnerAssigne.setSelection(i);
        }
    }

    // =====================================================================================
    // Suggestion IA (Responsable / Admin)
    // =====================================================================================

    /** Affiche la suggestion enregistrée, ou la demande à Gemini une seule fois. */
    private void afficherSuggestion() {
        if (!moi.estGestionnaire() || incident == null) return;
        if (incident.suggestionIA != null && !incident.suggestionIA.isEmpty()) {
            vue.texteIA.setText(incident.suggestionIA);
            vue.btnUtiliserIA.setVisibility(View.VISIBLE);
        } else if (!suggestionDemandee && !incident.estClos()) {
            suggestionDemandee = true;
            demanderSuggestion();
        }
    }

    private void demanderSuggestion() {
        vue.texteIA.setText(R.string.signalement_analyse_en_cours);
        vue.btnUtiliserIA.setVisibility(View.GONE);
        new AIService(this).suggererAction(incident, photo, new FirebaseConfig.Resultat<String>() {
            @Override public void succes(String texte) {
                vue.texteIA.setText(texte);
                vue.btnUtiliserIA.setVisibility(View.VISIBLE);
                FirebaseConfig.enregistrerSuggestionIA(incidentId, texte);   // pour ne pas rappeler Gemini
            }
            @Override public void echec(String message) { vue.texteIA.setText(message); }
        });
    }

    /** « Régénérer » : limité à 3 fois par incident pour économiser le quota gratuit. */
    private void regenererSuggestion() {
        String cle = "regen_" + incidentId;
        int n = getSharedPreferences("ia", MODE_PRIVATE).getInt(cle, 0);
        if (n >= MAX_REGENERATIONS) { UiUtils.message(this, R.string.detail_ia_limite); return; }
        getSharedPreferences("ia", MODE_PRIVATE).edit().putInt(cle, n + 1).apply();
        demanderSuggestion();
    }

    // =====================================================================================
    // Action corrective, preuve et clôture
    // =====================================================================================

    private void choisirEcheance() {
        Calendar c = Calendar.getInstance();
        if (echeance != null) c.setTime(echeance);
        DatePickerDialog d = new DatePickerDialog(this, (picker, annee, mois, jour) -> {
            Calendar choix = Calendar.getInstance();
            choix.set(annee, mois, jour, 18, 0, 0);
            echeance = choix.getTime();
            vue.btnEcheance.setText(DateUtils.date(echeance));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        d.show();
    }

    /** Enregistre l'action ; l'incident passe « En traitement » et l'ouvrier est prévenu. */
    private void enregistrerAction() {
        String description = UiUtils.texte(vue.saisieAction.getText());
        Utilisateur assigne = (Utilisateur) vue.spinnerAssigne.getSelectedItem();
        if (description.isEmpty() || assigne == null || echeance == null) {
            UiUtils.message(this, R.string.detail_action_requise);
            return;
        }
        ActionCorrective a = action != null ? action : new ActionCorrective();
        a.description = description;
        a.assigneA = assigne.uid;
        a.assigneNom = assigne.nom;
        a.echeance = echeance;
        if (!Constantes.ACTION_TERMINEE.equals(a.statut)) a.statut = Constantes.ACTION_EN_COURS;
        vue.btnEnregistrerAction.setEnabled(false);
        FirebaseConfig.enregistrerAction(incident, a, new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) {
                vue.btnEnregistrerAction.setEnabled(true);
                UiUtils.message(DetailIncidentActivity.this, R.string.detail_action_enregistree);
            }
            @Override public void echec(String message) {
                vue.btnEnregistrerAction.setEnabled(true);
                UiUtils.message(DetailIncidentActivity.this, message);
            }
        });
    }

    private void prendrePreuve() {
        if (action == null) { UiUtils.message(this, R.string.detail_action_requise); return; }
        // Appareil photo (sur place) ou galerie (photo déjà prise par la personne qui a corrigé)
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.detail_preuve)
                .setItems(new CharSequence[]{getString(R.string.preuve_appareil_photo), getString(R.string.preuve_galerie)},
                        (d, choix) -> {
                            if (choix == 0) {
                                uriPreuve = ImageUtils.nouvelleUriPhoto(this);
                                appareilPhoto.launch(uriPreuve);
                            } else {
                                galeriePreuve.launch(new PickVisualMediaRequest.Builder()
                                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                            }
                        })
                .show();
    }

    /** Compresse la photo de preuve et l'enregistre : l'action passe « Terminée ». */
    private void envoyerPreuve() {
        try {
            Bitmap preuve = ImageUtils.charger(this, uriPreuve, ImageUtils.TAILLE_PHOTO);
            vue.photoPreuve.setImageBitmap(preuve);
            vue.photoPreuve.setVisibility(View.VISIBLE);
            // Une nouvelle preuve remplace l'ancienne (supprimée dans la même écriture)
            String anciennePreuve = action == null ? null : action.preuvePhotoId;
            FirebaseConfig.ajouterPreuve(incident, anciennePreuve, ImageUtils.versBase64(preuve), new FirebaseConfig.Resultat<Void>() {
                @Override public void succes(Void v) { vue.btnPreuve.setText(R.string.detail_preuve_ok); }
                @Override public void echec(String message) { UiUtils.message(DetailIncidentActivity.this, message); }
            });
        } catch (Exception e) {
            UiUtils.message(this, R.string.erreur_photo);
        }
    }

    /** Clôture : preuve obligatoire, puis boîte de confirmation avec un commentaire facultatif. */
    private void confirmerCloture() {
        if (action == null || !action.permetCloture()) {
            UiUtils.message(this, R.string.detail_preuve_requise);
            return;
        }
        EditText commentaire = new EditText(this);
        commentaire.setHint(R.string.detail_cloture_commentaire);
        FrameLayout cadre = new FrameLayout(this);
        int marge = getResources().getDimensionPixelSize(R.dimen.sw_space_xl);
        cadre.setPadding(marge, 0, marge, 0);
        cadre.addView(commentaire);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.detail_cloture_titre)
                .setMessage(R.string.detail_cloture_message)
                .setView(cadre)
                .setNegativeButton(R.string.action_annuler, null)
                .setPositiveButton(R.string.action_confirmer, (d, w) ->
                        FirebaseConfig.cloturer(incident, UiUtils.texte(commentaire.getText()), new FirebaseConfig.Resultat<Void>() {
                            @Override public void succes(Void v) { UiUtils.message(DetailIncidentActivity.this, R.string.detail_clos_ok); }
                            @Override public void echec(String message) { UiUtils.message(DetailIncidentActivity.this, message); }
                        }))
                .show();
    }

    /** Affiche la photo en grand (tap pour fermer). */
    private void agrandirPhoto() {
        if (photo == null) return;
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView grande = new ImageView(this);
        grande.setImageBitmap(photo);
        grande.setScaleType(ImageView.ScaleType.FIT_CENTER);
        grande.setContentDescription(getString(R.string.cd_photo_incident));
        grande.setOnClickListener(v -> d.dismiss());
        d.setContentView(grande, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        d.show();
    }
}
