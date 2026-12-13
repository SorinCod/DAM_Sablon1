package ro.ase.dam_subiect1;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

// =====================================================================
// DAO = lista de operatii pe tabela. Room scrie singur implementarea.
// REGULA: parametrul metodei se scrie in SQL cu ":" in fata, ACELASI nume.
//   List<Sarcina> getByTitlu(String titlu)  ->  WHERE titlu = :titlu
// Tipuri intoarse:
//   List<Sarcina> = mai multe randuri | Sarcina = un rand (sau null)
//   int (la DELETE/UPDATE) = cate randuri au fost afectate (bun pentru Toast)
//   long (la @Insert) = id-ul generat
// Cauta cu Ctrl+F dupa "CERINTA TIP".
// =====================================================================
@Dao
public interface SarcinaDao {

    // =================================================================
    // CERINTA TIP: INSERARE
    // =================================================================
    @Insert
    long insert(Sarcina sarcina);

    @Insert
    void insertAll(List<Sarcina> sarcini);

    // =================================================================
    // CERINTA TIP: SELECTARE TOATE (+ sortare)
    // =================================================================
    @Query("SELECT * FROM sarcini")
    List<Sarcina> getAll();

    // ORDER BY coloana ASC (crescator) / DESC (descrescator)
    @Query("SELECT * FROM sarcini ORDER BY prioritate DESC")
    List<Sarcina> getAllDupaPrioritateDesc();

    @Query("SELECT * FROM sarcini ORDER BY titlu ASC")
    List<Sarcina> getAllAlfabetic();

    // primele N (ex. "cele mai lungi 3 sarcini")
    @Query("SELECT * FROM sarcini ORDER BY durataOre DESC LIMIT :n")
    List<Sarcina> getPrimeleCeleMaiLungi(int n);

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA ID (un singur obiect)
    // =================================================================
    @Query("SELECT * FROM sarcini WHERE id = :id")
    Sarcina getById(int id);

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA UN ATRIBUT STRING
    // || = lipire de texte in SQL ; % = "orice"
    // LIKE nu tine cont de litere mari/mici
    // =================================================================
    // egal cu textul primit
    @Query("SELECT * FROM sarcini WHERE titlu = :titlu")
    List<Sarcina> getByTitlu(String titlu);

    // incepe cu textul / litera primita
    @Query("SELECT * FROM sarcini WHERE titlu LIKE :text || '%'")
    List<Sarcina> getTitluIncepeCu(String text);

    // contine textul primit
    @Query("SELECT * FROM sarcini WHERE titlu LIKE '%' || :text || '%'")
    List<Sarcina> getTitluContine(String text);

    // se termina cu textul primit
    @Query("SELECT * FROM sarcini WHERE titlu LIKE '%' || :text")
    List<Sarcina> getTitluSeTerminaCu(String text);

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA INTERVAL / COMPARATII NUMERICE
    // =================================================================
    // intre min si max (INCLUSIV)
    @Query("SELECT * FROM sarcini WHERE prioritate BETWEEN :min AND :max")
    List<Sarcina> getByPrioritate(int min, int max);

    // mai mare decat
    @Query("SELECT * FROM sarcini WHERE prioritate > :valoare")
    List<Sarcina> getPrioritateMaiMare(int valoare);

    // mai mic decat (pentru double)
    @Query("SELECT * FROM sarcini WHERE durataOre < :valoare")
    List<Sarcina> getDurataMaiMica(double valoare);

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA BOOLEAN / CONDITII COMBINATE
    // boolean in SQL: true = 1, false = 0
    // =================================================================
    @Query("SELECT * FROM sarcini WHERE finalizata = 1")
    List<Sarcina> getFinalizate();

    @Query("SELECT * FROM sarcini WHERE finalizata = 0")
    List<Sarcina> getNefinalizate();

    // AND = ambele conditii ; OR = macar una
    @Query("SELECT * FROM sarcini WHERE prioritate >= :min AND finalizata = 0")
    List<Sarcina> getImportanteNefinalizate(int min);

    // =================================================================
    // CERINTA TIP: STATISTICI (COUNT / AVG / SUM / MAX / MIN)
    // =================================================================
    @Query("SELECT COUNT(*) FROM sarcini")
    int count();

    @Query("SELECT COUNT(*) FROM sarcini WHERE finalizata = 1")
    int countFinalizate();

    @Query("SELECT AVG(durataOre) FROM sarcini")
    double mediaDurata();

    @Query("SELECT SUM(durataOre) FROM sarcini")
    double totalOre();

    @Query("SELECT MAX(prioritate) FROM sarcini")
    int prioritateMaxima();

    @Query("SELECT MIN(durataOre) FROM sarcini")
    double durataMinima();

    // =================================================================
    // CERINTA TIP: STERGERE
    // intoarce int = cate randuri au fost sterse
    // =================================================================
    // dupa prag: mai mare decat
    @Query("DELETE FROM sarcini WHERE durataOre > :prag")
    int deleteMaiLungiDecat(double prag);

    // dupa prag: mai mic decat
    @Query("DELETE FROM sarcini WHERE durataOre < :prag")
    int deleteMaiScurteDecat(double prag);

    @Query("DELETE FROM sarcini WHERE id = :id")
    int deleteById(int id);

    @Query("DELETE FROM sarcini WHERE titlu = :titlu")
    int deleteByTitlu(String titlu);

    @Query("DELETE FROM sarcini WHERE finalizata = 1")
    int deleteFinalizate();

    @Query("DELETE FROM sarcini")
    int deleteAll();

    // stergere dupa obiect (foloseste id-ul obiectului)
    @Delete
    int delete(Sarcina sarcina);

    // =================================================================
    // CERINTA TIP: MODIFICARE (UPDATE)
    // intoarce int = cate randuri au fost modificate
    // =================================================================
    // +1 pentru cele al caror text INCEPE cu litera primita
    @Query("UPDATE sarcini SET prioritate = prioritate + 1 WHERE titlu LIKE :litera || '%'")
    int crestePrioritate(String litera);

    // -1 pentru cele al caror text incepe cu litera primita
    @Query("UPDATE sarcini SET prioritate = prioritate - 1 WHERE titlu LIKE :litera || '%'")
    int scadePrioritate(String litera);

    // setare valoare fixa dupa id
    @Query("UPDATE sarcini SET finalizata = 1 WHERE id = :id")
    int marcheazaFinalizata(int id);

    // inmultire pentru cele peste un prag
    @Query("UPDATE sarcini SET durataOre = durataOre * 2 WHERE durataOre > :prag")
    int dubleazaDurataPestePrag(double prag);

    // modificare dupa obiect (toate campurile, dupa id)
    @Update
    int update(Sarcina sarcina);
}