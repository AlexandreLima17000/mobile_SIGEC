package com.example.mobilesigec.ui.checkout;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
import com.example.mobilesigec.database.EstoqueFefoHelper;
import com.example.mobilesigec.model.InsumoModelo;
import com.example.mobilesigec.model.ReceitaModelo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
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

    private MaterialButton btnMarcarTudoInsumos;
    private boolean todosMarcados = false;

    private MaterialButton btnLimparInsumos;
    private MaterialButton btnConfirmarInsumos;

    private ReceitaModelo receitaAtualSelecionada = null;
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

        btnMarcarTudoInsumos = view.findViewById(R.id.btn_marcar_tudo_insumos);
        if (btnMarcarTudoInsumos != null) {
            btnMarcarTudoInsumos.setOnClickListener(v -> marcarOuDesmarcarTodos(!todosMarcados));
        }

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

    @Override
    public void onResume() {
        super.onResume();
        aplicarEstiloTopBar(true);
    }

    @Override
    public void onPause() {
        aplicarEstiloTopBar(false);
        super.onPause();
    }

    private void aplicarEstiloTopBar(boolean ativarAzul) {
        if (!(getActivity() instanceof androidx.appcompat.app.AppCompatActivity)) return;
        androidx.appcompat.app.AppCompatActivity activity = (androidx.appcompat.app.AppCompatActivity) getActivity();

        int corAzul = androidx.core.content.ContextCompat.getColor(activity, R.color.primary); // #002747
        int corBranca = androidx.core.content.ContextCompat.getColor(activity, R.color.white);

        androidx.appcompat.app.ActionBar actionBar = activity.getSupportActionBar();
        if (actionBar != null) {
            actionBar.setElevation(0f);
            if (ativarAzul) {
                actionBar.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(corAzul));
            } else {
                actionBar.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(corBranca));
            }
        }

        int toolbarId = activity.getResources().getIdentifier("toolbar", "id", activity.getPackageName());
        if (toolbarId != 0) {
            View viewToolbar = activity.findViewById(toolbarId);
            if (viewToolbar instanceof androidx.appcompat.widget.Toolbar) {
                androidx.appcompat.widget.Toolbar toolbar = (androidx.appcompat.widget.Toolbar) viewToolbar;
                toolbar.setBackgroundColor(ativarAzul ? corAzul : corBranca);
                toolbar.setTitleTextColor(ativarAzul ? corBranca : corAzul);
                android.graphics.drawable.Drawable navIcon = toolbar.getNavigationIcon();
                if (navIcon != null) {
                    navIcon.setColorFilter(ativarAzul ? corBranca : corAzul, android.graphics.PorterDuff.Mode.SRC_ATOP);
                }
                android.graphics.drawable.Drawable overflowIcon = toolbar.getOverflowIcon();
                if (overflowIcon != null) {
                    overflowIcon.setColorFilter(ativarAzul ? corBranca : corAzul, android.graphics.PorterDuff.Mode.SRC_ATOP);
                }
            }
        }

        if (activity.getWindow() != null) {
            activity.getWindow().setStatusBarColor(ativarAzul ? corAzul : corBranca);
        }
    }

    private void encerrarAnimacaoRefresh() {
        if (swipeRefreshInsumos != null && swipeRefreshInsumos.isRefreshing()) {
            swipeRefreshInsumos.setRefreshing(false);
        }
    }

    private String gerarChaveCacheItens(ReceitaModelo receita) {
        return CacheManager.CHAVE_CHECKLIST_INSUMOS + "_itens_ag_"
                + receita.getIdAgendamento() + "_cf_" + receita.getIdCursoFicha();
    }

    private void carregarReceitasNoSpinner(boolean forcarAtualizacao) {
        if (getContext() == null) {
            encerrarAnimacaoRefresh();
            return;
        }
        SharedPreferences prefs = requireContext().getSharedPreferences("SessaoApp", Context.MODE_PRIVATE);
        int idUsuarioLogado = prefs.getInt("id_usuario", prefs.getInt("ID_USUARIO", -1));
        int idTurmaSelecionada = prefs.getInt("id_turma_selecionada", -1);

        String semanaAtual = new SimpleDateFormat("yyyy_'W'ww", Locale.getDefault()).format(new Date());
        String chaveCacheReceitasSemana = CacheManager.CHAVE_CHECKLIST_INSUMOS + "_receitas_semana_v2_"
                + idUsuarioLogado + "_" + idTurmaSelecionada + "_" + semanaAtual;

        if (forcarAtualizacao) {
            CacheManager.invalidarChave(requireContext(), chaveCacheReceitasSemana);
            if (receitaAtualSelecionada != null) {
                CacheManager.invalidarChave(requireContext(), gerarChaveCacheItens(receitaAtualSelecionada));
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
                    sql.append("SELECT DISTINCT a.id_agendamento, f.id_ficha, f.nome_ficha, ")
                            .append("t.id_turma, t.nome_turma, t.id_curso, cf.id_curso_ficha, ")
                            .append("l.nome_laboratorio, a.data, ")
                            .append("CASE WHEN DATE(a.data) = CURDATE() THEN 'Hoje' ELSE DATE_FORMAT(a.data, '%d/%m') END AS etiqueta_data ")
                            .append("FROM agendamento a ")
                            .append("INNER JOIN ficha f ON f.id_ficha = a.id_ficha ")
                            .append("INNER JOIN turma t ON t.id_turma = a.id_turma ")
                            .append("INNER JOIN curso_ficha cf ON cf.id_ficha = f.id_ficha AND cf.id_curso = t.id_curso ")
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
                                        nomeLab,
                                        rs.getInt("id_agendamento"),
                                        rs.getInt("id_turma"),
                                        rs.getInt("id_curso"),
                                        rs.getInt("id_curso_ficha")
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

                            receitaAtualSelecionada = null;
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

        if (receitaAtualSelecionada != null) {
            for (int i = 0; i < listaReceitas.size(); i++) {
                if (listaReceitas.get(i).getIdAgendamento() == receitaAtualSelecionada.getIdAgendamento()) {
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
        carregarInsumosDaReceita(inicial, forcarAtualizacaoItens);

        spinnerReceitas.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ReceitaModelo receitaSelecionada = (ReceitaModelo) parent.getItemAtPosition(position);
                if (receitaAtualSelecionada == null ||
                        receitaSelecionada.getIdAgendamento() != receitaAtualSelecionada.getIdAgendamento()) {
                    atualizarCabecalhoReceita(receitaSelecionada);
                    carregarInsumosDaReceita(receitaSelecionada, forcarAtualizacaoItens);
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

    private void carregarInsumosDaReceita(ReceitaModelo receita, boolean forcarAtualizacao) {
        if (getContext() == null || receita == null) {
            encerrarAnimacaoRefresh();
            return;
        }

        this.receitaAtualSelecionada = receita;
        this.carregandoDados = true;

        listaInsumosAtual.clear();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        final String chaveCacheItens = gerarChaveCacheItens(receita);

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

            DecimalFormat df = new DecimalFormat("0.###", new DecimalFormatSymbols(Locale.US));
            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    conexaoOk = true;

                    java.util.Set<String> colsMov = EstoqueFefoHelper.obterColunasTabela(con, "movimentacao_estoque");
                    String colMovTipo = EstoqueFefoHelper.escolherColuna(colsMov, "tipo", "tipo_movimentacao", "operacao", "movimento");
                    String colMovData = EstoqueFefoHelper.escolherColuna(colsMov, "data_movimentacao", "data", "dt_movimentacao", "created_at");
                    String colMovCursoFicha = EstoqueFefoHelper.escolherColuna(colsMov, "id_curso_ficha");
                    String colMovCurso = EstoqueFefoHelper.escolherColuna(colsMov, "id_curso");

                    StringBuilder subQueryJaSeparado = new StringBuilder(
                            "SELECT COUNT(*) FROM movimentacao_estoque me WHERE me.id_produto = inf.id_produto"
                    );
                    if (colMovTipo != null) {
                        subQueryJaSeparado.append(" AND me.").append(colMovTipo).append(" = 'SAIDA'");
                    }
                    if (colMovCursoFicha != null && receita.getIdCursoFicha() > 0) {
                        subQueryJaSeparado.append(" AND me.").append(colMovCursoFicha).append(" = ").append(receita.getIdCursoFicha());
                    } else if (colMovCurso != null && receita.getIdCurso() > 0) {
                        subQueryJaSeparado.append(" AND me.").append(colMovCurso).append(" = ").append(receita.getIdCurso());
                    } else if (colMovData != null) {
                        subQueryJaSeparado.append(" AND DATE(me.").append(colMovData).append(") = (SELECT DATE(a.data) FROM agendamento a WHERE a.id_agendamento = ")
                                .append(receita.getIdAgendamento()).append(")");
                    }

                    String sql = "SELECT inf.id_insumo_ficha, inf.id_produto, p.nome_produto, COALESCE(inf.quantidade, 0) AS quantidade, " +
                            "COALESCE(inf.unidade_medida, '') AS unidade_final, " +
                            "(" + subQueryJaSeparado + ") AS ja_separado " +
                            "FROM insumo_ficha inf " +
                            "INNER JOIN produto p ON inf.id_produto = p.id_produto " +
                            "WHERE inf.id_ficha = ? " +
                            "ORDER BY inf.id_insumo_ficha ASC";

                    try (PreparedStatement stmt = con.prepareStatement(sql)) {
                        stmt.setInt(1, receita.getIdReceita());
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                int idInsumoFicha = rs.getInt("id_insumo_ficha");
                                int idProduto = rs.getInt("id_produto");
                                String nomeProduto = rs.getString("nome_produto");
                                double qtdNum = rs.getDouble("quantidade");
                                String qtdFormatada = df.format(qtdNum);
                                String unidade = rs.getString("unidade_final");
                                boolean jaSeparadoBanco = rs.getInt("ja_separado") > 0;

                                carregados.add(new InsumoModelo(
                                        idInsumoFicha,
                                        idProduto,
                                        nomeProduto,
                                        qtdFormatada,
                                        qtdNum,
                                        unidade,
                                        jaSeparadoBanco
                                ));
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
            tvProgressoPorcentagem.setText("(0%)");
            todosMarcados = false;
            if (btnMarcarTudoInsumos != null) {
                btnMarcarTudoInsumos.setEnabled(false);
                btnMarcarTudoInsumos.setText("Marcar tudo");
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
        tvProgressoPorcentagem.setText("(" + porcentagem + "%)");

        todosMarcados = (itensMarcados == totalItens);
        if (btnMarcarTudoInsumos != null) {
            btnMarcarTudoInsumos.setEnabled(true);
            btnMarcarTudoInsumos.setText(todosMarcados ? "Desmarcar tudo" : "Marcar tudo");
        }

        salvarEstadoChecklistNoCache();
    }

    private void salvarEstadoChecklistNoCache() {
        if (carregandoDados || receitaAtualSelecionada == null || listaInsumosAtual.isEmpty() || getContext() == null) return;
        CacheManager.salvarJson(getContext(), gerarChaveCacheItens(receitaAtualSelecionada), serializarInsumos(listaInsumosAtual));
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
            boolean houveItemJaBaixado = false;
            for (InsumoModelo insumo : listaInsumosAtual) {
                // Mantém marcados os itens que já foram efetivamente baixados no estoque (Web/Mobile)
                if (insumo.isJaConfirmadoBanco()) {
                    insumo.setMarcado(true);
                    houveItemJaBaixado = true;
                } else {
                    insumo.setMarcado(false);
                }
            }
            adapter.notifyDataSetChanged();
            atualizarProgresso();

            if (houveItemJaBaixado) {
                Toast.makeText(getContext(), "Itens pendentes desmarcados. Itens já baixados no estoque foram mantidos.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void confirmarSeparacao() {
        if (receitaAtualSelecionada == null || listaInsumosAtual.isEmpty()) {
            Toast.makeText(getContext(), "Nenhuma receita disponível.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<InsumoModelo> novosItensParaBaixar = new ArrayList<>();
        int totalJaConfirmados = 0;

        for (InsumoModelo insumo : listaInsumosAtual) {
            if (insumo.isJaConfirmadoBanco()) {
                totalJaConfirmados++;
            } else if (insumo.isMarcado()) {
                novosItensParaBaixar.add(insumo);
            }
        }

        if (novosItensParaBaixar.isEmpty()) {
            if (totalJaConfirmados > 0) {
                Toast.makeText(getContext(), "Todos os itens marcados já foram baixados no estoque!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Marque pelo menos um insumo antes de confirmar a separação!", Toast.LENGTH_LONG).show();
            }
            return;
        }

        SharedPreferences prefs = requireContext().getSharedPreferences("SessaoApp", Context.MODE_PRIVATE);
        int idUsuarioLogado = prefs.getInt("id_usuario", prefs.getInt("ID_USUARIO", 1));

        // Trava de concorrência contra cliques duplos
        btnConfirmarInsumos.setEnabled(false);
        if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);

        final ReceitaModelo receitaAlvo = receitaAtualSelecionada;

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            EstoqueFefoHelper.ResultadoBaixa resultado = EstoqueFefoHelper.confirmarSeparacaoEmLote(
                    novosItensParaBaixar,
                    receitaAlvo.getIdCurso(),
                    receitaAlvo.getIdCursoFicha(),
                    idUsuarioLogado
            );

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                    btnConfirmarInsumos.setEnabled(true);

                    if (resultado.sucesso) {
                        for (InsumoModelo item : novosItensParaBaixar) {
                            item.setJaConfirmadoBanco(true);
                        }
                        if (adapter != null) adapter.notifyDataSetChanged();
                        atualizarProgresso();
                        Toast.makeText(getContext(), resultado.mensagem, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(getContext(), resultado.mensagem, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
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
                obj.put("id_agendamento", r.getIdAgendamento());
                obj.put("id_turma", r.getIdTurma());
                obj.put("id_curso", r.getIdCurso());
                obj.put("id_curso_ficha", r.getIdCursoFicha());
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
                        obj.getString("nome_laboratorio"),
                        obj.optInt("id_agendamento", -1),
                        obj.optInt("id_turma", -1),
                        obj.optInt("id_curso", -1),
                        obj.optInt("id_curso_ficha", -1)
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
                obj.put("id_insumo_ficha", item.getIdInsumoFicha());
                obj.put("id_produto", item.getIdProduto());
                obj.put("nome_produto", item.getNomeInsumo() != null ? item.getNomeInsumo() : "");
                obj.put("quantidade", item.getQuantidade() != null ? item.getQuantidade() : "0");
                obj.put("quantidade_num", item.getQuantidadeNumerica());
                obj.put("unidade", item.getUnidadeMedida() != null ? item.getUnidadeMedida() : "");
                obj.put("marcado", item.isMarcado());
                obj.put("ja_confirmado_banco", item.isJaConfirmadoBanco());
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
                boolean jaConfirmado = obj.optBoolean("ja_confirmado_banco", false);
                InsumoModelo insumo = new InsumoModelo(
                        obj.getInt("id_insumo_ficha"),
                        obj.optInt("id_produto", -1),
                        obj.getString("nome_produto"),
                        obj.getString("quantidade"),
                        obj.optDouble("quantidade_num", 0.0),
                        obj.getString("unidade"),
                        jaConfirmado
                );
                if (!jaConfirmado) {
                    insumo.setMarcado(obj.optBoolean("marcado", false));
                }
                lista.add(insumo);
            }
        } catch (Exception ignored) {}
        return lista;
    }
}