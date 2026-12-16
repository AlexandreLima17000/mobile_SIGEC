package com.example.mobilesigec.ui.checkout;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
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
import com.example.mobilesigec.model.ReceitaModelo;
import com.example.mobilesigec.model.UtensilioModelo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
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

    private MaterialButton btnMarcarTudoUtensilios;
    private boolean todosMarcados = false;

    private MaterialButton btnLimparUtensilios;
    private MaterialButton btnConfirmarUtensilios;

    private int idFichaAtual = -1;
    private boolean carregandoDados = false;

    public ChecklistUtensiliosFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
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

        btnMarcarTudoUtensilios = view.findViewById(R.id.btn_marcar_tudo_utensilios);
        if (btnMarcarTudoUtensilios != null) {
            btnMarcarTudoUtensilios.setOnClickListener(v -> marcarOuDesmarcarTodos(!todosMarcados));
        }

        btnLimparUtensilios = view.findViewById(R.id.btn_limpar_utensilios);
        btnConfirmarUtensilios = view.findViewById(R.id.btn_confirmar_utensilios);

        if (btnLimparUtensilios != null) {
            btnLimparUtensilios.setOnClickListener(v -> limparChecklist());
        }
        if (btnConfirmarUtensilios != null) {
            btnConfirmarUtensilios.setOnClickListener(v -> confirmarUtensilios());
        }

        if (swipeRefreshUtensilios != null) {
            swipeRefreshUtensilios.setColorSchemeColors(
                    Color.parseColor("#002747"),
                    Color.parseColor("#F7941D")
            );
            swipeRefreshUtensilios.setOnRefreshListener(() -> carregarReceitasNoSpinner(true));
        }

        carregarReceitasNoSpinner(false);
    }

    private void abrirDialogoAvisoAvaria(UtensilioModelo utensilio) {
        if (getContext() == null || utensilio == null) return;

        String estado = utensilio.getEstadoAtual();
        String rotulo = "DANIFICADO".equals(estado) ? "Danificado" : "Em Manutenção";
        String mensagem = "O utensílio \"" + utensilio.getNomeUtensilio() + "\" está " + rotulo
                + " e não pode ser selecionado para retirada.";
        if (utensilio.getObservacao() != null && !utensilio.getObservacao().trim().isEmpty()) {
            mensagem += "\n\nObservação: " + utensilio.getObservacao().trim();
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Utensílio " + rotulo)
                .setMessage(mensagem)
                .setPositiveButton("Solicitar Utensílio Extra", (dialog, which) -> abrirDialogoSolicitarExtra(utensilio))
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void abrirDialogoSolicitarExtra(@Nullable UtensilioModelo itemAvariado) {
        if (getContext() == null) return;

        android.widget.LinearLayout layout = new android.widget.LinearLayout(requireContext());
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, 0);

        final EditText etNome = new EditText(requireContext());
        etNome.setHint("Nome do utensílio");
        etNome.setText(itemAvariado != null ? itemAvariado.getNomeUtensilio() : "");
        layout.addView(etNome);

        final EditText etQtd = new EditText(requireContext());
        etQtd.setHint("Quantidade");
        etQtd.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etQtd.setText(itemAvariado != null ? "1" : "");
        layout.addView(etQtd);

        final EditText etObs = new EditText(requireContext());
        etObs.setHint("Observação / Justificativa");
        if (itemAvariado != null) {
            String obsItem = itemAvariado.getObservacao() != null && !itemAvariado.getObservacao().isEmpty()
                    ? " — " + itemAvariado.getObservacao()
                    : "";
            etObs.setText("Solicitação extra: " + itemAvariado.getNomeUtensilio() + " (" + itemAvariado.getEstadoAtual() + obsItem + ")");
        }
        layout.addView(etObs);

        new AlertDialog.Builder(requireContext())
                .setTitle("Solicitar Utensílio Extra")
                .setView(layout)
                .setPositiveButton("Solicitar", (dialog, which) -> {
                    String nome = etNome.getText().toString().trim();
                    String qtdStr = etQtd.getText().toString().trim();
                    String obs = etObs.getText().toString().trim();

                    if (nome.isEmpty() || qtdStr.isEmpty()) {
                        Toast.makeText(getContext(), "Informe o nome e a quantidade.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int qtd = Integer.parseInt(qtdStr);
                    if (qtd <= 0) {
                        Toast.makeText(getContext(), "Quantidade deve ser maior que zero.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    registrarSolicitacaoExtraNoBanco(nome, qtd, obs);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void registrarSolicitacaoExtraNoBanco(String nomeUtensilio, int quantidade, String observacao) {
        SharedPreferences prefs = requireContext().getSharedPreferences("SessaoApp", Context.MODE_PRIVATE);
        final int idUsuario = prefs.getInt("id_usuario", prefs.getInt("ID_USUARIO", 1));
        final int idTurma = prefs.getInt("id_turma_selecionada", -1);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            boolean ok = false;
            try (Connection con = ConexaoMySQL.conectar()) {
                if (con != null) {
                    String sql = "INSERT INTO solicitacao_extra (tipo_item, nome_item, quantidade, justificativa, id_turma, id_usuario, situacao) " +
                            "VALUES ('UTENSILIO', ?, ?, ?, ?, ?, 'P')";
                    try (PreparedStatement stmt = con.prepareStatement(sql)) {
                        stmt.setString(1, nomeUtensilio);
                        stmt.setInt(2, quantidade);
                        stmt.setString(3, observacao);
                        if (idTurma > 0) stmt.setInt(4, idTurma);
                        else stmt.setNull(4, java.sql.Types.INTEGER);
                        stmt.setInt(5, idUsuario);
                        ok = stmt.executeUpdate() > 0;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            final boolean finalOk = ok;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> Toast.makeText(
                        getContext(),
                        finalOk ? "Solicitação de utensílio extra registrada!" : "Não foi possível registrar a solicitação extra.",
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    private void encerrarAnimacaoRefresh() {
        if (swipeRefreshUtensilios != null && swipeRefreshUtensilios.isRefreshing()) {
            swipeRefreshUtensilios.setRefreshing(false);
        }
    }

    private void mostrarNenhumaReceitaDisponivel() {
        if (getContext() == null) return;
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

        idFichaAtual = -1;
        listaUtensiliosAtual.clear();
        atualizarProgresso();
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
        String chaveCacheReceitasSemana = CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_receitas_semana_"
                + idUsuarioLogado + "_" + idTurmaSelecionada + "_" + semanaAtual;

        if (forcarAtualizacao) {
            CacheManager.invalidarChave(requireContext(), chaveCacheReceitasSemana);
            if (idFichaAtual != -1) {
                CacheManager.invalidarChave(requireContext(), CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_itens_" + idFichaAtual);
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

                                listaReceitas.add(new ReceitaModelo(
                                        rs.getInt("id_ficha"),
                                        nomeExibicao,
                                        nomeTurma,
                                        nomeLab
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
                CacheManager.salvarJson(getContext(), chaveCacheReceitasSemana, serializarReceitasSpinner(listaReceitas));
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
        carregarUtensiliosDaReceita(inicial.getIdReceita(), forcarAtualizacaoItens);

        spinnerReceitas.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ReceitaModelo receitaSelecionada = (ReceitaModelo) parent.getItemAtPosition(position);
                if (receitaSelecionada.getIdReceita() != idFichaAtual) {
                    atualizarCabecalhoReceita(receitaSelecionada);
                    carregarUtensiliosDaReceita(receitaSelecionada.getIdReceita(), forcarAtualizacaoItens);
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

    private boolean tabelaExiste(Connection con, String nomeTabela) {
        try {
            DatabaseMetaData meta = con.getMetaData();
            try (ResultSet rs = meta.getTables(con.getCatalog(), null, nomeTabela, new String[]{"TABLE"})) {
                if (rs.next()) return true;
            }
            try (ResultSet rs = meta.getTables(con.getCatalog(), null, nomeTabela.toUpperCase(Locale.ROOT), new String[]{"TABLE"})) {
                if (rs.next()) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void carregarUtensiliosDaReceita(int idFicha, boolean forcarAtualizacao) {
        if (getContext() == null) {
            encerrarAnimacaoRefresh();
            return;
        }

        this.idFichaAtual = idFicha;
        this.carregandoDados = true;

        listaUtensiliosAtual.clear();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        final String chaveCacheItens = CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_itens_" + idFicha;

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
                    boolean temUtensilioFicha = tabelaExiste(con, "utensilio_ficha");
                    String sql;

                    if (temUtensilioFicha) {
                        sql = "SELECT u.id_utensilio, u.nome_utensilio, " +
                                "COALESCE(u.quantidade, 1) AS quantidade, " +
                                "COALESCE(cu.estado_atual, 'PRONTO') AS estado_atual, " +
                                "COALESCE(cu.observacao, '') AS observacao, " +
                                "CASE WHEN cu.data_hora_saida IS NOT NULL AND cu.data_hora_entrada IS NULL THEN 1 ELSE 0 END AS em_uso " +
                                "FROM utensilio_ficha uf " +
                                "INNER JOIN utensilio u ON u.id_utensilio = uf.id_utensilio " +
                                "LEFT JOIN checklist_utensilio cu ON cu.id_utensilio = uf.id_utensilio " +
                                "   AND (cu.situacao = 'A' OR cu.situacao IS NULL OR cu.situacao = '') " +
                                "WHERE uf.id_ficha = ? " +
                                "ORDER BY u.nome_utensilio ASC";
                    } else {
                        sql = "SELECT u.id_utensilio, u.nome_utensilio, " +
                                "COALESCE(u.quantidade, 1) AS quantidade, " +
                                "COALESCE(cu.estado_atual, 'PRONTO') AS estado_atual, " +
                                "COALESCE(cu.observacao, '') AS observacao, " +
                                "CASE WHEN cu.data_hora_saida IS NOT NULL AND cu.data_hora_entrada IS NULL THEN 1 ELSE 0 END AS em_uso " +
                                "FROM checklist_utensilio cu " +
                                "INNER JOIN utensilio u ON u.id_utensilio = cu.id_utensilio " +
                                "WHERE (cu.situacao = 'A' OR cu.situacao IS NULL OR cu.situacao = '') " +
                                "ORDER BY u.nome_utensilio ASC";
                    }

                    try (PreparedStatement stmt = con.prepareStatement(sql)) {
                        if (temUtensilioFicha) {
                            stmt.setInt(1, idFicha);
                        }
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                int idUtensilio = rs.getInt("id_utensilio");
                                String nome = rs.getString("nome_utensilio");
                                String qtd = String.valueOf(rs.getInt("quantidade"));
                                String estadoAtual = rs.getString("estado_atual");
                                String observacao = rs.getString("observacao");
                                boolean emUso = rs.getInt("em_uso") > 0;

                                carregados.add(new UtensilioModelo(
                                        idUtensilio,
                                        nome,
                                        qtd,
                                        estadoAtual,
                                        observacao,
                                        emUso,
                                        emUso
                                ));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                final String erroUtensilios = e.getMessage();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Erro Utensílios: " + erroUtensilios, Toast.LENGTH_LONG).show()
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
        adapter = new UtensilioAdapter(
                listaUtensiliosAtual,
                this::atualizarProgresso,
                this::abrirDialogoAvisoAvaria
        );
        rvUtensilios.setAdapter(adapter);
        atualizarProgresso();
    }

    private void atualizarProgresso() {
        if (listaUtensiliosAtual == null || listaUtensiliosAtual.isEmpty()) {
            progressBarUtensilios.setProgress(0);
            tvProgressoTexto.setText("0 de 0 itens marcados");
            tvProgressoPorcentagem.setText("(0%)");
            todosMarcados = false;
            if (btnMarcarTudoUtensilios != null) {
                btnMarcarTudoUtensilios.setEnabled(false);
                btnMarcarTudoUtensilios.setText("Marcar tudo");
            }
            return;
        }

        int totalItens = 0;
        int itensMarcados = 0;

        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (!utensilio.isAvariadoOuManutencao()) {
                totalItens++;
                if (utensilio.isMarcado()) itensMarcados++;
            }
        }

        int porcentagem = totalItens > 0 ? (int) (((float) itensMarcados / totalItens) * 100) : 0;

        progressBarUtensilios.setProgress(porcentagem);
        tvProgressoTexto.setText(itensMarcados + " de " + totalItens + " itens marcados");
        tvProgressoPorcentagem.setText("(" + porcentagem + "%)");

        todosMarcados = (totalItens > 0 && itensMarcados == totalItens);
        if (btnMarcarTudoUtensilios != null) {
            btnMarcarTudoUtensilios.setEnabled(totalItens > 0);
            btnMarcarTudoUtensilios.setText(todosMarcados ? "Desmarcar tudo" : "Marcar tudo");
        }

        salvarEstadoChecklistNoCache();
    }

    private void salvarEstadoChecklistNoCache() {
        if (carregandoDados || idFichaAtual == -1 || listaUtensiliosAtual.isEmpty() || getContext() == null) return;
        String chaveCacheItens = CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_itens_" + idFichaAtual;
        CacheManager.salvarJson(getContext(), chaveCacheItens, serializarUtensilios(listaUtensiliosAtual));
    }

    private void marcarOuDesmarcarTodos(boolean marcar) {
        if (listaUtensiliosAtual == null || listaUtensiliosAtual.isEmpty() || adapter == null) {
            return;
        }
        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (!utensilio.isAvariadoOuManutencao()) {
                utensilio.setMarcado(marcar);
            }
        }
        adapter.notifyDataSetChanged();
        atualizarProgresso();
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
        Object itemSelecionado = spinnerReceitas.getSelectedItem();

        if (!(itemSelecionado instanceof ReceitaModelo)) {
            Toast.makeText(getContext(), "Nenhuma receita disponível.", Toast.LENGTH_SHORT).show();
            return;
        }

        ReceitaModelo receitaSelecionada = (ReceitaModelo) itemSelecionado;
        if (receitaSelecionada == null || listaUtensiliosAtual.isEmpty()) {
            Toast.makeText(getContext(), "Nenhuma receita disponível.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<UtensilioModelo> utensiliosUtilizados = new ArrayList<>();
        for (UtensilioModelo utensilio : listaUtensiliosAtual) {
            if (utensilio.isMarcado()) {
                if (utensilio.isAvariadoOuManutencao()) {
                    abrirDialogoAvisoAvaria(utensilio);
                    return;
                }
                if (utensilio.isEmUso()) {
                    Toast.makeText(getContext(),
                            "O utensílio '" + utensilio.getNomeUtensilio() + "' já está EM USO.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                utensiliosUtilizados.add(utensilio);
            }
        }

        if (utensiliosUtilizados.isEmpty()) {
            Toast.makeText(getContext(), "Marque pelo menos um utensílio utilizado antes de confirmar!", Toast.LENGTH_LONG).show();
            return;
        }

        btnConfirmarUtensilios.setEnabled(false);
        if (progressLoading != null) {
            progressLoading.setVisibility(View.VISIBLE);
        }

        final int fichaAlvo = receitaSelecionada.getIdReceita();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            boolean sucesso = false;
            String mensagemErro = null;

            try (Connection con = ConexaoMySQL.conectar()) {
                if (con == null) {
                    throw new IllegalStateException("Não foi possível conectar ao banco de dados.");
                }

                con.setAutoCommit(false);

                String sqlInativar = "UPDATE checklist_utensilio SET situacao = 'I' " +
                        "WHERE id_utensilio = ? AND (situacao = 'A' OR situacao IS NULL OR situacao = '')";
                String sqlInserir = "INSERT INTO checklist_utensilio " +
                        "(id_utensilio, estado_anterior, estado_atual, data_hora_saida, data_hora_entrada, observacao, situacao) " +
                        "VALUES (?, 'PRONTO', 'PRONTO', NOW(), NULL, 'Retirado para aula', 'A')";

                try (PreparedStatement stmtInativar = con.prepareStatement(sqlInativar);
                     PreparedStatement stmtInserir = con.prepareStatement(sqlInserir)) {

                    for (UtensilioModelo utensilio : utensiliosUtilizados) {
                        stmtInativar.setInt(1, utensilio.getIdUtensilio());
                        stmtInativar.executeUpdate();

                        stmtInserir.setInt(1, utensilio.getIdUtensilio());
                        stmtInserir.executeUpdate();
                    }
                }

                con.commit();
                sucesso = true;
            } catch (Exception e) {
                e.printStackTrace();
                mensagemErro = e.getMessage();
            }

            final boolean finalSucesso = sucesso;
            final String finalErro = mensagemErro;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisibility(View.GONE);
                    }
                    btnConfirmarUtensilios.setEnabled(true);

                    if (finalSucesso) {
                        if (getContext() != null) {
                            CacheManager.invalidarChave(
                                    getContext(),
                                    CacheManager.CHAVE_CHECKLIST_UTENSILIOS + "_itens_" + fichaAlvo
                            );
                        }
                        Toast.makeText(getContext(), "Retirada de utensílios registrada com sucesso!", Toast.LENGTH_LONG).show();
                        carregarUtensiliosDaReceita(fichaAlvo, true);
                    } else {
                        Toast.makeText(
                                getContext(),
                                "Erro ao confirmar: " + (finalErro != null ? finalErro : "Falha na operação."),
                                Toast.LENGTH_LONG
                        ).show();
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

    private String serializarUtensilios(List<UtensilioModelo> lista) {
        JSONArray array = new JSONArray();
        for (UtensilioModelo item : lista) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id_utensilio", item.getIdUtensilio());
                obj.put("nome_utensilio", item.getNomeUtensilio() != null ? item.getNomeUtensilio() : "");
                obj.put("quantidade", item.getQuantidade() != null ? item.getQuantidade() : "1");
                obj.put("estado_atual", item.getEstadoAtual() != null ? item.getEstadoAtual() : "PRONTO");
                obj.put("observacao", item.getObservacao() != null ? item.getObservacao() : "");
                obj.put("em_uso", item.isEmUso());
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
                        obj.optString("observacao", ""),
                        obj.optBoolean("em_uso", false),
                        obj.optBoolean("ja_retirado", false)
                );
                utensilio.setMarcado(obj.optBoolean("marcado", false));
                lista.add(utensilio);
            }
        } catch (Exception ignored) {}
        return lista;
    }
}