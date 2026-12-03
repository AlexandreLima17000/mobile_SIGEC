package com.example.mobilesigec.database;

import com.example.mobilesigec.model.InsumoModelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EstoqueFefoHelper {

    public static class ResultadoBaixa {
        public final boolean sucesso;
        public final String mensagem;
        public final int itensProcessados;

        public ResultadoBaixa(boolean sucesso, String mensagem, int itensProcessados) {
            this.sucesso = sucesso;
            this.mensagem = mensagem;
            this.itensProcessados = itensProcessados;
        }
    }

    private static class LoteDisponivel {
        int idInsumo;
        double saldoAtual;

        LoteDisponivel(int idInsumo, double saldoAtual) {
            this.idInsumo = idInsumo;
            this.saldoAtual = saldoAtual;
        }
    }

    public static Set<String> obterColunasTabela(Connection con, String tabela) {
        Set<String> colunas = new HashSet<>();
        try (PreparedStatement stmt = con.prepareStatement("SELECT * FROM " + tabela + " LIMIT 1");
             ResultSet rs = stmt.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                colunas.add(meta.getColumnName(i).toLowerCase());
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return colunas;
    }

    public static String escolherColuna(Set<String> colunas, String... candidatas) {
        for (String c : candidatas) {
            if (colunas.contains(c.toLowerCase())) {
                return c;
            }
        }
        return null;
    }

    public static ResultadoBaixa confirmarSeparacaoEmLote(
            List<InsumoModelo> itensParaBaixar,
            int idCurso,
            int idCursoFicha,
            int idUsuario
    ) {
        if (itensParaBaixar == null || itensParaBaixar.isEmpty()) {
            return new ResultadoBaixa(false, "Nenhum novo insumo selecionado para baixar.", 0);
        }

        try (Connection con = ConexaoMySQL.conectar()) {
            if (con == null) {
                return new ResultadoBaixa(false, "Sem conexão com o banco de dados.", 0);
            }

            Set<String> colsInsumo = obterColunasTabela(con, "insumo");
            Set<String> colsMov = obterColunasTabela(con, "movimentacao_estoque");

            String colValidade = escolherColuna(colsInsumo, "validade", "data_validade", "dt_validade");
            String colSituacao = escolherColuna(colsInsumo, "situacao", "status", "ativo");

            // Ignora propositalmente id_insumo na movimentacao_estoque (padrão do Web)
            String colMovProduto = escolherColuna(colsMov, "id_produto");
            String colMovTipo = escolherColuna(colsMov, "tipo", "tipo_movimentacao", "operacao", "movimento");
            String colMovData = escolherColuna(colsMov, "data_movimentacao", "data", "dt_movimentacao", "created_at");
            String colMovCursoFicha = escolherColuna(colsMov, "id_curso_ficha");
            String colMovCurso = escolherColuna(colsMov, "id_curso");
            String colMovUsuario = escolherColuna(colsMov, "id_usuario");
            String colMovQtd = escolherColuna(colsMov, "quantidade", "qtd");
            String colMovObs = escolherColuna(colsMov, "observacao", "obs", "descricao");
            String colMovSituacao = escolherColuna(colsMov, "situacao", "status");

            con.setAutoCommit(false);

            try {
                // 1. Checagem de duplicidade direto por id_produto (sem JOIN em id_insumo)
                StringBuilder sqlCheckDup = new StringBuilder(
                        "SELECT COUNT(*) FROM movimentacao_estoque me WHERE me." +
                                (colMovProduto != null ? colMovProduto : "id_produto") + " = ?"
                );
                if (colMovTipo != null) {
                    sqlCheckDup.append(" AND me.").append(colMovTipo).append(" = 'SAIDA'");
                }
                if (colMovCursoFicha != null && idCursoFicha > 0) {
                    sqlCheckDup.append(" AND me.").append(colMovCursoFicha).append(" = ").append(idCursoFicha);
                } else if (colMovCurso != null && idCurso > 0) {
                    sqlCheckDup.append(" AND me.").append(colMovCurso).append(" = ").append(idCurso);
                } else if (colMovData != null) {
                    sqlCheckDup.append(" AND DATE(me.").append(colMovData).append(") = CURDATE()");
                }

                // 2. Busca lotes físicos na tabela 'insumo' ordenados por validade (FEFO)
                StringBuilder sqlLotes = new StringBuilder(
                        "SELECT id_insumo, quantidade FROM insumo WHERE id_produto = ? AND quantidade > 0"
                );
                if (colValidade != null) {
                    sqlLotes.append(" AND ").append(colValidade).append(" >= CURDATE()");
                }
                if (colSituacao != null) {
                    sqlLotes.append(" AND (").append(colSituacao).append(" = 'A' OR ").append(colSituacao).append(" = 'ATIVO' OR ").append(colSituacao).append(" = '1')");
                }
                if (colValidade != null) {
                    sqlLotes.append(" ORDER BY ").append(colValidade).append(" ASC, id_insumo ASC FOR UPDATE");
                } else {
                    sqlLotes.append(" ORDER BY id_insumo ASC FOR UPDATE");
                }

                String sqlUpdateLote = "UPDATE insumo SET quantidade = ? WHERE id_insumo = ?";

                // 3. Monta INSERT na movimentacao_estoque SEM id_insumo (igual ao Web)
                List<String> insertCols = new ArrayList<>();
                List<String> insertVals = new ArrayList<>();

                if (colMovProduto != null) {
                    insertCols.add(colMovProduto);
                    insertVals.add("?");
                }
                if (colMovCurso != null && idCurso > 0) {
                    insertCols.add(colMovCurso);
                    insertVals.add(String.valueOf(idCurso));
                }
                if (colMovCursoFicha != null && idCursoFicha > 0) {
                    insertCols.add(colMovCursoFicha);
                    insertVals.add(String.valueOf(idCursoFicha));
                }
                if (colMovUsuario != null && idUsuario > 0) {
                    insertCols.add(colMovUsuario);
                    insertVals.add(String.valueOf(idUsuario));
                }
                if (colMovTipo != null) {
                    insertCols.add(colMovTipo);
                    insertVals.add("'SAIDA'");
                }
                if (colMovQtd != null) {
                    insertCols.add(colMovQtd);
                    insertVals.add("?");
                }
                if (colMovObs != null) {
                    insertCols.add(colMovObs);
                    insertVals.add("'Separação checklist mobile (FEFO)'");
                }
                if (colMovSituacao != null) {
                    insertCols.add(colMovSituacao);
                    insertVals.add("'A'");
                }
                if (colMovData != null) {
                    insertCols.add(colMovData);
                    insertVals.add("NOW()");
                }

                String sqlInsertMov = "INSERT INTO movimentacao_estoque (" +
                        String.join(", ", insertCols) + ") VALUES (" +
                        String.join(", ", insertVals) + ")";

                int processadosAgora = 0;

                try (PreparedStatement stmtCheck = con.prepareStatement(sqlCheckDup.toString());
                     PreparedStatement stmtLotes = con.prepareStatement(sqlLotes.toString());
                     PreparedStatement stmtUpdate = con.prepareStatement(sqlUpdateLote);
                     PreparedStatement stmtMov = con.prepareStatement(sqlInsertMov)) {

                    for (InsumoModelo item : itensParaBaixar) {
                        double qtdExigida = item.getQuantidadeNumerica();
                        if (qtdExigida <= 0) continue;

                        stmtCheck.setInt(1, item.getIdProduto());
                        try (ResultSet rsCheck = stmtCheck.executeQuery()) {
                            if (rsCheck.next() && rsCheck.getInt(1) > 0) {
                                continue;
                            }
                        }

                        List<LoteDisponivel> lotes = new ArrayList<>();
                        double saldoTotalDisponivel = 0.0;

                        stmtLotes.setInt(1, item.getIdProduto());
                        try (ResultSet rsLotes = stmtLotes.executeQuery()) {
                            while (rsLotes.next()) {
                                int idLote = rsLotes.getInt("id_insumo");
                                double qtdLote = rsLotes.getDouble("quantidade");
                                lotes.add(new LoteDisponivel(idLote, qtdLote));
                                saldoTotalDisponivel += qtdLote;
                            }
                        }

                        if (saldoTotalDisponivel < qtdExigida) {
                            con.rollback();
                            return new ResultadoBaixa(
                                    false,
                                    String.format("Saldo insuficiente para '%s'. Disponível: %.2f | Necessário: %.2f",
                                            item.getNomeInsumo(), saldoTotalDisponivel, qtdExigida),
                                    0
                            );
                        }

                        // Desconta fracionado dos lotes físicos (FEFO)
                        double restante = qtdExigida;
                        for (LoteDisponivel lote : lotes) {
                            if (restante <= 0) break;

                            double qtdRetirada = Math.min(lote.saldoAtual, restante);
                            double novoSaldo = lote.saldoAtual - qtdRetirada;

                            stmtUpdate.setDouble(1, novoSaldo);
                            stmtUpdate.setInt(2, lote.idInsumo);
                            stmtUpdate.addBatch();

                            restante -= qtdRetirada;
                        }

                        // Registra a saída consolidada do produto na movimentacao_estoque (padrão Web)
                        int pIdx = 1;
                        if (colMovProduto != null) {
                            stmtMov.setInt(pIdx++, item.getIdProduto());
                        }
                        if (colMovQtd != null) {
                            stmtMov.setDouble(pIdx++, qtdExigida);
                        }
                        stmtMov.addBatch();

                        processadosAgora++;
                    }

                    stmtUpdate.executeBatch();
                    stmtMov.executeBatch();
                }

                con.commit();
                return new ResultadoBaixa(
                        true,
                        "Separação confirmada e estoque baixado via FEFO (" + processadosAgora + " novos itens)!",
                        processadosAgora
                );

            } catch (SQLException e) {
                con.rollback();
                return new ResultadoBaixa(false, "Erro SQL ao baixar estoque: " + e.getMessage(), 0);
            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            return new ResultadoBaixa(false, "Falha de conexão MySQL: " + e.getMessage(), 0);
        }
    }
}