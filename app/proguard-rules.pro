# Règles R8 pour la version release de SafeWork.

# Modèles Firestore : lus/écrits par réflexion (constructeur vide + getters/setters)
-keep class com.safework.app.data.model.** { *; }
-keep class com.safework.app.data.enums.** { *; }
-keepattributes Signature,*Annotation*

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }
