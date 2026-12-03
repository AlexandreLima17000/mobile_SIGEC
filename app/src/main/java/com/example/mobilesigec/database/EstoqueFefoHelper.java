package com.example.mobilesigec.database;

import com.example.mobilesigec.model.InsumoModelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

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

            con.setAutoCommit(false);

            try {
                String sqlCheckDup = "SELECT COUNT(*) FROM movimentacao_estoque me " +
                        "INNER JOIN insumo i ON me.id_insumo = i.id_insumo " +
                        "WHERE i.id_produto = ? AND me.id_curso = ? AND me.tipo = 'SAIDA'";

                String sqlLotes = "SELECT id_insumo, quantidade " +
                        "FROM insumo " +
                        "WHERE id_produto = ? " +
                        "  AND quantidade > 0 " +
                        "  AND validade >= CURDATE() " +
                        "  AND situacao = 'A' " +
                        "ORDER BY validade ASC, id_insumo ASC " +
                        "FOR UPDATE";

                String sqlUpdateLote = "UPDATE insumo SET quantidade = ? WHERE id_insumo = ?";

                String sqlInsertMov = "INSERT INTO movimentacao_estoque " +
                        "(id_insumo, id_curso, id_usuario, tipo, quantidade, data_movimentacao) " +
                        "VALUES (?, ?, ?, 'SAIDA', ?, NOW())";

                int processadosAgora = 0;

                try (PreparedStatement stmtCheck = con.prepareStatement(sqlCheckDup);
                     PreparedStatement stmtLotes = con.prepareStatement(sqlLotes);
                     PreparedStatement stmtUpdate = con.prepareStatement(sqlUpdateLote);
                     PreparedStatement stmtMov = con.prepareStatement(sqlInsertMov)) {

                    for (InsumoModelo item : itensParaBaixar) {
                        double qtdExigida = item.getQuantidadeNumerica();
                        if (qtdExigida <= 0) continue;

                        stmtCheck.setInt(1, item.getIdProduto());
                        stmtCheck.setInt(2, idCurso);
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

                        double restante = qtdExigida;
                        for (LoteDisponivel lote : lotes) {
                            if (restante <= 0) break;

                            double qtdRetirada = Math.min(lote.saldoAtual, restante);
                            double novoSaldo = lote.saldoAtual - qtdRetirada;

                            stmtUpdate.setDouble(1, novoSaldo);
                            stmtUpdate.setInt(2, lote.idInsumo);
                            stmtUpdate.addBatch();

                            stmtMov.setInt(1, lote.idInsumo);
                            stmtMov.setInt(2, idCurso);
                            stmtMov.setInt(3, idUsuario);
                            stmtMov.setDouble(4, qtdRetirada);
                            stmtMov.addBatch();

                            restante -= qtdRetirada;
                        }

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