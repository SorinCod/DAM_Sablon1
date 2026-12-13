package ro.ase.dam_subiect1;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

// =====================================================================
// ENTITY = clasa care devine TABELA in baza de date.
// - fiecare camp = o coloana (cu acelasi nume)
// - fiecare obiect = un rand
// La test: schimbi numele clasei, tableName si campurile dupa enunt.
// =====================================================================
@Entity(tableName = "sarcini")
public class Sarcina {

    // Cheia primara, generata automat de baza de date (1, 2, 3...).
    // La un obiect nou ramane 0, Room ii pune valoarea la insert.
    @PrimaryKey(autoGenerate = true)
    public int id;

    // Coloanele tabelei. Tipuri: String -> TEXT, int -> INTEGER,
    // double -> REAL, boolean -> INTEGER (0 / 1).
    // Daca enuntul cere alt nume de coloana decat campul:
    //   @ColumnInfo(name = "nume_coloana") public String titlu;
    public String titlu;
    public int prioritate;
    public double durataOre;
    public boolean finalizata;

    // Constructorul GOL: il foloseste Room cand reface obiectul din tabela.
    public Sarcina() {
    }

    // Constructorul TAU (fara id). @Ignore = Room nu il foloseste,
    // altfel Room nu stie pe care dintre cei doi constructori sa il aleaga.
    @Ignore
    public Sarcina(String titlu, int prioritate, double durataOre, boolean finalizata) {
        this.titlu = titlu;
        this.prioritate = prioritate;
        this.durataOre = durataOre;
        this.finalizata = finalizata;
    }

    // Ce apare pe un rand din ListView cand folosesti ArrayAdapter simplu.
    @NonNull
    @Override
    public String toString() {
        return id + ". " + titlu
                + " | prioritate " + prioritate
                + " | " + durataOre + " ore"
                + (finalizata ? " | finalizată" : " | în lucru");
    }
}