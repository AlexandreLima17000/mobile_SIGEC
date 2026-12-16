package com.example.mobilesigec.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.CompoundButtonCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mobilesigec.R;
import com.example.mobilesigec.model.UtensilioModelo;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.List;

public class UtensilioAdapter extends RecyclerView.Adapter<UtensilioAdapter.UtensilioViewHolder> {

    private List<UtensilioModelo> listaUtensilios;
    private OnItemCheckListener listener;

    public interface OnItemCheckListener {
        void onItemCheckChanged();
    }

    public UtensilioAdapter(List<UtensilioModelo> listaUtensilios, OnItemCheckListener listener) {
        this.listaUtensilios = listaUtensilios;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UtensilioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checklist_row, parent, false);
        return new UtensilioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UtensilioViewHolder holder, int position) {
        UtensilioModelo utensilio = listaUtensilios.get(position);

        holder.tvItemNome.setText(utensilio.getNomeUtensilio());
        holder.tvItemQuantidade.setText(utensilio.getQuantidade() + " un");

        // Bloqueia foco e ícone nativo do MaterialCheckBox para evitar qualquer traço azul
        holder.cbItem.setClickable(false);
        holder.cbItem.setFocusable(false);
        holder.cbItem.setFocusableInTouchMode(false);
        holder.cbItem.setBackground(null);
        if (holder.cbItem instanceof MaterialCheckBox) {
            ((MaterialCheckBox) holder.cbItem).setButtonIconDrawable(null);
        }

        holder.cbItem.setOnCheckedChangeListener(null);
        holder.cbItem.setChecked(utensilio.isMarcado());

        aplicarEstiloMarcado(holder, utensilio.isMarcado());

        holder.itemView.setOnClickListener(v -> {
            boolean novoEstado = !utensilio.isMarcado();
            utensilio.setMarcado(novoEstado);
            holder.cbItem.setChecked(novoEstado);
            aplicarEstiloMarcado(holder, novoEstado);
            if (listener != null) {
                listener.onItemCheckChanged();
            }
        });
    }

    private void aplicarEstiloMarcado(UtensilioViewHolder holder, boolean isMarcado) {
        Context context = holder.itemView.getContext();

        CompoundButtonCompat.setButtonTintList(holder.cbItem, null);
        CompoundButtonCompat.setButtonTintMode(holder.cbItem, PorterDuff.Mode.DST);

        if (isMarcado) {
            // Card branco com borda laranja (#F7941D) igual ao Web
            GradientDrawable fundoBrancoBordaLaranja = new GradientDrawable();
            fundoBrancoBordaLaranja.setShape(GradientDrawable.RECTANGLE);
            fundoBrancoBordaLaranja.setColor(Color.WHITE);
            fundoBrancoBordaLaranja.setCornerRadius(dpToPx(context, 10));
            fundoBrancoBordaLaranja.setStroke(dpToPx(context, 1.5f), Color.parseColor("#F7941D"));
            holder.itemView.setBackground(fundoBrancoBordaLaranja);
            holder.itemView.setBackgroundTintList(null);

            holder.cbItem.setButtonDrawable(criarCheckboxLaranjaComCheckBranco(context));

            holder.tvItemNome.setPaintFlags(holder.tvItemNome.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvItemNome.setTextColor(Color.parseColor("#9CA3AF"));
        } else {
            holder.itemView.setBackgroundResource(R.drawable.edit_text_bg);
            holder.cbItem.setButtonDrawable(criarCheckboxDesmarcado(context));

            holder.tvItemNome.setPaintFlags(holder.tvItemNome.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvItemNome.setTextColor(Color.parseColor("#002747"));
        }
    }

    private Drawable criarCheckboxLaranjaComCheckBranco(Context context) {
        int tamanho = dpToPx(context, 22);
        float raio = dpToPx(context, 5);

        Bitmap bitmap = Bitmap.createBitmap(tamanho, tamanho, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint paintFundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintFundo.setColor(Color.parseColor("#F7941D"));
        paintFundo.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(0, 0, tamanho, tamanho, raio, raio, paintFundo);

        Paint paintCheck = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintCheck.setColor(Color.WHITE);
        paintCheck.setStyle(Paint.Style.STROKE);
        paintCheck.setStrokeWidth(dpToPx(context, 2.3f));
        paintCheck.setStrokeCap(Paint.Cap.ROUND);
        paintCheck.setStrokeJoin(Paint.Join.ROUND);

        Path pathCheck = new Path();
        pathCheck.moveTo(tamanho * 0.26f, tamanho * 0.52f);
        pathCheck.lineTo(tamanho * 0.43f, tamanho * 0.69f);
        pathCheck.lineTo(tamanho * 0.75f, tamanho * 0.34f);
        canvas.drawPath(pathCheck, paintCheck);

        return new BitmapDrawable(context.getResources(), bitmap);
    }

    private Drawable criarCheckboxDesmarcado(Context context) {
        int tamanho = dpToPx(context, 22);

        GradientDrawable bordaCinza = new GradientDrawable();
        bordaCinza.setShape(GradientDrawable.RECTANGLE);
        bordaCinza.setColor(Color.WHITE);
        bordaCinza.setCornerRadius(dpToPx(context, 5));
        bordaCinza.setStroke(dpToPx(context, 1.5f), Color.parseColor("#D1D5DB"));
        bordaCinza.setSize(tamanho, tamanho);
        return bordaCinza;
    }

    private int dpToPx(Context context, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()
        ));
    }

    @Override
    public int getItemCount() {
        return listaUtensilios.size();
    }

    static class UtensilioViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbItem;
        TextView tvItemNome;
        TextView tvItemQuantidade;

        public UtensilioViewHolder(@NonNull View itemView) {
            super(itemView);
            cbItem = itemView.findViewById(R.id.cb_item);
            tvItemNome = itemView.findViewById(R.id.tv_item_nome);
            tvItemQuantidade = itemView.findViewById(R.id.tv_item_quantidade);
        }
    }
}