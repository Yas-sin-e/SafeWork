# Règles R8 pour la version release de SafeWork.

# Modèles Firestore : lus/écrits par réflexion (constructeur vide + champs publics / getters).
# Sans cette règle, R8 renomme les champs (nom -> a) : Firestore reçoit de mauvais noms
# de champs et les règles de sécurité refusent l'écriture (PERMISSION_DENIED).
-keep class com.safework.app.models.** { *; }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Protection de la version release : aucun journal de débogage (Log.v / Log.d / Log.i).
# Sans cette règle, n'importe qui pourrait lire avec « adb logcat » les réponses de Gemini
# et le fonctionnement interne de l'IA. Les avertissements et erreurs (Log.w / Log.e) restent.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
