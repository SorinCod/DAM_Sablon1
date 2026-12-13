package ro.ase.dam_subiect1;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

// =====================================================================
// CERINTA TIP: ADAPTER PERSONALIZAT (BaseAdapter + layout propriu + ViewHolder)
// Folosire in activitate:
//   adapter = new SarcinaAdapter(this, listaAfisata);
//   lv.setAdapter(adapter);
//   ... dupa orice schimbare a listei: adapter.notifyDataSetChanged();
// Adapterul tine o REFERINTA la lista din activitate (nu o copie).
// =====================================================================
public class SarcinaAdapter extends BaseAdapter {

    private final Context context;
    private final List<Sarcina> sarcini;

    public SarcinaAdapter(Context context, List<Sarcina> sarcini) {
        this.context = context;
        this.sarcini = sarcini;
    }

    // cate randuri are lista
    @Override
    public int getCount() {
        return sarcini.size();
    }

    // obiectul de pe pozitia data
    @Override
    public Sarcina getItem(int position) {
        return sarcini.get(position);
    }

    @Override
    public long getItemId(int position) {
        return sarcini.get(position).id;
    }

    // construieste (sau refoloseste) randul pentru pozitia data
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            // prima data: "umflam" layout-ul randului si tinem minte TextView-urile
            convertView = LayoutInflater.from(context).inflate(R.layout.item_sarcina, parent, false);
            holder = new ViewHolder();
            holder.tvTitlu = convertView.findViewById(R.id.tvItemTitlu_CodirlaSorin);
            holder.tvPrioritate = convertView.findViewById(R.id.tvItemPrioritate_CodirlaSorin);
            holder.tvDurata = convertView.findViewById(R.id.tvItemDurata_CodirlaSorin);
            holder.tvStare = convertView.findViewById(R.id.tvItemStare_CodirlaSorin);
            convertView.setTag(holder);
        } else {
            // randul e refolosit (a iesit din ecran la scroll): luam TextView-urile tinute minte
            holder = (ViewHolder) convertView.getTag();
        }

        Sarcina s = sarcini.get(position);

        // in adapter textele se iau prin context.getString(...)
        holder.tvTitlu.setText(s.titlu);
        holder.tvPrioritate.setText(context.getString(R.string.item_prioritate, s.prioritate));
        holder.tvDurata.setText(context.getString(R.string.item_durata, s.durataOre));
        holder.tvStare.setText(s.finalizata ? R.string.item_finalizata : R.string.item_in_lucru);

        // CERINTA TIP: EVIDENTIERE RAND DUPA O CONDITIE
        // ATENTIE: pune MEREU si ramura else, altfel randurile refolosite raman colorate gresit.
        if (s.finalizata) {
            convertView.setBackgroundColor(ContextCompat.getColor(context, R.color.verde_deschis));
        } else if (s.prioritate >= 4) {
            convertView.setBackgroundColor(ContextCompat.getColor(context, R.color.rosu_deschis));
        } else {
            convertView.setBackgroundColor(Color.TRANSPARENT);
        }

        // VARIANTA: colorare TEXT in loc de fundal
        // holder.tvTitlu.setTextColor(s.finalizata ? Color.GRAY : Color.BLACK);

        return convertView;
    }

    // tine minte TextView-urile unui rand (nu le mai cautam cu findViewById la fiecare scroll)
    static class ViewHolder {
        TextView tvTitlu;
        TextView tvPrioritate;
        TextView tvDurata;
        TextView tvStare;
    }
}