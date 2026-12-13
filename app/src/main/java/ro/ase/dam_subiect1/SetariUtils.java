package ro.ase.dam_subiect1;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.TypedValue;
import android.widget.TextView;

// =====================================================================
// UNELTE PENTRU SHAREDPREFERENCES (setari salvate cheie -> valoare)
// Se pastreaza si dupa inchiderea aplicatiei.
// Folosire:
//   SetariUtils.salveazaString(this, SetariUtils.CHEIE_NUME, "Sorin");
//   String nume = SetariUtils.citesteString(this, SetariUtils.CHEIE_NUME, "Anonim");
// REGULA: salvezi la o actiune (buton), citesti + aplici in onCreate / onResume.
// Cauta cu Ctrl+F dupa "CERINTA TIP".
// =====================================================================
public class SetariUtils {

    // numele "carnetelului" (fisierul de preferinte)
    public static final String APP_KEY = "setari_aplicatie";

    // DE ADAPTAT: cheile cerute de enunt (o constanta = nu le scrii gresit)
    public static final String CHEIE_NUME = "nume";
    public static final String CHEIE_DIMENSIUNE = "dimensiune";
    public static final String CHEIE_CULOARE = "culoare";
    public static final String CHEIE_MOD_NOAPTE = "modNoapte";
    public static final String CHEIE_ULTIMUL_FILTRU = "ultimulFiltru";
    public static final String CHEIE_DESCHIDERI = "deschideri";

    private static SharedPreferences sp(Context context) {
        return context.getSharedPreferences(APP_KEY, Context.MODE_PRIVATE);
    }

    // =================================================================
    // CERINTA TIP: SALVARE (edit -> putX -> apply)
    // =================================================================
    public static void salveazaString(Context context, String cheie, String valoare) {
        sp(context).edit().putString(cheie, valoare).apply();
    }

    public static void salveazaInt(Context context, String cheie, int valoare) {
        sp(context).edit().putInt(cheie, valoare).apply();
    }

    public static void salveazaBoolean(Context context, String cheie, boolean valoare) {
        sp(context).edit().putBoolean(cheie, valoare).apply();
    }

    public static void salveazaFloat(Context context, String cheie, float valoare) {
        sp(context).edit().putFloat(cheie, valoare).apply();
    }

    // =================================================================
    // CERINTA TIP: CITIRE (getX(cheie, valoareImplicita))
    // valoarea implicita se intoarce daca cheia nu a fost salvata niciodata
    // =================================================================
    public static String citesteString(Context context, String cheie, String implicit) {
        return sp(context).getString(cheie, implicit);
    }

    public static int citesteInt(Context context, String cheie, int implicit) {
        return sp(context).getInt(cheie, implicit);
    }

    public static boolean citesteBoolean(Context context, String cheie, boolean implicit) {
        return sp(context).getBoolean(cheie, implicit);
    }

    public static float citesteFloat(Context context, String cheie, float implicit) {
        return sp(context).getFloat(cheie, implicit);
    }

    // =================================================================
    // CERINTA TIP: STERGERE SETARI
    // =================================================================
    public static void sterge(Context context, String cheie) {
        sp(context).edit().remove(cheie).apply();
    }

    public static void stergeTot(Context context) {
        sp(context).edit().clear().apply();
    }

    // =================================================================
    // CERINTA TIP: NUMAR DE DESCHIDERI ALE APLICATIEI
    // apelezi o data in onCreate al MainActivity
    // =================================================================
    public static int incrementeazaDeschideri(Context context) {
        int deschideri = citesteInt(context, CHEIE_DESCHIDERI, 0) + 1;
        salveazaInt(context, CHEIE_DESCHIDERI, deschideri);
        return deschideri;
    }

    // =================================================================
    // CERINTA TIP: APLICARE CULOARE + DIMENSIUNE PE TEXTE
    // primeste oricate TextView-uri (EditText, CheckBox, RadioButton sunt tot TextView)
    //   SetariUtils.aplicaStilText(this, tvTitlu, etNume, cbFinalizata);
    // culoarea e salvata ca int (ex. Color.RED), dimensiunea in sp
    // =================================================================
    public static void aplicaStilText(Context context, int culoareImplicita, int dimensiuneImplicita,
                                      TextView... texte) {
        int culoare = citesteInt(context, CHEIE_CULOARE, culoareImplicita);
        int dimensiune = citesteInt(context, CHEIE_DIMENSIUNE, dimensiuneImplicita);
        for (TextView text : texte) {
            text.setTextColor(culoare);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, dimensiune);
        }
    }
}