package com.example.mobilesigec.model;

public class UtensilioModelo {

    private int idUtensilio;
    private String nomeUtensilio;
    private String quantidade;
    private String estadoAtual;
    private String observacao;
    private boolean emUso;
    private boolean jaRetirado;
    private boolean isMarcado;

    public UtensilioModelo(int idUtensilio, String nomeUtensilio, String quantidade) {
        this(idUtensilio, nomeUtensilio, quantidade, "PRONTO", "", false, false);
    }

    public UtensilioModelo(int idUtensilio, String nomeUtensilio, String quantidade,
                           String estadoAtual, boolean emUso) {
        this(idUtensilio, nomeUtensilio, quantidade, estadoAtual, "", emUso, emUso);
    }

    public UtensilioModelo(int idUtensilio, String nomeUtensilio, String quantidade,
                           String estadoAtual, String observacao, boolean emUso, boolean jaRetirado) {
        this.idUtensilio = idUtensilio;
        this.nomeUtensilio = nomeUtensilio;
        this.quantidade = quantidade;
        this.estadoAtual = (estadoAtual != null && !estadoAtual.trim().isEmpty())
                ? estadoAtual.trim().toUpperCase()
                : "PRONTO";
        this.observacao = observacao != null ? observacao : "";
        this.emUso = emUso;
        this.jaRetirado = jaRetirado || emUso;
        this.isMarcado = false;
    }

    public int getIdUtensilio() { return idUtensilio; }
    public String getNomeUtensilio() { return nomeUtensilio; }
    public String getQuantidade() { return quantidade; }

    public String getEstadoAtual() { return estadoAtual; }
    public void setEstadoAtual(String estadoAtual) {
        this.estadoAtual = (estadoAtual != null && !estadoAtual.trim().isEmpty())
                ? estadoAtual.trim().toUpperCase()
                : "PRONTO";
    }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao != null ? observacao : ""; }

    public boolean isEmUso() { return emUso; }
    public void setEmUso(boolean emUso) { this.emUso = emUso; }

    public boolean isJaRetirado() { return jaRetirado; }
    public void setJaRetirado(boolean jaRetirado) { this.jaRetirado = jaRetirado; }

    public boolean isMarcado() { return isMarcado; }
    public void setMarcado(boolean marcado) { this.isMarcado = marcado; }

    public boolean isAvariadoOuManutencao() {
        return "DANIFICADO".equals(estadoAtual) || "EM_MANUTENCAO".equals(estadoAtual) || "MANUTENCAO".equals(estadoAtual);
    }
}