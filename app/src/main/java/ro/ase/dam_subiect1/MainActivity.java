package ro.ase.dam_subiect1;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.util.Xml;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// =====================================================================
// MAIN ACTIVITY - SABLON PENTRU TEST
// Structura:
//   1. Room: dao + date simulate + ListView cu adapter + afiseaza(...)
//   2. Click / click lung pe lista
//   3. SharedPreferences (direct cu getSharedPreferences, fara clasa separata)
//   4. Butoane cu operatii pe baza de date (fiecare: dao.ceva() -> afiseaza(...))
//   5. Date din internet (ExecutorService + Handler)
//   6. EXEMPLE SUPLIMENTARE (metode gata scrise, de copiat la nevoie)
//   7. METODE PENTRU RETEA: descarcare + parsare JSON / XML (fara clasa separata)
// Cauta cu Ctrl+F dupa "CERINTA TIP".
// =====================================================================
public class MainActivity extends AppCompatActivity {

    // DE ADAPTAT: adresa primita in enunt
    private static final String URL_DATE = "https://jsonplaceholder.typicode.com/todos?_limit=5";
    private static final int DIMENSIUNE_IMPLICITA = 20;

    // CERINTA TIP: SharedPreferences – numele "carnetelului" + cheile (constante = nu le scrii gresit)
    private static final String PREFS_NUME = "setari_aplicatie";
    private static final String CHEIE_NUME = "nume";
    private static final String CHEIE_DIMENSIUNE = "dimensiune";
    private static final String CHEIE_CULOARE = "culoare";
    private static final String CHEIE_DOAR_NEFINALIZATE = "doarNefinalizate";
    private static final String CHEIE_DESCHIDERI = "deschideri";

    private SarcinaDao dao;
    private final List<Sarcina> listaAfisata = new ArrayList<>();
    private SarcinaAdapter adapter;
    private TextView tvTitlu;

    // "carnetelul" aplicatiei – il deschidem o data in onCreate, inainte de orice citire
    private SharedPreferences prefs;

