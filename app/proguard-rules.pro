# Règles R8 pour la version release de SafeWork.

# Modèles Firestore : lus/écrits par réflexion (constructeur vide + champs publics / getters).
# Sans cette règle, R8 renomme les champs (nom -> a) : Firestore reçoit de mauvais noms
# de champs et les règles de sécurité refusent l'écriture (PERMISSION_DENIED).
-keep class com.safework.app.models.** { *; }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
