package ro.ase.dam_subiect1;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

// =====================================================================
// DATABASE = leaga totul si iti da DAO-ul.
// La test: schimbi doar entities = {...}, numele fisierului ("sarcini_db")
// si metoda abstracta care intoarce DAO-ul.
// Folosire in activitate:
//   SarcinaDao dao = AppDatabase.getDatabase(this).sarcinaDao();
// =====================================================================
@Database(entities = {Sarcina.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    // Singleton: o singura baza de date pentru toata aplicatia.
    private static AppDatabase INSTANCE;

    public static AppDatabase getDatabase(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "sarcini_db")
                    // daca schimbi campurile si cresti version -> baza se recreeaza (fara crash)
                    .fallbackToDestructiveMigration()
                    // permite apeluri DAO direct din click-uri (ca in slide-ul profesorului)
                    .allowMainThreadQueries()
                    .build();
        }
        return INSTANCE;
    }

    public abstract SarcinaDao sarcinaDao();
}