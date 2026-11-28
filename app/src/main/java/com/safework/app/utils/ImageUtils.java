package com.safework.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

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
}
