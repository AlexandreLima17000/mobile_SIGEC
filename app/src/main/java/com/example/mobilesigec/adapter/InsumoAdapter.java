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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.widget.CompoundButtonCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mobilesigec.R;
import com.example.mobilesigec.model.InsumoModelo;

import java.util.List;

public class InsumoAdapter extends RecyclerView.Adapter<InsumoAdapter.InsumoViewHolder> {

    private List<InsumoModelo> listaInsumos;
    private OnItemCheckListener listener;

    public interface OnItemCheckListener {
        void onItemCheckChanged();
    }

    public InsumoAdapter(List<InsumoModelo> listaInsumos, OnItemCheckListener listener) {
        this.listaInsumos = listaInsumos;
        this.listener = listener;
    }

    @NonNull
    @Override
    public InsumoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checklist_row, parent, false);
        return new InsumoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InsumoViewHolder holder, int position) {
        InsumoModelo insumo = listaInsumos.get(position);

        holder.tvItemNome.setText(insumo.getNomeInsumo());
        holder.tvItemQuantidade.setText(insumo.getQuantidade() + " " + insumo.getUnidadeMedida());

        // Desativa o clique e foco direto no CheckBox para o card inteiro controlar o clique sem artefato azul
        holder.cbItem.setClickable(false);
        holder.cbItem.setFocusable(false);
        holder.cbItem.setFocusableInTouchMode(false);
        holder.cbItem.setBackground(null);

        if (holder.cbItem instanceof com.google.android.material.checkbox.MaterialCheckBox) {
            ((com.google.android.material.checkbox.MaterialCheckBox) holder.cbItem).setButtonIconDrawable(null);
        }

        // Evita disparo indesejado ao reciclar a view
        holder.cbItem.setOnCheckedChangeListener(null);

        if (insumo.isJaConfirmadoBanco()) {
            // Item já baixado no estoque (Web ou Mobile): trava desmarcação acidental
            insumo.setMarcado(true);
            holder.cbItem.setChecked(true);
            holder.cbItem.setEnabled(false);
            holder.itemView.setAlpha(0.78f);

            aplicarEstiloMarcado(holder, true);

            holder.itemView.setOnClickListener(v ->
                    Toast.makeText(v.getContext(), "Insumo já separado e baixado no estoque.", Toast.LENGTH_SHORT).show()
            );
        } else {
            // Item pendente: permite marcar/desmarcar normalmente
            holder.cbItem.setEnabled(true);
            holder.itemView.setAlpha(1.0f);
            holder.cbItem.setChecked(insumo.isMarcado());

            aplicarEstiloMarcado(holder, insumo.isMarcado());
        // Aplica o visual idêntico ao sistema Web
        aplicarEstiloMarcado(holder, insumo.isMarcado());

        // Clique único e uniforme em qualquer ponto do card (inclusive em cima do quadradinho)
        holder.itemView.setOnClickListener(v -> {
            boolean novoEstado = !insumo.isMarcado();
            insumo.setMarcado(novoEstado);
            holder.cbItem.setChecked(novoEstado);
            aplicarEstiloMarcado(holder, novoEstado);
            if (listener != null) {
                listener.onItemCheckChanged();
            }
        });
            holder.cbItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
                insumo.setMarcado(isChecked);
                aplicarEstiloMarcado(holder, isChecked);
                if (listener != null) {
                    listener.onItemCheckChanged();
                }
            });

            holder.itemView.setOnClickListener(v -> holder.cbItem.toggle());
        }
    }

    private void aplicarEstiloMarcado(InsumoViewHolder holder, boolean isMarcado) {
        Context context = holder.itemView.getContext();

        // Impede o MaterialCheckBox de tingir o drawable com o azul do tema
        CompoundButtonCompat.setButtonTintList(holder.cbItem, null);
        CompoundButtonCompat.setButtonTintMode(holder.cbItem, PorterDuff.Mode.DST);

        if (isMarcado) {
            // Fundo BRANCO com borda LARANJA arredondada (igual ao Web)
            GradientDrawable fundoBrancoBordaLaranja = new GradientDrawable();
            fundoBrancoBordaLaranja.setShape(GradientDrawable.RECTANGLE);
            fundoBrancoBordaLaranja.setColor(Color.WHITE);
            fundoBrancoBordaLaranja.setCornerRadius(dpToPx(context, 10));
            fundoBrancoBordaLaranja.setStroke(dpToPx(context, 1.5f), Color.parseColor("#F7941D"));
            holder.itemView.setBackground(fundoBrancoBordaLaranja);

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

        // 1. Desenha o quadrado laranja (#F7941D) com cantos arredondados
        Paint paintFundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintFundo.setColor(Color.parseColor("#F7941D"));
        paintFundo.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(0, 0, tamanho, tamanho, raio, raio, paintFundo);

        // 2. Desenha o sinal de check (✓) branco no centro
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
        return listaInsumos.size();
    }

    static class InsumoViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbItem;
        TextView tvItemNome;
        TextView tvItemQuantidade;

        public InsumoViewHolder(@NonNull View itemView) {
            super(itemView);
            cbItem = itemView.findViewById(R.id.cb_item);
            tvItemNome = itemView.findViewById(R.id.tv_item_nome);
            tvItemQuantidade = itemView.findViewById(R.id.tv_item_quantidade);
        }
    }
}