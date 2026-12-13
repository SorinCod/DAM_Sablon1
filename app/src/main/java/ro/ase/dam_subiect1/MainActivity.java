package ro.ase.dam_subiect1;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// =====================================================================
// MAIN ACTIVITY - SABLON PENTRU TEST
// Structura:
//   1. Room: dao + date simulate + ListView cu adapter + afiseaza(...)
//   2. Click / click lung pe lista
//   3. SharedPreferences (SetariUtils)
//   4. Butoane cu operatii pe baza de date (fiecare: dao.ceva() -> afiseaza(...))
//   5. Date din internet (ReteaUtils + ExecutorService + Handler)
//   6. EXEMPLE SUPLIMENTARE (metode gata scrise, de copiat la nevoie)
// Cauta cu Ctrl+F dupa "CERINTA TIP".
// =====================================================================
public class MainActivity extends AppCompatActivity {

    // DE ADAPTAT: adresa primita in enunt
    private static final String URL_DATE = "https://jsonplaceholder.typicode.com/todos?_limit=5";
    private static final int DIMENSIUNE_IMPLICITA = 20;
    private static final String CHEIE_DOAR_NEFINALIZATE = "doarNefinalizate";

    private SarcinaDao dao;
    private final List<Sarcina> listaAfisata = new ArrayList<>();
    private SarcinaAdapter adapter;
    private TextView tvTitlu;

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

        // completam campurile cu ce e deja salvat
        etNume.setText(SetariUtils.citesteString(this, SetariUtils.CHEIE_NUME, ""));
        etDimensiune.setText(String.valueOf(
                SetariUtils.citesteInt(this, SetariUtils.CHEIE_DIMENSIUNE, DIMENSIUNE_IMPLICITA)));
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
            SetariUtils.salveazaString(this, SetariUtils.CHEIE_NUME, nume);
            SetariUtils.salveazaInt(this, SetariUtils.CHEIE_DIMENSIUNE, dimensiune);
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
                    String json = ReteaUtils.downloadText(URL_DATE);
                    List<Sarcina> importate = ReteaUtils.parsareJsonLista(json);
                    // lista "ingropata" { "cheie": [ ... ] }:  ReteaUtils.parsareJsonListaInObiect(json, "cheie")
                    // pentru XML:  ReteaUtils.parsareXml(text)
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
        String nume = SetariUtils.citesteString(this, SetariUtils.CHEIE_NUME, "");
        if (nume.isEmpty()) {
            nume = getString(R.string.nume_implicit);
        }
        int dimensiune = SetariUtils.citesteInt(this, SetariUtils.CHEIE_DIMENSIUNE, DIMENSIUNE_IMPLICITA);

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
        cbFiltru.setChecked(SetariUtils.citesteBoolean(this, CHEIE_DOAR_NEFINALIZATE, false));
        aplicaFiltruSalvat();

        btnSalveaza.setOnClickListener(v -> {
            SetariUtils.salveazaBoolean(this, CHEIE_DOAR_NEFINALIZATE, cbFiltru.isChecked());
            Toast.makeText(this, R.string.toast_setari, Toast.LENGTH_SHORT).show();
            aplicaFiltruSalvat();
        });
    }

    private void aplicaFiltruSalvat() {
        boolean doarNefinalizate = SetariUtils.citesteBoolean(this, CHEIE_DOAR_NEFINALIZATE, false);
        afiseaza(doarNefinalizate ? dao.getNefinalizate() : dao.getAll());
    }

    // CERINTA TIP: NUMAR DE DESCHIDERI ALE APLICATIEI (SharedPreferences)
    // apelezi O SINGURA DATA in onCreate
    private void exempluNumarDeschideri(TextView tvInfo) {
        int deschideri = SetariUtils.incrementeazaDeschideri(this);
        tvInfo.setText(getString(R.string.text_deschideri, deschideri));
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
                Bitmap imagine = ReteaUtils.downloadImage(url);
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
                String xml = ReteaUtils.downloadText(url);
                List<Sarcina> importate = ReteaUtils.parsareXml(xml);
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
}