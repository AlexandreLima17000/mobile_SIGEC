package com.example.mobilesigec.ui.checkout;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.mobilesigec.CacheManager;
import com.example.mobilesigec.R;
import com.example.mobilesigec.adapter.InsumoAdapter;
import com.example.mobilesigec.database.ConexaoMySQL;
import com.example.mobilesigec.model.InsumoModelo;
import com.example.mobilesigec.model.ReceitaModelo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChecklistInsumosFragment extends Fragment {

    private SwipeRefreshLayout swipeRefreshInsumos;
    private Spinner spinnerReceitas;
    private TextView tvReceitaSelecionada;
    private TextView tvLaboratorioSelecionado;
    private TextView tvTurmaSelecionada;

    private RecyclerView rvInsumos;
    private InsumoAdapter adapter;
    private final List<InsumoModelo> listaInsumosAtual = new ArrayList<>();
    private LinearProgressIndicator progressBarInsumos;
    private TextView tvProgressoTexto;
    private TextView tvProgressoPorcentagem;
    private ProgressBar progressLoading;
    private CheckBox cbMarcarTudoInsumos;
    private boolean ignorarEventoMarcarTudo = false;
    private MaterialButton btnLimparInsumos;
    private MaterialButton btnConfirmarInsumos;

    private int idFichaAtual = -1;
    private boolean carregandoDados = false;

    public ChecklistInsumosFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_checklist_insumos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        swipeRefreshInsumos = view.findViewById(R.id.swipe_refresh_insumos);
        spinnerReceitas = view.findViewById(R.id.spinner_receitas_insumos);
        tvReceitaSelecionada = view.findViewById(R.id.tv_receita_selecionada);
        tvLaboratorioSelecionado = view.findViewById(R.id.tv_laboratorio_selecionado);
        tvTurmaSelecionada = view.findViewById(R.id.tv_turma_selecionada);

        rvInsumos = view.findViewById(R.id.rv_insumos);
        rvInsumos.setLayoutManager(new LinearLayoutManager(getContext()));

        progressBarInsumos = view.findViewById(R.id.progress_bar_insumos);
        progressBarInsumos.setIndicatorColor(Color.parseColor("#F7941D"));
        tvProgressoTexto = view.findViewById(R.id.tv_progresso_texto_insumos);
        tvProgressoPorcentagem = view.findViewById(R.id.tv_progresso_porcentagem_insumos);
        progressLoading = view.findViewById(R.id.progress_loading);

        cbMarcarTudoInsumos = view.findViewById(R.id.cb_marcar_tudo_insumos);
        cbMarcarTudoInsumos.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (ignorarEventoMarcarTudo) return;
            marcarOuDesmarcarTodos(isChecked);
        });

        btnLimparInsumos = view.findViewById(R.id.btn_limpar_insumos);
        btnConfirmarInsumos = view.findViewById(R.id.btn_confirmar_insumos);

        btnLimparInsumos.setOnClickListener(v -> limparChecklist());
        btnConfirmarInsumos.setOnClickListener(v -> confirmarSeparacao());

        if (swipeRefreshInsumos != null) {
            swipeRefreshInsumos.setColorSchemeColors(
                    Color.parseColor("#002747"),
                    Color.parseColor("#F7941D")
            );
            swipeRefreshInsumos.setOnRefreshListener(() -> carregarReceitasNoSpinner(true));
        }

        carregarReceitasNoSpinner(false);
    }

    private void encerrarAnimacaoRefresh() {
        if (swipeRefreshInsumos != null && swipeRefreshInsumos.isRefreshing()) {
            swipeRefreshInsumos.setRefreshing(false);
        }
    }

    private void carregarReceitasNoSpinner(boolean forcarAtualizacao) {
        if (getContext() == null) {
            encerrarAnimacaoRefresh();
            return;
        }
        SharedPreferences prefs = requireContext().getSharedPreferences("SessaoApp", Context.MODE_PRIVATE);
        int idUsuarioLogado = prefs.getInt("id_usuario", -1);
        if (idUsuarioLogado == -1) {
            idUsuarioLogado = prefs.getInt("ID_USUARIO", -1);
        }
        int idTurmaSelecionada = prefs.getInt("id_turma_selecionada", -1);

        String semanaAtual = new SimpleDateFormat("yyyy_'W'ww", Locale.getDefault()).format(new Date());
        String chaveCacheReceitasSemana = CacheManager.CHAVE_CHECKLIST_INSUMOS + "_receitas_semana_"
                + idUsuarioLogado + "_" + idTurmaSelecionada + "_" + semanaAtual;

        if (forcarAtualizacao) {
            CacheManager.invalidarChave(requireContext(), chaveCacheReceitasSemana);
            if (idFichaAtual != -1) {
                CacheManager.invalidarChave(requireContext(), CacheManager.CHAVE_CHECKLIST_INSUMOS + "_itens_" + idFichaAtual);
            }
        } else {
            String jsonReceitasCache = CacheManager.obterJson(requireContext(), chaveCacheReceitasSemana, CacheManager.TEMPO_EXPIRACAO_PADRAO);
            if (jsonReceitasCache != null) {
                List<ReceitaModelo> receitasCache = desserializarReceitasSpinner(jsonReceitasCache);
                if (!receitasCache.isEmpty()) {
                    configurarSpinnerReceitas(receitasCache, false);
                    encerrarAnimacaoRefresh();
                    return;
                }
            }
        }

        if (!forcarAtualizacao && progressLoading != null) {
            progressLoading.setVisibility(View.VISIBLE);
        }
        spinnerReceitas.setEnabled(false);

        final int finalIdUsuario = idUsuarioLogado;
        final int finalIdTurma = idTurmaSelecionada;

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<ReceitaModelo> listaReceitas = new ArrayList<>();
            boolean conexaoOk = false;

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    conexaoOk = true;
                    StringBuilder sql = new StringBuilder();
                    sql.append("SELECT DISTINCT f.id_ficha, f.nome_ficha, t.nome_turma, l.nome_laboratorio, a.data, ")
                            .append("CASE WHEN DATE(a.data) = CURDATE() THEN 'Hoje' ELSE DATE_FORMAT(a.data, '%d/%m') END AS etiqueta_data ")
                            .append("FROM agendamento a ")
                            .append("INNER JOIN ficha f ON f.id_ficha = a.id_ficha ")
                            .append("INNER JOIN turma t ON t.id_turma = a.id_turma ")
                            .append("INNER JOIN laboratorio l ON l.id_laboratorio = t.id_laboratorio ");

                    if (finalIdUsuario != -1) {
                        sql.append("INNER JOIN usuario_turma ut ON ut.id_turma = t.id_turma ");
                    }

                    sql.append("WHERE YEARWEEK(a.data, 1) = YEARWEEK(CURDATE(), 1) ")
                            .append("AND (a.situacao = 'A' OR a.situacao IS NULL OR a.situacao = '') ");

                    if (finalIdUsuario != -1) {
                        sql.append("AND ut.id_usuario = ? ");
                    }
                    if (finalIdTurma != -1) {
                        sql.append("AND a.id_turma = ? ");
                    }

                    sql.append("ORDER BY a.data ASC, f.nome_ficha ASC");

                    try (PreparedStatement stmt = con.prepareStatement(sql.toString())) {
                        int paramIndex = 1;
                        if (finalIdUsuario != -1) {
                            stmt.setInt(paramIndex++, finalIdUsuario);
                        }
                        if (finalIdTurma != -1) {
                            stmt.setInt(paramIndex++, finalIdTurma);
                        }

                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                String nomeFicha = rs.getString("nome_ficha");
                                String nomeTurma = rs.getString("nome_turma");
                                String nomeLab = rs.getString("nome_laboratorio");
                                String etiquetaData = rs.getString("etiqueta_data");

                                String nomeExibicao = nomeFicha + " (" + nomeTurma + ") - " + etiquetaData;

                                ReceitaModelo modelo = new ReceitaModelo(
                                        rs.getInt("id_ficha"),
                                        nomeExibicao,
                                        nomeTurma,
                                        nomeLab
                                );
                                listaReceitas.add(modelo);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                final String erroSql = e.getMessage();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Erro ao buscar receitas: " + erroSql, Toast.LENGTH_LONG).show()
                    );
                }
            }

            if (conexaoOk && !listaReceitas.isEmpty() && getContext() != null) {
                CacheManager.salvarJson(getContext(), chaveCacheReceitasSemana, serializarReceitasSpinner(listaReceitas));
            }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisibility(View.GONE);
                    }
                    encerrarAnimacaoRefresh();

                    if (getContext() != null) {
                        if (listaReceitas.isEmpty()) {
                            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                                    requireContext(),
                                    android.R.layout.simple_spinner_item,
                                    new String[]{"Nenhuma receita agendada nesta semana"}
                            );
                            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

                            spinnerReceitas.setAdapter(spinnerAdapter);
                            spinnerReceitas.setEnabled(false);

                            tvReceitaSelecionada.setText("Nenhuma receita disponível");
                            tvLaboratorioSelecionado.setText("");
                            tvTurmaSelecionada.setText("");
                            rvInsumos.setAdapter(null);

                            listaInsumosAtual.clear();
                            atualizarProgresso();
                            return;
                        }

                        spinnerReceitas.setEnabled(true);
                        configurarSpinnerReceitas(listaReceitas, forcarAtualizacao);
                    }
                });
            }
        });
    }

    private void configurarSpinnerReceitas(List<ReceitaModelo> listaReceitas, boolean forcarAtualizacaoItens) {
        if (!isAdded() || getContext() == null) {
            encerrarAnimacaoRefresh();
            return;
        }

        int posicaoInicial = 0;

        if (idFichaAtual != -1) {
            for (int i = 0; i < listaReceitas.size(); i++) {
                if (listaReceitas.get(i).getIdReceita() == idFichaAtual) {
                    posicaoInicial = i;
                    break;
                }
            }
        } else {
            for (int i = 0; i < listaReceitas.size(); i++) {
                if (listaReceitas.get(i).getNomeReceita().endsWith("- Hoje")) {
                    posicaoInicial = i;
                    break;
                }
            }
        }

        ArrayAdapter<ReceitaModelo> spinnerAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_spinner_item,
                listaReceitas
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerReceitas.setAdapter(spinnerAdapter);
        spinnerReceitas.setEnabled(true);

        spinnerReceitas.setOnItemSelectedListener(null);
        spinnerReceitas.setSelection(posicaoInicial, false);

        ReceitaModelo inicial = listaReceitas.get(posicaoInicial);
        atualizarCabecalhoReceita(inicial);
        carregarInsumosDaReceita(inicial.getIdReceita(), forcarAtualizacaoItens);

        spinnerReceitas.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ReceitaModelo receitaSelecionada = (ReceitaModelo) parent.getItemAtPosition(position);
                if (receitaSelecionada.getIdReceita() != idFichaAtual) {
                    atualizarCabecalhoReceita(receitaSelecionada);
                    carregarInsumosDaReceita(receitaSelecionada.getIdReceita(), forcarAtualizacaoItens);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void atualizarCabecalhoReceita(ReceitaModelo receita) {
        String nomeLimpo = receita.getNomeReceita();
        int idxParenteses = nomeLimpo.indexOf(" (");
        if (idxParenteses != -1) {
            nomeLimpo = nomeLimpo.substring(0, idxParenteses);
        }

        tvReceitaSelecionada.setText("Receita: " + nomeLimpo);
        tvLaboratorioSelecionado.setText(receita.getNomeLaboratorio());
        tvTurmaSelecionada.setText(receita.getNomeTurma() + " • " + receita.getNomeLaboratorio());
    }

    private void carregarInsumosDaReceita(int idFicha, boolean forcarAtualizacao) {
        if (getContext() == null) {
            encerrarAnimacaoRefresh();
            return;
        }

        this.idFichaAtual = idFicha;
        this.carregandoDados = true;

        listaInsumosAtual.clear();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        final String chaveCacheItens = CacheManager.CHAVE_CHECKLIST_INSUMOS + "_itens_" + idFicha;

        if (!forcarAtualizacao) {
            String jsonItensCache = CacheManager.obterJson(requireContext(), chaveCacheItens, CacheManager.TEMPO_EXPIRACAO_PADRAO);
            if (jsonItensCache != null) {
                List<InsumoModelo> insumosCache = desserializarInsumos(jsonItensCache);
                if (!insumosCache.isEmpty()) {
                    listaInsumosAtual.addAll(insumosCache);
                    this.carregandoDados = false;
                    exibirListaInsumos();
                    encerrarAnimacaoRefresh();
                    return;
                }
            }
        }

        if (!forcarAtualizacao && progressLoading != null) {
            progressLoading.setVisibility(View.VISIBLE);
        }

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<InsumoModelo> carregados = new ArrayList<>();
            boolean conexaoOk = false;

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    conexaoOk = true;
                    String sql = "SELECT inf.id_insumo_ficha, p.nome_produto, inf.quantidade, " +
                            "COALESCE(inf.unidade_medida, '') AS unidade_final " +
                            "FROM insumo_ficha inf " +
                            "INNER JOIN produto p ON inf.id_produto = p.id_produto " +
                            "WHERE inf.id_ficha = ? " +
                            "ORDER BY inf.id_insumo_ficha ASC";

                    try (PreparedStatement stmt = con.prepareStatement(sql)) {
                        stmt.setInt(1, idFicha);
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                int idInsumoFicha = rs.getInt("id_insumo_ficha");
                                String nomeProduto = rs.getString("nome_produto");
                                String qtd = String.valueOf(rs.getInt("quantidade"));
                                String unidade = rs.getString("unidade_final");

                                carregados.add(new InsumoModelo(idInsumoFicha, nomeProduto, qtd, unidade));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                final String erroInsumos = e.getMessage();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Erro Insumos: " + erroInsumos, Toast.LENGTH_LONG).show()
                    );
                }
            }

            final boolean finalConexaoOk = conexaoOk;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisibility(View.GONE);
                    }
                    listaInsumosAtual.clear();
                    listaInsumosAtual.addAll(carregados);
                    this.carregandoDados = false;

                    if (finalConexaoOk && !carregados.isEmpty() && getContext() != null) {
                        salvarEstadoChecklistNoCache();
                    }

                    exibirListaInsumos();
                    encerrarAnimacaoRefresh();
                });
            }
        });
    }

    private void exibirListaInsumos() {
        if (!isAdded()) return;
        adapter = new InsumoAdapter(listaInsumosAtual, this::atualizarProgresso);
        rvInsumos.setAdapter(adapter);
        atualizarProgresso();
    }

    private void atualizarProgresso() {
        if (listaInsumosAtual == null || listaInsumosAtual.isEmpty()) {
            progressBarInsumos.setProgress(0);
            tvProgressoTexto.setText("0 de 0 itens marcados");
            tvProgressoPorcentagem.setText("0%");
            if (cbMarcarTudoInsumos != null) {
                ignorarEventoMarcarTudo = true;
                cbMarcarTudoInsumos.setChecked(false);
                cbMarcarTudoInsumos.setEnabled(false);
                ignorarEventoMarcarTudo = false;
            }
            return;
        }

        int totalItens = listaInsumosAtual.size();
        int itensMarcados = 0;
        for (InsumoModelo insumo : listaInsumosAtual) {
            if (insumo.isMarcado()) itensMarcados++;
        }
        int porcentagem = (int) (((float) itensMarcados / totalItens) * 100);

        progressBarInsumos.setProgress(porcentagem);
        tvProgressoTexto.setText(itensMarcados + " de " + totalItens + " itens marcados");
        tvProgressoPorcentagem.setText(porcentagem + "%");

        if (cbMarcarTudoInsumos != null) {
            ignorarEventoMarcarTudo = true;
            cbMarcarTudoInsumos.setEnabled(true);
            cbMarcarTudoInsumos.setChecked(itensMarcados == totalItens);
            ignorarEventoMarcarTudo = false;
        }

        salvarEstadoChecklistNoCache();
    }

    private void salvarEstadoChecklistNoCache() {
        if (carregandoDados || idFichaAtual == -1 || listaInsumosAtual.isEmpty() || getContext() == null) return;
        String chaveCacheItens = CacheManager.CHAVE_CHECKLIST_INSUMOS + "_itens_" + idFichaAtual;
        CacheManager.salvarJson(getContext(), chaveCacheItens, serializarInsumos(listaInsumosAtual));
    }

    private void marcarOuDesmarcarTodos(boolean marcar) {
        if (listaInsumosAtual == null || listaInsumosAtual.isEmpty() || adapter == null) {
            return;
        }
        for (InsumoModelo insumo : listaInsumosAtual) {
            insumo.setMarcado(marcar);
        }
        adapter.notifyDataSetChanged();
        atualizarProgresso();
    }

    private void limparChecklist() {
        if (listaInsumosAtual != null && adapter != null) {
            for (InsumoModelo insumo : listaInsumosAtual) {
                insumo.setMarcado(false);
            }
            adapter.notifyDataSetChanged();
            atualizarProgresso();
        }
    }

    private void confirmarSeparacao() {
        Object itemSelecionado = spinnerReceitas.getSelectedItem();

        if (!(itemSelecionado instanceof ReceitaModelo)) {
            Toast.makeText(
                    getContext(),
                    "Nenhuma receita disponível.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (listaInsumosAtual.isEmpty()) {
            Toast.makeText(
                    getContext(),
                    "Nenhuma receita disponível.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        int totalMarcados = 0;
        for (InsumoModelo insumo : listaInsumosAtual) {
            if (insumo.isMarcado()) {
                totalMarcados++;
            }
        }

        if (totalMarcados == 0) {
            Toast.makeText(
                    getContext(),
                    "Marque pelo menos um insumo antes de confirmar a separação!",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        salvarEstadoChecklistNoCache();

        Toast.makeText(
                getContext(),
                "Separação confirmada com sucesso (" + totalMarcados + " de " + listaInsumosAtual.size() + " itens)!",
                Toast.LENGTH_LONG
        ).show();
    }

    private String serializarReceitasSpinner(List<ReceitaModelo> lista) {
        JSONArray array = new JSONArray();
        for (ReceitaModelo r : lista) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id_ficha", r.getIdReceita());
                obj.put("nome_ficha", r.getNomeReceita());
                obj.put("nome_turma", r.getNomeTurma());
                obj.put("nome_laboratorio", r.getNomeLaboratorio());
                array.put(obj);
            } catch (Exception ignored) {}
        }
        return array.toString();
    }

    private List<ReceitaModelo> desserializarReceitasSpinner(String json) {
        List<ReceitaModelo> lista = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                lista.add(new ReceitaModelo(
                        obj.getInt("id_ficha"),
                        obj.getString("nome_ficha"),
                        obj.getString("nome_turma"),
                        obj.getString("nome_laboratorio")
                ));
            }
        } catch (Exception ignored) {}
        return lista;
    }

    private String serializarInsumos(List<InsumoModelo> lista) {
        JSONArray array = new JSONArray();
        for (InsumoModelo item : lista) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id_insumo", item.getIdInsumo());
                obj.put("nome_produto", item.getNomeInsumo() != null ? item.getNomeInsumo() : "");
                obj.put("quantidade", item.getQuantidade() != null ? item.getQuantidade() : "0");
                obj.put("unidade", item.getUnidadeMedida() != null ? item.getUnidadeMedida() : "");
                obj.put("marcado", item.isMarcado());
                array.put(obj);
            } catch (Exception ignored) {}
        }
        return array.toString();
    }

    private List<InsumoModelo> desserializarInsumos(String json) {
        List<InsumoModelo> lista = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                InsumoModelo insumo = new InsumoModelo(
                        obj.getInt("id_insumo"),
                        obj.getString("nome_produto"),
                        obj.getString("quantidade"),
                        obj.getString("unidade")
                );
                insumo.setMarcado(obj.optBoolean("marcado", false));
                lista.add(insumo);
            }
        } catch (Exception ignored) {}
        return lista;
    }
}