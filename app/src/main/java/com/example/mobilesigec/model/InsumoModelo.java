package com.example.mobilesigec.model;

public class InsumoModelo {

    private int idInsumo;
    private int idProduto;
    private String nomeInsumo;
    private String quantidade;
    private double quantidadeNumerica;
    private String unidadeMedida;
    private boolean isMarcado; // Controla se o checkbox está ticado na tela
    private boolean jaConfirmadoBanco;

    public InsumoModelo(int idInsumo, String nomeInsumo, String quantidade, String unidadeMedida) {
        this(idInsumo, -1, nomeInsumo, quantidade, parseQuantidade(quantidade), unidadeMedida, false);
    }

    public InsumoModelo(int idInsumoFicha, int idProduto, String nomeInsumo,
                        String quantidade, double quantidadeNumerica,
                        String unidadeMedida, boolean jaConfirmadoBanco) {
        this.idInsumo = idInsumoFicha;
        this.idProduto = idProduto;
        this.nomeInsumo = nomeInsumo;
        this.quantidade = quantidade;
        this.quantidadeNumerica = quantidadeNumerica;
        this.unidadeMedida = unidadeMedida;
        this.jaConfirmadoBanco = jaConfirmadoBanco;
        this.isMarcado = jaConfirmadoBanco; // Se já foi baixado no Web/Mobile, já vem marcado
    }

    private static double parseQuantidade(String qtd) {
        try {
            return Double.parseDouble(qtd.replace(",", "."));
        } catch (Exception e) {
            return 0.0;
        }
    }

    public int getIdInsumo() { return idInsumo; }
    public int getIdInsumoFicha() { return idInsumo; }
    public int getIdProduto() { return idProduto; }
    public String getNomeInsumo() { return nomeInsumo; }
    public String getQuantidade() { return quantidade; }
    public double getQuantidadeNumerica() { return quantidadeNumerica; }
    public String getUnidadeMedida() { return unidadeMedida; }

    public boolean isMarcado() { return isMarcado; }
    public void setMarcado(boolean marcado) { this.isMarcado = marcado; }

    public boolean isJaConfirmadoBanco() { return jaConfirmadoBanco; }
    public void setJaConfirmadoBanco(boolean jaConfirmadoBanco) {
        this.jaConfirmadoBanco = jaConfirmadoBanco;
        if (jaConfirmadoBanco) this.isMarcado = true;
    }
}