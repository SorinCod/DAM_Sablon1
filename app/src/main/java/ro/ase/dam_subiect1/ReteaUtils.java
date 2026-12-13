package ro.ase.dam_subiect1;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// =====================================================================
// UNELTE PENTRU DATE DIN INTERNET
// ATENTIE: metodele de descarcare se apeleaza DOAR pe thread de fundal:
//   executor.execute(() -> { ... ReteaUtils.downloadText(URL) ... });
// si rezultatul se pune pe ecran DOAR in handler.post(() -> { ... });
// In AndroidManifest.xml, deasupra lui <application>:
//   <uses-permission android:name="android.permission.INTERNET" />
// Cauta cu Ctrl+F dupa "CERINTA TIP".
// =====================================================================
public class ReteaUtils {

    // =================================================================
    // CERINTA TIP: DESCARCARE TEXT (JSON / XML / orice text)
    // =================================================================
    public static String downloadText(String urlString) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlString).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        try {
            Scanner scanner = new Scanner(conn.getInputStream()).useDelimiter("\\A");
            return scanner.hasNext() ? scanner.next() : "";
        } finally {
            conn.disconnect();
        }
    }

    // =================================================================
    // CERINTA TIP: DESCARCARE IMAGINE (pentru ImageView.setImageBitmap)
    // =================================================================
    public static Bitmap downloadImage(String urlString) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlString).openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        try {
            return BitmapFactory.decodeStream(conn.getInputStream());
        } finally {
            conn.disconnect();
        }
    }

    // =================================================================
    // CERINTA TIP: PARSARE JSON - LISTA DE OBIECTE  [ {...}, {...} ]
    // Exemplu (jsonplaceholder.typicode.com/todos):
    //   [ { "userId": 1, "id": 1, "title": "delectus aut autem", "completed": false }, ... ]
    // DE ADAPTAT: numele cheilor ("title"...) EXACT ca in JSON-ul primit.
    //   getString / getInt / getDouble / getBoolean = cheia TREBUIE sa existe
    //   optString("cheie", "") / optInt("cheie", 0) = daca lipseste -> valoarea implicita
    // =================================================================
    public static List<Sarcina> parsareJsonLista(String json) throws JSONException {
        List<Sarcina> lista = new ArrayList<>();
        JSONArray array = new JSONArray(json);            // [ ... ]  = JSONArray
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);      // { ... }  = JSONObject
            String titlu = obj.getString("title");
            boolean finalizata = obj.getBoolean("completed");
            int prioritate = obj.getInt("userId");
            double durata = obj.optDouble("durata", 1.0); // cheie care poate lipsi
            lista.add(new Sarcina(titlu, prioritate, durata, finalizata));
        }
        return lista;
    }

    // =================================================================
    // CERINTA TIP: PARSARE JSON - UN SINGUR OBIECT  { ... }
    // Exemplu: { "title": "...", "userId": 1, "completed": true }
    // =================================================================
    public static Sarcina parsareJsonObiect(String json) throws JSONException {
        JSONObject obj = new JSONObject(json);
        return new Sarcina(
                obj.getString("title"),
                obj.getInt("userId"),
                1.0,
                obj.getBoolean("completed"));
    }

    // =================================================================
    // CERINTA TIP: PARSARE JSON - LISTA "INGROPATA" IN UN OBIECT
    // Exemplu: { "magazin": "X", "produse": [ {...}, {...} ] }
    //   -> new JSONObject(json).getJSONArray("produse")
    // Obiect in obiect:  obj.getJSONObject("adresa").getString("oras")
    // =================================================================
    public static List<Sarcina> parsareJsonListaInObiect(String json, String cheieLista) throws JSONException {
        JSONObject radacina = new JSONObject(json);
        JSONArray array = radacina.getJSONArray(cheieLista);
        return parsareJsonLista(array.toString());
    }

    // =================================================================
    // CERINTA TIP: PARSARE XML (XmlPullParser, ca in slide-ul Lab 09)
    // Exemplu:
    //   <sarcini>
    //     <sarcina>
    //       <titlu>Teme</titlu><prioritate>3</prioritate>
    //       <durata>2.5</durata><finalizata>false</finalizata>
    //     </sarcina>
    //   </sarcini>
    // DE ADAPTAT: numele tag-urilor ("sarcina", "titlu"...) EXACT ca in XML.
    // =================================================================
    public static List<Sarcina> parsareXml(String xml) throws Exception {
        List<Sarcina> lista = new ArrayList<>();
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new StringReader(xml));

        Sarcina curenta = null;
        String textCurent = "";
        int event = parser.getEventType();

        while (event != XmlPullParser.END_DOCUMENT) {
            String tag = parser.getName();

            if (event == XmlPullParser.START_TAG && "sarcina".equals(tag)) {
                curenta = new Sarcina();                           // incepe un obiect nou
            } else if (event == XmlPullParser.TEXT) {
                textCurent = parser.getText().trim();              // textul dintre tag-uri
            } else if (event == XmlPullParser.END_TAG && curenta != null) {
                if ("titlu".equals(tag)) {
                    curenta.titlu = textCurent;
                } else if ("prioritate".equals(tag)) {
                    curenta.prioritate = Integer.parseInt(textCurent);
                } else if ("durata".equals(tag)) {
                    curenta.durataOre = Double.parseDouble(textCurent);
                } else if ("finalizata".equals(tag)) {
                    curenta.finalizata = Boolean.parseBoolean(textCurent);
                } else if ("sarcina".equals(tag)) {
                    lista.add(curenta);                            // obiectul e complet -> in lista
                    curenta = null;
                }
            }
            event = parser.next();
        }
        return lista;
    }
}