    // thread de fundal (pentru retea) + legatura cu thread-ul principal (pentru ecran)
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_CodirlaSorin), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // SharedPreferences: deschidem carnetelul INAINTE de orice prefs.getX(...)
        prefs = getSharedPreferences(PREFS_NUME, MODE_PRIVATE);

        // =============================================================
        // 1. ROOM + LISTA
        // =============================================================
        dao = AppDatabase.getDatabase(this).sarcinaDao();

        // CERINTA TIP: DATE SIMULATE (fara pagina de adaugare)
        // inseram doar daca tabela e goala, altfel s-ar dubla la fiecare pornire
        if (dao.count() == 0) {
            simuleazaDate();
        }

        ListView lvSarcini = findViewById(R.id.lvSarcini_CodirlaSorin);
        // VARIANTA SIMPLA (toString):
        //   ArrayAdapter<Sarcina> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaAfisata);
        adapter = new SarcinaAdapter(this, listaAfisata);
        lvSarcini.setAdapter(adapter);
        afiseaza(dao.getAll());

        // =============================================================
        // 2. CLICK / CLICK LUNG PE LISTA
        // =============================================================
        // CERINTA TIP: CLICK -> TOAST CU DETALII
        lvSarcini.setOnItemClickListener((parent, view, position, id) -> {
            Sarcina s = listaAfisata.get(position);
            String stare = getString(s.finalizata ? R.string.item_finalizata : R.string.item_in_lucru);
            Toast.makeText(this,
                    getString(R.string.toast_detalii, s.titlu, s.prioritate, s.durataOre, stare),
                    Toast.LENGTH_LONG).show();
        });

        // CERINTA TIP: CLICK LUNG -> STERGERE CU CONFIRMARE
        lvSarcini.setOnItemLongClickListener((parent, view, position, id) -> {
            Sarcina s = listaAfisata.get(position);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.dialog_titlu)
                    .setMessage(getString(R.string.dialog_mesaj, s.titlu))
                    .setPositiveButton(R.string.da, (dialog, which) -> {
                        dao.delete(s);
                        Toast.makeText(this, R.string.toast_stearsa, Toast.LENGTH_SHORT).show();
                        afiseaza(dao.getAll());
                    })
                    .setNegativeButton(R.string.nu, null)
                    .show();
            return true;   // true = click-ul lung a fost "consumat" (nu se mai declanseaza si click-ul normal)
        });

        // =============================================================
        // 3. SHAREDPREFERENCES
        // CERINTA TIP: SALVARE SETARI + APLICARE LA FIECARE PORNIRE
        // =============================================================
        tvTitlu = findViewById(R.id.tvTitlu_CodirlaSorin);
        EditText etNume = findViewById(R.id.etNume_CodirlaSorin);
        EditText etDimensiune = findViewById(R.id.etDimensiune_CodirlaSorin);

        // CITIRE: getX(cheie, valoareImplicita) – implicita vine daca nu s-a salvat nimic
        // completam campurile cu ce e deja salvat
        etNume.setText(prefs.getString(CHEIE_NUME, ""));
        etDimensiune.setText(String.valueOf(prefs.getInt(CHEIE_DIMENSIUNE, DIMENSIUNE_IMPLICITA)));
        aplicaSetari();

        Button btnSalveazaSetari = findViewById(R.id.btnSalveazaSetari_CodirlaSorin);
        btnSalveazaSetari.setOnClickListener(v -> {
            String nume = etNume.getText().toString().trim();
            int dimensiune;
            try {
                dimensiune = Integer.parseInt(etDimensiune.getText().toString().trim());
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.eroare_numar, Toast.LENGTH_SHORT).show();
                return;
            }
            // SALVARE: edit() -> putX(cheie, valoare) ... -> apply()
            prefs.edit()
                    .putString(CHEIE_NUME, nume)
                    .putInt(CHEIE_DIMENSIUNE, dimensiune)
                    .apply();
            Toast.makeText(this, R.string.toast_setari, Toast.LENGTH_SHORT).show();
            aplicaSetari();
        });

        // =============================================================
        // 4. OPERATII PE BAZA DE DATE (un buton = o metoda din DAO)
        // operatiile care SCHIMBA baza (insert/delete/update) -> apoi afiseaza(dao.getAll())
        // operatiile de SELECT -> afiseaza(rezultatul)
        // =============================================================
        EditText etText = findViewById(R.id.etText_CodirlaSorin);
        EditText etMin = findViewById(R.id.etMin_CodirlaSorin);
        EditText etMax = findViewById(R.id.etMax_CodirlaSorin);

        // CERINTA TIP: INSERARE (simulata)
        Button btnAdauga = findViewById(R.id.btnAdauga_CodirlaSorin);
        btnAdauga.setOnClickListener(v -> {
            dao.insert(new Sarcina(getString(R.string.sarcina_noua), 2, 1.5, false));
            Toast.makeText(this, R.string.toast_adaugata, Toast.LENGTH_SHORT).show();
            afiseaza(dao.getAll());
        });

        // CERINTA TIP: SELECTARE TOATE
        Button btnToate = findViewById(R.id.btnToate_CodirlaSorin);
        btnToate.setOnClickListener(v -> afiseaza(dao.getAll()));

        // CERINTA TIP: SELECTARE DUPA EGALITATE STRING
        Button btnDupaTitlu = findViewById(R.id.btnDupaTitlu_CodirlaSorin);
        btnDupaTitlu.setOnClickListener(v -> {
            String titlu = etText.getText().toString().trim();
            if (titlu.isEmpty()) {
                Toast.makeText(this, R.string.eroare_text, Toast.LENGTH_SHORT).show();
                return;
            }
            afiseaza(dao.getByTitlu(titlu));
        });

        // CERINTA TIP: SELECTARE DUPA INTERVAL (intregi)
        Button btnInterval = findViewById(R.id.btnInterval_CodirlaSorin);
        btnInterval.setOnClickListener(v -> {
            try {
                int min = Integer.parseInt(etMin.getText().toString().trim());
                int max = Integer.parseInt(etMax.getText().toString().trim());
                afiseaza(dao.getByPrioritate(min, max));
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.eroare_numar, Toast.LENGTH_SHORT).show();
            }
        });

        // CERINTA TIP: STERGERE DUPA PRAG (mai mare decat)
        Button btnSterge = findViewById(R.id.btnSterge_CodirlaSorin);
        btnSterge.setOnClickListener(v -> {
            try {
                double prag = Double.parseDouble(etMin.getText().toString().trim().replace(',', '.'));
                int sterse = dao.deleteMaiLungiDecat(prag);
                Toast.makeText(this, getString(R.string.toast_sterse, sterse), Toast.LENGTH_SHORT).show();
                afiseaza(dao.getAll());
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.eroare_numar, Toast.LENGTH_SHORT).show();
            }
        });

        // CERINTA TIP: INCREMENTARE PENTRU TEXT CARE INCEPE CU LITERA
        Button btnCreste = findViewById(R.id.btnCreste_CodirlaSorin);
        btnCreste.setOnClickListener(v -> {
            String litera = etText.getText().toString().trim();
            if (litera.isEmpty()) {
                Toast.makeText(this, R.string.eroare_text, Toast.LENGTH_SHORT).show();
                return;
            }
            int modificate = dao.crestePrioritate(litera);
            Toast.makeText(this, getString(R.string.toast_modificate, modificate), Toast.LENGTH_SHORT).show();
            afiseaza(dao.getAll());
        });

        // =============================================================
        // 5. DATE DIN INTERNET
        // CERINTA TIP: DESCARCARE + PARSARE JSON IN FUNDAL + SALVARE IN ROOM
        // reteaua -> in executor.execute(...)  |  ecranul -> DOAR in handler.post(...)
        // =============================================================
        Button btnImport = findViewById(R.id.btnImport_CodirlaSorin);
        btnImport.setOnClickListener(v -> {
            btnImport.setEnabled(false);

            executor.execute(() -> {
                try {
                    String json = downloadText(URL_DATE);
                    List<Sarcina> importate = parsareJsonLista(json);
                    // lista "ingropata" { "cheie": [ ... ] }:  parsareJsonListaInObiect(json, "cheie")
                    // pentru XML:  parsareXml(text)
                    dao.insertAll(importate);
                    List<Sarcina> toate = dao.getAll();

                    handler.post(() -> {
                        afiseaza(toate);
                        Toast.makeText(this, getString(R.string.toast_importate, importate.size()),
                                Toast.LENGTH_SHORT).show();
                        btnImport.setEnabled(true);
                    });
                } catch (Exception e) {
                    handler.post(() -> {
                        Toast.makeText(this, getString(R.string.eroare_import, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                        btnImport.setEnabled(true);
                    });
                }
            });
        });
    }

    // CERINTA TIP: APLICARE SETARI (citire din SharedPreferences -> pe ecran)
    private void aplicaSetari() {
        String nume = prefs.getString(CHEIE_NUME, "");
        if (nume.isEmpty()) {
            nume = getString(R.string.nume_implicit);
        }
        int dimensiune = prefs.getInt(CHEIE_DIMENSIUNE, DIMENSIUNE_IMPLICITA);

        tvTitlu.setText(getString(R.string.titlu_format, nume));
        tvTitlu.setTextSize(TypedValue.COMPLEX_UNIT_SP, dimensiune);
    }

    // schimba continutul ListView-ului: golim lista, punem rezultatul, redesenam
    private void afiseaza(List<Sarcina> rezultat) {
        listaAfisata.clear();
        listaAfisata.addAll(rezultat);
        adapter.notifyDataSetChanged();
    }

    // DE ADAPTAT: obiecte potrivite pentru testarea fiecarui buton
    private void simuleazaDate() {
        dao.insert(new Sarcina("Teme DAM", 3, 2.0, false));
        dao.insert(new Sarcina("Tura de seară", 2, 8.0, true));
        dao.insert(new Sarcina("Cumpărături", 1, 0.5, true));
        dao.insert(new Sarcina("Proiect licență", 5, 10.0, false));
        dao.insert(new Sarcina("Pregătire test", 4, 3.5, false));
        dao.insert(new Sarcina("Curățenie", 1, 1.5, false));
    }

    // =================================================================
    // 6. EXEMPLE SUPLIMENTARE
    // Metode gata scrise, NEFOLOSITE in aceasta aplicatie (doar de copiat).
    // Primesc butoanele/campurile ca parametri, deci le folosesti asa in onCreate:
    //   exempluButonStatistica(findViewById(R.id.btnStatistica_NumePrenume));
    // sau copiezi doar continutul lor in onCreate.
    // =================================================================

    // CERINTA TIP: BUTON STATISTICA (Toast cu o valoare calculata: medie / suma / numar)
    private void exempluButonStatistica(Button buton) {
        buton.setOnClickListener(v -> {
            if (dao.count() == 0) {
                Toast.makeText(this, R.string.toast_nicio_sarcina, Toast.LENGTH_SHORT).show();
                return;
            }
            double media = dao.mediaDurata();
            // alte variante: dao.totalOre(), dao.sumaPrioritateOriDurata(), dao.countFinalizate()
            Toast.makeText(this, getString(R.string.toast_medie, media), Toast.LENGTH_LONG).show();
        });
    }

    // CERINTA TIP: SELECTARE INTERVAL CU ZECIMALE (parseDouble + parametri double)
    private void exempluIntervalZecimal(Button buton, EditText etMin, EditText etMax) {
        buton.setOnClickListener(v -> {
            try {
                double min = Double.parseDouble(etMin.getText().toString().trim().replace(',', '.'));
                double max = Double.parseDouble(etMax.getText().toString().trim().replace(',', '.'));
                afiseaza(dao.getByDurata(min, max));
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.eroare_numar, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // CERINTA TIP: STERGERE SUB PRAG INTREG (parseInt + "<")
    private void exempluStergereSubPrag(Button buton, EditText etPrag) {
        buton.setOnClickListener(v -> {
            try {
                int prag = Integer.parseInt(etPrag.getText().toString().trim());
                int sterse = dao.deletePrioritateMaiMica(prag);
                Toast.makeText(this, getString(R.string.toast_sterse, sterse), Toast.LENGTH_SHORT).show();
                afiseaza(dao.getAll());
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.eroare_numar, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // CERINTA TIP: MODIFICARE PROCENTUALA DUPA LITERA (reducere 10% = 0.9 ; scumpire 20% = 1.2)
    private void exempluModificareProcent(Button buton, EditText etLitera) {
        buton.setOnClickListener(v -> {
            String litera = etLitera.getText().toString().trim();
            if (litera.isEmpty()) {
                Toast.makeText(this, R.string.eroare_text, Toast.LENGTH_SHORT).show();
                return;
            }
            int modificate = dao.modificaDurataProcent(litera, 0.9);
            Toast.makeText(this, getString(R.string.toast_modificate, modificate), Toast.LENGTH_SHORT).show();
            afiseaza(dao.getAll());
        });
    }

    // CERINTA TIP: CEL MAI MARE / CEL MAI MIC ELEMENT (un singur obiect, poate fi null)
    private void exempluCeaMaiLunga(Button buton) {
        buton.setOnClickListener(v -> {
            Sarcina s = dao.getCeaMaiLunga();
            if (s == null) {
                Toast.makeText(this, R.string.toast_nicio_sarcina, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, getString(R.string.toast_cea_mai_lunga, s.titlu, s.durataOre),
                    Toast.LENGTH_LONG).show();
        });
    }

    // CERINTA TIP: FILTRU SALVAT IN SHAREDPREFERENCES (CheckBox / Switch) + APLICAT LA PORNIRE
    // CompoundButton = merge si cu CheckBox, si cu Switch
    // apelezi in onCreate DUPA crearea adapter-ului
    private void exempluFiltruSalvat(CompoundButton cbFiltru, Button btnSalveaza) {
        cbFiltru.setChecked(prefs.getBoolean(CHEIE_DOAR_NEFINALIZATE, false));
        aplicaFiltruSalvat();

        btnSalveaza.setOnClickListener(v -> {
            prefs.edit().putBoolean(CHEIE_DOAR_NEFINALIZATE, cbFiltru.isChecked()).apply();
            Toast.makeText(this, R.string.toast_setari, Toast.LENGTH_SHORT).show();
            aplicaFiltruSalvat();
        });
    }

    private void aplicaFiltruSalvat() {
        boolean doarNefinalizate = prefs.getBoolean(CHEIE_DOAR_NEFINALIZATE, false);
        afiseaza(doarNefinalizate ? dao.getNefinalizate() : dao.getAll());
    }

    // CERINTA TIP: NUMAR DE DESCHIDERI ALE APLICATIEI (SharedPreferences)
    // apelezi O SINGURA DATA in onCreate
    private void exempluNumarDeschideri(TextView tvInfo) {
        int deschideri = prefs.getInt(CHEIE_DESCHIDERI, 0) + 1;      // citesti, aduni 1
        prefs.edit().putInt(CHEIE_DESCHIDERI, deschideri).apply();  // salvezi la loc
        tvInfo.setText(getString(R.string.text_deschideri, deschideri));
    }

    // CERINTA TIP: CULOARE TEXT ALEASA (Spinner) + SALVATA + APLICATA LA PORNIRE
    // in strings.xml: <string-array name="culori"><item>Negru</item><item>Albastru</item><item>Rosu</item></string-array>
    // in XML: <Spinner ... android:entries="@array/culori" />
    // apelezi in onCreate; culorile din vector sunt in ACEEASI ordine ca in string-array
    private void exempluCuloareSalvata(Spinner spCuloare, Button btnSalveaza) {
        int[] culori = {Color.BLACK, Color.BLUE, Color.RED};

        // la pornire: Spinner-ul revine la culoarea salvata + o aplicam pe titlu
        int culoareSalvata = prefs.getInt(CHEIE_CULOARE, Color.BLACK);
        for (int i = 0; i < culori.length; i++) {
            if (culori[i] == culoareSalvata) {
                spCuloare.setSelection(i);
            }
        }
        tvTitlu.setTextColor(culoareSalvata);

        btnSalveaza.setOnClickListener(v -> {
            int culoare = culori[spCuloare.getSelectedItemPosition()];
            prefs.edit().putInt(CHEIE_CULOARE, culoare).apply();
            tvTitlu.setTextColor(culoare);
            Toast.makeText(this, R.string.toast_setari, Toast.LENGTH_SHORT).show();
        });
    }

    // CERINTA TIP: RESETARE SETARI (stergere SharedPreferences)
    private void exempluResetSetari(Button buton, EditText etNume, EditText etDimensiune) {
        buton.setOnClickListener(v -> {
            prefs.edit().clear().apply();     // o singura cheie: prefs.edit().remove(CHEIE_NUME).apply();
            etNume.setText("");
            etDimensiune.setText(String.valueOf(DIMENSIUNE_IMPLICITA));
            aplicaSetari();
        });
    }

    // CERINTA TIP: CLICK LUNG -> MODIFICARE DIRECTA IN ROOM (fara formular)
    private void exempluClickLungInverseaza(ListView lv) {
        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            Sarcina s = listaAfisata.get(position);
            dao.inverseazaFinalizata(s.id);
            afiseaza(dao.getAll());
            return true;
        });
    }

    // CERINTA TIP: DESCARCARE IMAGINE IN IMAGEVIEW (fundal + handler)
    private void exempluDescarcaImagine(Button buton, ImageView ivImagine, String url) {
        buton.setOnClickListener(v -> executor.execute(() -> {
            try {
                Bitmap imagine = downloadImage(url);
                handler.post(() -> ivImagine.setImageBitmap(imagine));
            } catch (Exception e) {
                handler.post(() -> Toast.makeText(this, getString(R.string.eroare_import, e.getMessage()),
                        Toast.LENGTH_LONG).show());
            }
        }));
    }

    // CERINTA TIP: IMPORT XML DIN INTERNET (fundal + parsare XML + Room)
    private void exempluImportXml(Button buton, String url) {
        buton.setOnClickListener(v -> executor.execute(() -> {
            try {
                String xml = downloadText(url);
                List<Sarcina> importate = parsareXml(xml);
                dao.insertAll(importate);
                List<Sarcina> toate = dao.getAll();
                handler.post(() -> {
                    afiseaza(toate);
                    Toast.makeText(this, getString(R.string.toast_importate, importate.size()),
                            Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                handler.post(() -> Toast.makeText(this, getString(R.string.eroare_import, e.getMessage()),
                        Toast.LENGTH_LONG).show());
            }
        }));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // =================================================================
    // 7. METODE PENTRU RETEA (Lab 07 + Lab 09) – direct in activitate
    // ATENTIE: metodele de DESCARCARE se apeleaza DOAR pe thread de fundal:
    //   executor.execute(() -> { ... downloadText(URL) ... });
    // si rezultatul se pune pe ecran DOAR in handler.post(() -> { ... });
    // In AndroidManifest.xml, deasupra lui <application>:
    //   <uses-permission android:name="android.permission.INTERNET" />
    // =================================================================

    // CERINTA TIP: DESCARCARE TEXT (JSON / XML / orice text)
    private String downloadText(String urlString) throws Exception {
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
    private Bitmap downloadImage(String urlString) throws Exception {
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
    private List<Sarcina> parsareJsonLista(String json) throws JSONException {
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
    private Sarcina parsareJsonObiect(String json) throws JSONException {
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
    private List<Sarcina> parsareJsonListaInObiect(String json, String cheieLista) throws JSONException {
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
    private List<Sarcina> parsareXml(String xml) throws Exception {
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