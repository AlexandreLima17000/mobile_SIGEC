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
import com.example.mobilesigec.adapter.UtensilioAdapter;
import com.example.mobilesigec.database.ConexaoMySQL;
import com.example.mobilesigec.database.EstoqueFefoHelper;
import com.example.mobilesigec.model.ReceitaModelo;
import com.example.mobilesigec.model.UtensilioModelo;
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
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChecklistUtensiliosFragment extends Fragment {

    private SwipeRefreshLayout swipeRefreshUtensilios;
    private Spinner spinnerReceitas;
    private TextView tvReceitaSelecionada;
    private TextView tvLaboratorioSelecionado;
    private TextView tvTurmaSelecionada;

    private RecyclerView rvUtensilios;
    private UtensilioAdapter adapter;
    private final List<UtensilioModelo> listaUtensiliosAtual = new ArrayList<>();
    private LinearProgressIndicator progressBarUtensilios;
    private TextView tvProgressoTexto;
    private TextView tvProgressoPorcentagem;
    private ProgressBar progressLoading;

    private MaterialButton btnLimparUtensilios;
    private MaterialButton btnConfirmarUtensilios;
    private MaterialButton btnDevolverUtensilios;

    private ReceitaModelo receitaAtualSelecionada = null;
    private boolean carregandoDados = false;

    public ChecklistUtensiliosFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (getActivity() != null && getActivity().getWindow() != null) {
            android.view.Window window = getActivity().getWindow();
            window.setStatusBarColor(Color.parseColor("#002747"));
            View decorView = window.getDecorView();
            decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        return inflater.inflate(R.layout.fragment_checklist_utensilios, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        swipeRefreshUtensilios = view.findViewById(R.id.swipe_refresh_utensilios);
        spinnerReceitas = view.findViewById(R.id.spinner_receitas_utensilios);
        tvReceitaSelecionada = view.findViewById(R.id.tv_receita_selecionada_utensilios);
        tvLaboratorioSelecionado = view.findViewById(R.id.tv_laboratorio_selecionado_utensilios);
        tvTurmaSelecionada = view.findViewById(R.id.tv_turma_selecionada_utensilios);

        rvUtensilios = view.findViewById(R.id.rv_utensilios);
        rvUtensilios.setLayoutManager(new LinearLayoutManager(getContext()));

        progressBarUtensilios = view.findViewById(R.id.progress_bar_utensilios);
        progressBarUtensilios.setIndicatorColor(Color.parseColor("#F7941D"));
        tvProgressoTexto = view.findViewById(R.id.tv_progresso_texto_utensilios);
        tvProgressoPorcentagem = view.findViewById(R.id.tv_progresso_porcentagem_utensilios);
        progressLoading = view.findViewById(R.id.progress_loading_utensilios);

        btnLimparUtensilios = view.findViewById(R.id.btn_limpar_utensilios);
        btnConfirmarUtensilios = view.findViewById(R.id.btn_confirmar_utensilios);
        btnDevolverUtensilios = view.findViewById(R.id.btn_devolver_utensilios);

        btnDevolverUtensilios.setOnClickListener(v -> abrirDialogDevolucao());
        btnLimparUtensilios.setOnClickListener(v -> limparChecklist());
        btnConfirmarUtensilios.setOnClickListener(v -> confirmarUtensilios());

        if (swipeRefreshUtensilios != null) {
            swipeRefreshUtensilios.setColorSchemeColors(
                    Color.parseColor("#002747"),
                    Color.parseColor("#F7941D")
            );
            swipeRefreshUtensilios.setOnRefreshListener(() -> carregarReceitasNoSpinner(true));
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

        int corAzul = androidx.core.content.ContextCompat.getColor(activity, R.color.primary);
        int corBranca = androidx.core.content.ContextCompat.getColor(activity, R.color.white);

        androidx.appcompat.app.ActionBar actionBar = activity.getSupportActionBar();
        if (actionBar != null) {
            actionBar.setElevation(0f);
            actionBar.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(ativarAzul ? corAzul : corBranca));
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
        if (swipeRefreshUtensilios != null && swipeRefreshUtensilios.isRefreshing()) {
            swipeRefreshUtensilios.setRefreshing(false);
        }
    }

    private String gerarChaveCacheItens(ReceitaModelo receita) {
        return CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_itens_ag_"
                + receita.getIdAgendamento() + "_f_" + receita.getIdReceita();
    }

    private void mostrarNenhumaReceitaDisponivel() {
        if (!isAdded() || getContext() == null) return;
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
        rvUtensilios.setAdapter(null);

        receitaAtualSelecionada = null;
        listaUtensiliosAtual.clear();
        atualizarProgresso();
        encerrarAnimacaoRefresh();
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
        String chaveCacheReceitas = CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_receitas_semana_v2_"
                + idUsuarioLogado + "_" + idTurmaSelecionada + "_" + semanaAtual;

        if (forcarAtualizacao) {
            CacheManager.invalidarChave(requireContext(), chaveCacheReceitas);
            if (receitaAtualSelecionada != null) {
                CacheManager.invalidarChave(requireContext(), gerarChaveCacheItens(receitaAtualSelecionada));
            }
        } else {
            String jsonReceitasCache = CacheManager.obterJson(requireContext(), chaveCacheReceitas, CacheManager.TEMPO_EXPIRACAO_PADRAO);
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
                    // Mesmo padrão do Checklist de Insumos: vínculo direto por agendamento.id_turma
                    StringBuilder sql = new StringBuilder();
                    sql.append("SELECT DISTINCT a.id_agendamento, f.id_ficha, f.nome_ficha, ")
                            .append("t.id_turma, t.nome_turma, t.id_curso, l.nome_laboratorio, a.data, ")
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

                                listaReceitas.add(new ReceitaModelo(
                                        rs.getInt("id_ficha"),
                                        nomeExibicao,
                                        nomeTurma,
                                        nomeLab,
                                        rs.getInt("id_agendamento"),
                                        rs.getInt("id_turma"),
                                        rs.getInt("id_curso"),
                                        -1
                                ));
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
                CacheManager.salvarJson(getContext(), chaveCacheReceitas, serializarReceitasSpinner(listaReceitas));
            }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisibility(View.GONE);
                    }
                    encerrarAnimacaoRefresh();

                    if (getContext() == null) return;

                    if (listaReceitas.isEmpty()) {
                        mostrarNenhumaReceitaDisponivel();
                        return;
                    }

                    spinnerReceitas.setEnabled(true);
                    configurarSpinnerReceitas(listaReceitas, forcarAtualizacao);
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
        carregarUtensiliosDaReceita(inicial, forcarAtualizacaoItens);

        spinnerReceitas.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ReceitaModelo receitaSelecionada = (ReceitaModelo) parent.getItemAtPosition(position);
                if (receitaAtualSelecionada == null ||
                        receitaSelecionada.getIdAgendamento() != receitaAtualSelecionada.getIdAgendamento()) {
                    atualizarCabecalhoReceita(receitaSelecionada);
                    carregarUtensiliosDaReceita(receitaSelecionada, forcarAtualizacaoItens);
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

    private void carregarUtensiliosDaReceita(ReceitaModelo receita, boolean forcarAtualizacao) {
        if (getContext() == null || receita == null) {
            encerrarAnimacaoRefresh();
            return;
        }

        this.receitaAtualSelecionada = receita;
        this.carregandoDados = true;

        listaUtensiliosAtual.clear();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        final String chaveCacheItens = gerarChaveCacheItens(receita);

        if (!forcarAtualizacao) {
            String jsonItensCache = CacheManager.obterJson(requireContext(), chaveCacheItens, CacheManager.TEMPO_EXPIRACAO_PADRAO);
            if (jsonItensCache != null) {
                List<UtensilioModelo> utensiliosCache = desserializarUtensilios(jsonItensCache);
                if (!utensiliosCache.isEmpty()) {
                    listaUtensiliosAtual.addAll(utensiliosCache);
                    this.carregandoDados = false;
                    exibirListaUtensilios();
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
            List<UtensilioModelo> carregados = new ArrayList<>();
            boolean conexaoOk = false;

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    conexaoOk = true;

                    Set<String> colsCu = EstoqueFefoHelper.obterColunasTabela(con, "checklist_utensilio");
                    Set<String> colsU = EstoqueFefoHelper.obterColunasTabela(con, "utensilio");

                    String colQtdCu = EstoqueFefoHelper.escolherColuna(colsCu, "quantidade", "qtd", "quantidade_necessaria");
                    String colQtdU = EstoqueFefoHelper.escolherColuna(colsU, "quantidade", "qtd", "quantidade_total", "estoque");

                    String colSaida = EstoqueFefoHelper.escolherColuna(colsCu, "data_hora_saida", "data_saida");
                    String colEntrada = EstoqueFefoHelper.escolherColuna(colsCu, "data_hora_entrada", "data_entrada");
                    String colEstadoCu = EstoqueFefoHelper.escolherColuna(colsCu, "estado_atual", "status");
                    String colEstadoU = EstoqueFefoHelper.escolherColuna(colsU, "estado_atual", "status", "situacao");
                    String colSituacaoCu = EstoqueFefoHelper.escolherColuna(colsCu, "situacao");

// Monta a expressão de quantidade apenas com colunas que realmente existem
                    String exprQtd;
                    if (colQtdCu != null && colQtdU != null) {
                        exprQtd = "COALESCE(cu." + colQtdCu + ", u." + colQtdU + ", 1)";
                    } else if (colQtdCu != null) {
                        exprQtd = "COALESCE(cu." + colQtdCu + ", 1)";
                    } else if (colQtdU != null) {
                        exprQtd = "COALESCE(u." + colQtdU + ", 1)";
                    } else {
                        exprQtd = "1";
                    }

                    String exprEstado = (colEstadoCu != null)
                            ? "COALESCE(cu." + colEstadoCu + ", " + (colEstadoU != null ? "u." + colEstadoU + ", " : "") + "'PRONTO')"
                            : (colEstadoU != null ? "COALESCE(u." + colEstadoU + ", 'PRONTO')" : "'PRONTO'");

                    String exprRetirado;
                    if (colSaida != null && colEntrada != null) {
                        exprRetirado = "CASE WHEN cu." + colSaida + " IS NOT NULL AND DATE(cu." + colSaida + ") = CURDATE() " +
                                "AND (cu." + colEntrada + " IS NULL OR cu." + colEntrada + " < cu." + colSaida + ") THEN 1 ELSE 0 END";
                    } else if (colSaida != null) {
                        exprRetirado = "CASE WHEN cu." + colSaida + " IS NOT NULL AND DATE(cu." + colSaida + ") = CURDATE() THEN 1 ELSE 0 END";
                    } else {
                        exprRetirado = "0";
                    }

                    StringBuilder sql = new StringBuilder();
                    sql.append("SELECT u.id_utensilio, u.nome_utensilio, ")
                            .append(exprQtd).append(" AS quantidade, ")
                            .append(exprEstado).append(" AS estado_final, ")
                            .append(exprRetirado).append(" AS ja_retirado ")
                            .append("FROM checklist_utensilio cu ")
                            .append("INNER JOIN utensilio u ON cu.id_utensilio = u.id_utensilio ")
                            .append("WHERE cu.id_ficha = ? ");

                    if (colSituacaoCu != null) {
                        sql.append("AND (cu.").append(colSituacaoCu).append(" = 'A' OR cu.").append(colSituacaoCu).append(" IS NULL OR cu.").append(colSituacaoCu).append(" = '') ");
                    }
                    sql.append("ORDER BY u.nome_utensilio ASC");

                    try (PreparedStatement stmt = con.prepareStatement(sql.toString())) {
                        stmt.setInt(1, receita.getIdReceita());
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                int idUtensilio = rs.getInt("id_utensilio");
                                String nome = rs.getString("nome_utensilio");
                                String qtd = String.valueOf(rs.getInt("quantidade"));
                                String estado = rs.getString("estado_final");
                                boolean jaRetirado = rs.getInt("ja_retirado") > 0;

                                carregados.add(new UtensilioModelo(idUtensilio, nome, qtd, estado, jaRetirado));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                final String erroSql = e.getMessage();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Erro Utensílios: " + erroSql, Toast.LENGTH_LONG).show()
                    );
                }
            }

            final boolean finalConexaoOk = conexaoOk;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisibility(View.GONE);
                    }
                    listaUtensiliosAtual.clear();
                    listaUtensiliosAtual.addAll(carregados);
                    this.carregandoDados = false;

                    if (finalConexaoOk && !carregados.isEmpty() && getContext() != null) {
                        salvarEstadoChecklistNoCache();
                    }

                    exibirListaUtensilios();
                    encerrarAnimacaoRefresh();
                });
            }
        });
    }

    private void exibirListaUtensilios() {
        if (!isAdded()) return;
        adapter = new UtensilioAdapter(listaUtensiliosAtual, this::atualizarProgresso);
        rvUtensilios.setAdapter(adapter);
        atualizarProgresso();
    }

    private void atualizarProgresso() {
        if (listaUtensiliosAtual == null || listaUtensiliosAtual.isEmpty()) {
            progressBarUtensilios.setProgress(0);
            tvProgressoTexto.setText("0 de 0 itens marcados");
            tvProgressoPorcentagem.setText("0%");
            return;
        }

        int totalItens = listaUtensiliosAtual.size();
        int itensMarcados = 0;

        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (utensilio.isMarcado()) itensMarcados++;
        }

        int porcentagem = (int) (((float) itensMarcados / totalItens) * 100);

        progressBarUtensilios.setProgress(porcentagem);
        tvProgressoTexto.setText(itensMarcados + " de " + totalItens + " itens marcados");
        tvProgressoPorcentagem.setText(porcentagem + "%");

        salvarEstadoChecklistNoCache();
    }

    private void salvarEstadoChecklistNoCache() {
        if (carregandoDados || receitaAtualSelecionada == null || getContext() == null) return;
        CacheManager.salvarJson(getContext(), gerarChaveCacheItens(receitaAtualSelecionada), serializarUtensilios(listaUtensiliosAtual));
    }

    private void limparChecklist() {
        if (listaUtensiliosAtual != null && adapter != null) {
            for (UtensilioModelo utensilio : listaUtensiliosAtual) {
                utensilio.setMarcado(false);
            }
            adapter.notifyDataSetChanged();
            atualizarProgresso();
        }
    }

    private void confirmarUtensilios() {
        if (receitaAtualSelecionada == null || listaUtensiliosAtual.isEmpty()) {
            Toast.makeText(getContext(), "Nenhuma receita disponível.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<UtensilioModelo> utensiliosUtilizados = new ArrayList<>();
        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (utensilio.isMarcado()) {
                // Valida se o utensílio está fisicamente disponível (não danificado/manutenção)
                String estado = utensilio.getEstadoAtual();
                if ("DANIFICADO".equalsIgnoreCase(estado) || "EM_MANUTENCAO".equalsIgnoreCase(estado)) {
                    Toast.makeText(getContext(),
                            "O utensílio '" + utensilio.getNomeUtensilio() + "' está marcado como " + estado + " e não pode ser retirado.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                utensiliosUtilizados.add(utensilio);
            }
        }

        if (utensiliosUtilizados.isEmpty()) {
            Toast.makeText(getContext(), "Marque pelo menos um utensílio antes de confirmar a retirada!", Toast.LENGTH_LONG).show();
            return;
        }

        btnConfirmarUtensilios.setEnabled(false);
        if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);

        final ReceitaModelo receitaAlvo = receitaAtualSelecionada;

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            boolean sucesso = false;
            String erroMsg = "Erro ao processar a retirada dos utensílios.";

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    Set<String> colsCu = EstoqueFefoHelper.obterColunasTabela(con, "checklist_utensilio");
                    String colSaida = EstoqueFefoHelper.escolherColuna(colsCu, "data_hora_saida", "data_saida");
                    String colObs = EstoqueFefoHelper.escolherColuna(colsCu, "observacao", "obs");
                    String colEstado = EstoqueFefoHelper.escolherColuna(colsCu, "estado_atual", "status");

                    List<String> sets = new ArrayList<>();
                    if (colSaida != null) sets.add(colSaida + " = NOW()");
                    if (colObs != null) sets.add(colObs + " = 'Retirado para aula'");
                    if (colEstado != null) sets.add(colEstado + " = 'PRONTO'");

                    if (sets.isEmpty()) {
                        erroMsg = "Colunas de saída não encontradas em checklist_utensilio.";
                    } else {
                        con.setAutoCommit(false);
                        String sqlUtensilio = "UPDATE checklist_utensilio SET " + String.join(", ", sets) +
                                " WHERE id_ficha = ? AND id_utensilio = ?";

                        try (PreparedStatement stmtUtensilio = con.prepareStatement(sqlUtensilio)) {
                            for (UtensilioModelo utensilio : utensiliosUtilizados) {
                                stmtUtensilio.setInt(1, receitaAlvo.getIdReceita());
                                stmtUtensilio.setInt(2, utensilio.getIdUtensilio());
                                stmtUtensilio.addBatch();
                            }
                            stmtUtensilio.executeBatch();
                        }
                        con.commit();
                        sucesso = true;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                erroMsg = "Erro SQL: " + e.getMessage();
            }

            final boolean finalSucesso = sucesso;
            final String finalErro = erroMsg;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                    btnConfirmarUtensilios.setEnabled(true);

                    if (finalSucesso) {
                        for (UtensilioModelo u : utensiliosUtilizados) {
                            u.setJaRetirado(true);
                            u.setMarcado(true);
                        }
                        if (adapter != null) adapter.notifyDataSetChanged();
                        atualizarProgresso();

                        if (getContext() != null) {
                            CacheManager.invalidarChave(getContext(), gerarChaveCacheItens(receitaAlvo));
                        }
                        Toast.makeText(getContext(),
                                "Retirada de utensílios registrada com sucesso (" + utensiliosUtilizados.size() + " itens)!",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(getContext(), finalErro, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void abrirDialogDevolucao() {
        if (receitaAtualSelecionada == null || listaUtensiliosAtual.isEmpty()) {
            Toast.makeText(getContext(), "Nenhuma receita disponível.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<UtensilioModelo> utensiliosDevolvidos = new ArrayList<>();
        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (utensilio.isMarcado()) {
                utensiliosDevolvidos.add(utensilio);
            }
        }

        if (utensiliosDevolvidos.isEmpty()) {
            Toast.makeText(getContext(), "Marque os utensílios que deseja devolver.", Toast.LENGTH_LONG).show();
            return;
        }

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_devolver_utensilio, null);
        builder.setView(view);
        android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        Spinner spinnerEstado = view.findViewById(R.id.spinner_estado_utensilio);
        String[] estados = {"PRONTO", "DANIFICADO", "EM_MANUTENCAO"};
        ArrayAdapter<String> adapterEstado = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, estados);
        adapterEstado.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEstado.setAdapter(adapterEstado);

        android.widget.EditText etObservacao = view.findViewById(R.id.et_observacao_devolucao);

        view.findViewById(R.id.btn_cancelar_devolucao).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btn_confirmar_devolucao).setOnClickListener(v -> {
            String estadoAtual = spinnerEstado.getSelectedItem().toString();
            String observacao = etObservacao.getText().toString().trim();

            if (!"PRONTO".equals(estadoAtual) && observacao.isEmpty()) {
                etObservacao.setError("Descreva o problema/avaria para registro");
                return;
            }

            processarDevolucao(utensiliosDevolvidos, estadoAtual, observacao, receitaAtualSelecionada, dialog);
        });

        dialog.show();
    }

    private void processarDevolucao(List<UtensilioModelo> utensilios, String estadoAtual, String observacao,
                                    ReceitaModelo receitaAlvo, android.app.AlertDialog dialog) {
        btnDevolverUtensilios.setEnabled(false);
        if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);
        dialog.dismiss();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            boolean sucesso = false;
            String erroMsg = "Erro ao processar devolução no banco.";

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    Set<String> colsCu = EstoqueFefoHelper.obterColunasTabela(con, "checklist_utensilio");
                    Set<String> colsU = EstoqueFefoHelper.obterColunasTabela(con, "utensilio");

                    String colEntrada = EstoqueFefoHelper.escolherColuna(colsCu, "data_hora_entrada", "data_entrada");
                    String colEstadoCu = EstoqueFefoHelper.escolherColuna(colsCu, "estado_atual", "status");
                    String colObsCu = EstoqueFefoHelper.escolherColuna(colsCu, "observacao", "obs");

                    String colEstadoU = EstoqueFefoHelper.escolherColuna(colsU, "estado_atual", "status");

                    con.setAutoCommit(false);

                    // 1. Atualiza o checklist_utensilio
                    List<String> setsCu = new ArrayList<>();
                    if (colEntrada != null) setsCu.add(colEntrada + " = NOW()");
                    if (colEstadoCu != null) setsCu.add(colEstadoCu + " = ?");
                    if (colObsCu != null) setsCu.add(colObsCu + " = ?");

                    if (!setsCu.isEmpty()) {
                        String sqlDevolucao = "UPDATE checklist_utensilio SET " + String.join(", ", setsCu) +
                                " WHERE id_ficha = ? AND id_utensilio = ?";
                        try (PreparedStatement stmtDevolucao = con.prepareStatement(sqlDevolucao)) {
                            for (UtensilioModelo utensilio : utensilios) {
                                int idx = 1;
                                if (colEstadoCu != null) stmtDevolucao.setString(idx++, estadoAtual);
                                if (colObsCu != null) stmtDevolucao.setString(idx++, observacao.isEmpty() ? "Devolvido OK" : observacao);
                                stmtDevolucao.setInt(idx++, receitaAlvo.getIdReceita());
                                stmtDevolucao.setInt(idx++, utensilio.getIdUtensilio());
                                stmtDevolucao.addBatch();
                            }
                            stmtDevolucao.executeBatch();
                        }
                    }

                    // 2. Sincroniza também o status físico na tabela mestre 'utensilio' (se danificado/manutenção)
                    if (colEstadoU != null) {
                        String sqlUtensilioMestre = "UPDATE utensilio SET " + colEstadoU + " = ? WHERE id_utensilio = ?";
                        try (PreparedStatement stmtU = con.prepareStatement(sqlUtensilioMestre)) {
                            for (UtensilioModelo utensilio : utensilios) {
                                stmtU.setString(1, estadoAtual);
                                stmtU.setInt(2, utensilio.getIdUtensilio());
                                stmtU.addBatch();
                            }
                            stmtU.executeBatch();
                        }
                    }

                    con.commit();
                    sucesso = true;
                }
            } catch (Exception e) {
                e.printStackTrace();
                erroMsg = "Erro SQL na devolução: " + e.getMessage();
            }

            final boolean finalSucesso = sucesso;
            final String finalErro = erroMsg;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                    btnDevolverUtensilios.setEnabled(true);

                    if (finalSucesso) {
                        for (UtensilioModelo u : utensilios) {
                            u.setEstadoAtual(estadoAtual);
                            u.setJaRetirado(false);
                            u.setMarcado(false);
                        }
                        if (adapter != null) adapter.notifyDataSetChanged();
                        atualizarProgresso();

                        if (getContext() != null) {
                            CacheManager.invalidarChave(getContext(), gerarChaveCacheItens(receitaAlvo));
                        }
                        Toast.makeText(getContext(), "Devolução registrada com sucesso (" + estadoAtual + ")!", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(getContext(), finalErro, Toast.LENGTH_LONG).show();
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
                        -1
                ));
            }
        } catch (Exception ignored) {}
        return lista;
    }

    private String serializarUtensilios(List<UtensilioModelo> lista) {
        JSONArray array = new JSONArray();
        for (UtensilioModelo item : lista) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id_utensilio", item.getIdUtensilio());
                obj.put("nome_utensilio", item.getNomeUtensilio() != null ? item.getNomeUtensilio() : "");
                obj.put("quantidade", item.getQuantidade() != null ? item.getQuantidade() : "1");
                obj.put("estado_atual", item.getEstadoAtual() != null ? item.getEstadoAtual() : "PRONTO");
                obj.put("ja_retirado", item.isJaRetirado());
                obj.put("marcado", item.isMarcado());
                array.put(obj);
            } catch (Exception ignored) {}
        }
        return array.toString();
    }

    private List<UtensilioModelo> desserializarUtensilios(String json) {
        List<UtensilioModelo> lista = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                UtensilioModelo utensilio = new UtensilioModelo(
                        obj.getInt("id_utensilio"),
                        obj.getString("nome_utensilio"),
                        obj.getString("quantidade"),
                        obj.optString("estado_atual", "PRONTO"),
                        obj.optBoolean("ja_retirado", false)
                );
                utensilio.setMarcado(obj.optBoolean("marcado", false));
                lista.add(utensilio);
            }
        } catch (Exception ignored) {}
        return lista;
    }
}