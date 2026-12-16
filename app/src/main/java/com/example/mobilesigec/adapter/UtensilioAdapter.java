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

    private final List<UtensilioModelo> listaUtensilios;
    private final OnItemCheckListener listener;
    private final OnItemBloqueadoClickListener bloqueadoListener;

    public interface OnItemCheckListener {
        void onItemCheckChanged();
    }

    public interface OnItemBloqueadoClickListener {
        void onItemBloqueadoClick(UtensilioModelo utensilio);
    }

    public UtensilioAdapter(List<UtensilioModelo> listaUtensilios, OnItemCheckListener listener) {
        this(listaUtensilios, listener, null);
    }

    public UtensilioAdapter(List<UtensilioModelo> listaUtensilios,
                            OnItemCheckListener listener,
                            OnItemBloqueadoClickListener bloqueadoListener) {
        this.listaUtensilios = listaUtensilios;
        this.listener = listener;
        this.bloqueadoListener = bloqueadoListener;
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

        holder.cbItem.setClickable(false);
        holder.cbItem.setFocusable(false);
        holder.cbItem.setFocusableInTouchMode(false);
        holder.cbItem.setBackground(null);
        if (holder.cbItem instanceof MaterialCheckBox) {
            ((MaterialCheckBox) holder.cbItem).setButtonIconDrawable(null);
        }
        holder.cbItem.setOnCheckedChangeListener(null);

        boolean bloqueado = utensilio.isAvariadoOuManutencao();
        if (bloqueado) {
            utensilio.setMarcado(false);
        }

        holder.cbItem.setEnabled(!bloqueado);
        holder.cbItem.setChecked(utensilio.isMarcado());

        aplicarEstiloStatusESelecao(holder, utensilio);

        holder.itemView.setOnClickListener(v -> {
            if (bloqueado) {
                if (bloqueadoListener != null) {
                    bloqueadoListener.onItemBloqueadoClick(utensilio);
                }
                return;
            }

            boolean novoEstado = !utensilio.isMarcado();
            utensilio.setMarcado(novoEstado);
            holder.cbItem.setChecked(novoEstado);
            aplicarEstiloStatusESelecao(holder, utensilio);
            if (listener != null) {
                listener.onItemCheckChanged();
            }
        });
    }

    private void aplicarEstiloStatusESelecao(UtensilioViewHolder holder, UtensilioModelo utensilio) {
        Context context = holder.itemView.getContext();
        CompoundButtonCompat.setButtonTintList(holder.cbItem, null);
        CompoundButtonCompat.setButtonTintMode(holder.cbItem, PorterDuff.Mode.DST);

        String estado = utensilio.getEstadoAtual() != null ? utensilio.getEstadoAtual().toUpperCase() : "PRONTO";
        boolean isMarcado = utensilio.isMarcado() && !utensilio.isAvariadoOuManutencao();

        holder.tvItemNome.setPaintFlags(holder.tvItemNome.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        holder.tvItemNome.setTextColor(Color.parseColor("#002747"));
        holder.tvItemQuantidade.setTextColor(Color.parseColor("#4B5563"));

        if (holder.tvStatusTag != null) {
            holder.tvStatusTag.setVisibility(View.VISIBLE);
            if ("DANIFICADO".equals(estado)) {
                configurarTag(context, holder.tvStatusTag, "DANIFICADO", "#DC2626", "#FEF2F2", "#FCA5A5");
                aplicarCardEstado(context, holder.itemView, "#FEF2F2", "#FCA5A5", 1.5f);
                holder.cbItem.setButtonDrawable(criarCheckboxDesmarcado(context));
                return;
            }
            if ("EM_MANUTENCAO".equals(estado) || "MANUTENCAO".equals(estado)) {
                configurarTag(context, holder.tvStatusTag, "MANUTENÇÃO", "#EA580C", "#FFF7ED", "#FDBA74");
                aplicarCardEstado(context, holder.itemView, "#FFF7ED", "#FDBA74", 1.5f);
                holder.cbItem.setButtonDrawable(criarCheckboxDesmarcado(context));
                return;
            }
            if (utensilio.isEmUso()) {
                configurarTag(context, holder.tvStatusTag, "EM USO", "#0284C7", "#F0F9FF", "#BAE6FD");
            } else {
                configurarTag(context, holder.tvStatusTag, "PRONTO", "#15803D", "#F0FDF4", "#BBF7D0");
            }
        }

        if (isMarcado) {
            aplicarCardEstado(context, holder.itemView, "#FFFFFF", "#F7941D", 1.5f);
            holder.cbItem.setButtonDrawable(criarCheckboxLaranjaComCheckBranco(context));
            holder.tvItemNome.setPaintFlags(holder.tvItemNome.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvItemNome.setTextColor(Color.parseColor("#9CA3AF"));
        } else {
            aplicarCardEstado(context, holder.itemView, "#FFFFFF", "#E5E7EB", 1.0f);
            holder.cbItem.setButtonDrawable(criarCheckboxDesmarcado(context));
        }
    }

    private void configurarTag(Context context, TextView tag, String texto,
                               String corTextoHex, String corFundoHex, String corBordaHex) {
        tag.setText(texto);
        tag.setTextColor(Color.parseColor(corTextoHex));

        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.RECTANGLE);
        badgeBg.setColor(Color.parseColor(corFundoHex));
        badgeBg.setCornerRadius(dpToPx(context, 50));
        badgeBg.setStroke(dpToPx(context, 1f), Color.parseColor(corBordaHex));
        tag.setBackground(badgeBg);
    }

    private void aplicarCardEstado(Context context, View itemView,
                                   String corFundoHex, String corBordaHex, float espessuraDp) {
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setShape(GradientDrawable.RECTANGLE);
        cardBg.setColor(Color.parseColor(corFundoHex));
        cardBg.setCornerRadius(dpToPx(context, 10));
        cardBg.setStroke(dpToPx(context, espessuraDp), Color.parseColor(corBordaHex));
        itemView.setBackground(cardBg);
        itemView.setBackgroundTintList(null);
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
        TextView tvStatusTag;
        TextView tvItemQuantidade;

        public UtensilioViewHolder(@NonNull View itemView) {
            super(itemView);
            cbItem = itemView.findViewById(R.id.cb_item);
            tvItemNome = itemView.findViewById(R.id.tv_item_nome);
            tvStatusTag = itemView.findViewById(R.id.tv_status_tag);
            tvItemQuantidade = itemView.findViewById(R.id.tv_item_quantidade);
        }
    }
}