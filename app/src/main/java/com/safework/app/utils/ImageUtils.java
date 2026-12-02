package com.safework.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.safework.app.R;

/**
 * Photos sans Cloud Storage : on réduit la photo, on la compresse en JPEG
 * puis on la convertit en texte Base64 pour l'enregistrer dans Firestore.
 * Recompresser l'image supprime aussi les métadonnées EXIF (dont la position GPS).
 */
public final class ImageUtils {
    private ImageUtils() { }

    public static final int TAILLE_PHOTO = 1024;          // côté le plus long de la photo
    public static final int TAILLE_MINIATURE = 256;       // côté le plus long de la miniature
    public static final int MAX_OCTETS_PHOTO = 200_000;   // ≤ 200 Ko
    public static final int MAX_OCTETS_MINIATURE = 20_000; // ≤ 20 Ko

    /** Fichier temporaire où l'appareil photo enregistre la photo, et son adresse partageable. */
    public static Uri nouvelleUriPhoto(Context context) {
        File dossier = new File(context.getCacheDir(), "photos");
        dossier.mkdirs();
        File fichier = new File(dossier, "photo_" + System.currentTimeMillis() + ".jpg");
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", fichier);
    }

    /** Ouvre une photo (caméra ou galerie), la réduit et la remet à l'endroit. */
    public static Bitmap charger(Context context, Uri uri, int tailleMax) throws IOException {
        BitmapFactory.Options taille = new BitmapFactory.Options();
        taille.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, taille);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = Math.max(1, Math.max(taille.outWidth, taille.outHeight) / tailleMax);
        Bitmap image;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            image = BitmapFactory.decodeStream(in, null, options);
        }
        if (image == null) throw new IOException("Photo illisible");
        int rotation = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            int o = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (o == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
            else if (o == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
            else if (o == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
        }
        return redimensionner(tourner(image, rotation), tailleMax);
    }

    /** Réduit l'image pour que son plus grand côté fasse au maximum tailleMax pixels. */
    public static Bitmap redimensionner(Bitmap image, int tailleMax) {
        int max = Math.max(image.getWidth(), image.getHeight());
        if (max <= tailleMax) return image;
        float ratio = (float) tailleMax / max;
        return Bitmap.createScaledBitmap(image, Math.round(image.getWidth() * ratio),
                Math.round(image.getHeight() * ratio), true);
    }

    private static Bitmap tourner(Bitmap image, int degres) {
        if (degres == 0) return image;
        Matrix m = new Matrix();
        m.postRotate(degres);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), m, true);
    }

    /** Photo complète en Base64 : JPEG qualité 70, baissée jusqu'à tenir sous 200 Ko. */
    public static String versBase64(Bitmap image) {
        return compresser(redimensionner(image, TAILLE_PHOTO), 70, MAX_OCTETS_PHOTO);
    }

    /** Miniature en Base64 pour les listes (≤ 20 Ko). */
    public static String miniatureBase64(Bitmap image) {
        return compresser(redimensionner(image, TAILLE_MINIATURE), 60, MAX_OCTETS_MINIATURE);
    }

    private static String compresser(Bitmap image, int qualite, int maxOctets) {
        byte[] octets;
        do {
            ByteArrayOutputStream sortie = new ByteArrayOutputStream();
            image.compress(Bitmap.CompressFormat.JPEG, qualite, sortie);
            octets = sortie.toByteArray();
            qualite -= 10;
        } while (octets.length > maxOctets && qualite >= 20);
        return Base64.encodeToString(octets, Base64.NO_WRAP);
    }

    /** Transforme le texte Base64 lu dans Firestore en image affichable. */
    public static Bitmap depuisBase64(String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        try {
            byte[] octets = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(octets, 0, octets.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }


    // ---------- Affichage fluide des images (même principe qu'Instagram) ----------
    // 1. Une image n'est décodée qu'UNE fois, puis gardée en mémoire (cache LRU : les plus anciennes sortent).
    // 2. Le décodage se fait sur un fil d'arrière-plan : le fil principal reste libre pour le défilement.

    /** Cache mémoire des images décodées (1/8 de la mémoire de l'appli), clé = id de la photo ou « mini_ » + id. */
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
                @Override protected int sizeOf(String cle, Bitmap image) { return image.getByteCount(); }
            };
    private static final ExecutorService DECODEUR = Executors.newFixedThreadPool(2);
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    /** Appelé sur le fil principal quand l'image est prête (null si elle n'a pas pu être lue). */
    public interface QuandPret { void image(Bitmap image); }

    /** Image déjà décodée pour cette clé, ou null. */
    public static Bitmap enCache(String cle) { return cle == null ? null : CACHE.get(cle); }

    /** Décode le Base64 en arrière-plan, garde le résultat en cache, puis rappelle sur le fil principal. */
    public static void decoder(String cle, String base64, QuandPret quandPret) {
        Bitmap dejaLa = enCache(cle);
        if (dejaLa != null) { quandPret.image(dejaLa); return; }
        if (base64 == null || base64.isEmpty()) { quandPret.image(null); return; }
        DECODEUR.execute(() -> {
            Bitmap image = depuisBase64(base64);
            if (image != null && cle != null) CACHE.put(cle, image);
            PRINCIPAL.post(() -> quandPret.image(image));
        });
    }

    /**
     * Affiche une miniature dans une liste : tout de suite si elle est en cache, sinon une icône
     * puis l'image dès qu'elle est décodée. Le « tag » garantit qu'une carte recyclée par le
     * RecyclerView n'affiche jamais la photo d'une autre carte.
     */
    public static void afficher(ImageView vue, String cle, String base64, int remplacement) {
        vue.setTag(R.id.tag_image, cle);
        Bitmap dejaLa = enCache(cle);
        if (dejaLa != null) { vue.setImageBitmap(dejaLa); return; }
        vue.setImageResource(remplacement);
        decoder(cle, base64, image -> {
            if (image != null && cle != null && cle.equals(vue.getTag(R.id.tag_image))) vue.setImageBitmap(image);
        });
    }
}
