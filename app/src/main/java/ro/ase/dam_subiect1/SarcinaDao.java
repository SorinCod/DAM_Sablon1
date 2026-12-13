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
// ATENTIE la tipul parametrilor: int pentru coloane intregi, double pentru zecimale.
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

    // filtrat + sortat
    @Query("SELECT * FROM sarcini WHERE finalizata = 0 ORDER BY prioritate DESC")
    List<Sarcina> getNefinalizateDupaPrioritate();

    // =================================================================
    // CERINTA TIP: SELECTARE UN SINGUR OBIECT (dupa id / cel mai mare / cel mai mic)
    // intoarce null daca nu exista -> verifica if (s == null)
    // =================================================================
    @Query("SELECT * FROM sarcini WHERE id = :id")
    Sarcina getById(int id);

    // cea mai mare valoare (ASC in loc de DESC = cea mai mica)
    @Query("SELECT * FROM sarcini ORDER BY durataOre DESC LIMIT 1")
    Sarcina getCeaMaiLunga();

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA UN ATRIBUT STRING
    // || = lipire de texte in SQL ; % = "orice"
    // LIKE nu tine cont de litere mari/mici ; "=" tine cont
    // =================================================================
    // egal cu textul primit (exact)
    @Query("SELECT * FROM sarcini WHERE titlu = :titlu")
    List<Sarcina> getByTitlu(String titlu);

    // egal, fara sa conteze literele mari/mici
    @Query("SELECT * FROM sarcini WHERE LOWER(titlu) = LOWER(:titlu)")
    List<Sarcina> getByTitluIgnoreCase(String titlu);

    // incepe cu textul / litera primita
    @Query("SELECT * FROM sarcini WHERE titlu LIKE :text || '%'")
    List<Sarcina> getTitluIncepeCu(String text);

    // contine textul primit
    @Query("SELECT * FROM sarcini WHERE titlu LIKE '%' || :text || '%'")
    List<Sarcina> getTitluContine(String text);

    // NU contine textul primit
    @Query("SELECT * FROM sarcini WHERE titlu NOT LIKE '%' || :text || '%'")
    List<Sarcina> getTitluNuContine(String text);

    // se termina cu textul primit
    @Query("SELECT * FROM sarcini WHERE titlu LIKE '%' || :text")
    List<Sarcina> getTitluSeTerminaCu(String text);

    // textul are minim N caractere
    @Query("SELECT * FROM sarcini WHERE LENGTH(titlu) >= :n")
    List<Sarcina> getTitluLungimeMinima(int n);

    // =================================================================
    // CERINTA TIP: SELECTARE DUPA INTERVAL / COMPARATII NUMERICE
    // =================================================================
    // intregi: intre min si max (INCLUSIV)
    @Query("SELECT * FROM sarcini WHERE prioritate BETWEEN :min AND :max")
    List<Sarcina> getByPrioritate(int min, int max);

    // zecimale: intre min si max (INCLUSIV) -> parametri double, parseDouble in activitate
    @Query("SELECT * FROM sarcini WHERE durataOre BETWEEN :min AND :max")
    List<Sarcina> getByDurata(double min, double max);

    // interval STRICT (fara capete)
    @Query("SELECT * FROM sarcini WHERE prioritate > :min AND prioritate < :max")
    List<Sarcina> getPrioritateStrictIntre(int min, int max);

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

    // boolean primit ca parametru (ex. din CheckBox)
    @Query("SELECT * FROM sarcini WHERE finalizata = :finalizata")
    List<Sarcina> getByFinalizata(boolean finalizata);

    // AND = ambele conditii
    @Query("SELECT * FROM sarcini WHERE prioritate >= :min AND finalizata = 0")
    List<Sarcina> getImportanteNefinalizate(int min);

    // OR = macar una dintre conditii
    @Query("SELECT * FROM sarcini WHERE prioritate >= :prioritateMin OR durataOre >= :durataMin")
    List<Sarcina> getUrgenteSauLungi(int prioritateMin, double durataMin);

    // =================================================================
    // CERINTA TIP: STATISTICI (COUNT / AVG / SUM / MAX / MIN)
    // pe tabela goala AVG/SUM dau 0 -> verifica dao.count() inainte
    // =================================================================
    @Query("SELECT COUNT(*) FROM sarcini")
    int count();

    @Query("SELECT COUNT(*) FROM sarcini WHERE finalizata = 1")
    int countFinalizate();

    // numarare cu conditie primita
    @Query("SELECT COUNT(*) FROM sarcini WHERE prioritate > :valoare")
    int countPrioritateMaiMare(int valoare);

    @Query("SELECT AVG(durataOre) FROM sarcini")
    double mediaDurata();

    // medie cu conditie
    @Query("SELECT AVG(durataOre) FROM sarcini WHERE finalizata = 1")
    double mediaDurataFinalizate();

    @Query("SELECT SUM(durataOre) FROM sarcini")
    double totalOre();

    // suma unui PRODUS de coloane (ex. valoare stoc = SUM(pret * cantitate))
    @Query("SELECT SUM(prioritate * durataOre) FROM sarcini")
    double sumaPrioritateOriDurata();

    @Query("SELECT MAX(prioritate) FROM sarcini")
    int prioritateMaxima();

    @Query("SELECT MIN(durataOre) FROM sarcini")
    double durataMinima();

    // =================================================================
    // CERINTA TIP: STERGERE
    // intoarce int = cate randuri au fost sterse
    // =================================================================
    // dupa prag zecimal: mai mare decat
    @Query("DELETE FROM sarcini WHERE durataOre > :prag")
    int deleteMaiLungiDecat(double prag);

    // dupa prag zecimal: mai mic decat
    @Query("DELETE FROM sarcini WHERE durataOre < :prag")
    int deleteMaiScurteDecat(double prag);

    // dupa prag INTREG: mai mic decat (ex. "stoc mic": cantitate < prag)
    @Query("DELETE FROM sarcini WHERE prioritate < :prag")
    int deletePrioritateMaiMica(int prag);

    // dupa interval
    @Query("DELETE FROM sarcini WHERE durataOre BETWEEN :min AND :max")
    int deleteDurataIntre(double min, double max);

    // dupa litera de inceput
    @Query("DELETE FROM sarcini WHERE titlu LIKE :litera || '%'")
    int deleteTitluIncepeCu(String litera);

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

    // PROCENT dupa litera: reducere 10% -> factor 0.9 ; scumpire 20% -> factor 1.2
    @Query("UPDATE sarcini SET durataOre = durataOre * :factor WHERE titlu LIKE :litera || '%'")
    int modificaDurataProcent(String litera, double factor);

    // aduna o valoare primita, pentru cele sub un prag
    @Query("UPDATE sarcini SET prioritate = prioritate + :valoare WHERE prioritate < :prag")
    int adunaLaPrioritate(int valoare, int prag);

    // inmultire pentru cele peste un prag
    @Query("UPDATE sarcini SET durataOre = durataOre * 2 WHERE durataOre > :prag")
    int dubleazaDurataPestePrag(double prag);

    // setare valoare fixa dupa id
    @Query("UPDATE sarcini SET finalizata = 1 WHERE id = :id")
    int marcheazaFinalizata(int id);

    // setare boolean pentru cele care incep cu litera
    @Query("UPDATE sarcini SET finalizata = 1 WHERE titlu LIKE :litera || '%'")
    int marcheazaFinalizateDupaLitera(String litera);

    // inversare boolean (true <-> false)
    @Query("UPDATE sarcini SET finalizata = 1 - finalizata WHERE id = :id")
    int inverseazaFinalizata(int id);

    // schimbare text dupa id
    @Query("UPDATE sarcini SET titlu = :titluNou WHERE id = :id")
    int schimbaTitlu(int id, String titluNou);

    // modificare dupa obiect (toate campurile, dupa id)
    @Update
    int update(Sarcina sarcina);
}