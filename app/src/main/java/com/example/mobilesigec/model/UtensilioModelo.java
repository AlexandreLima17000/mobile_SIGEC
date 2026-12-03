package com.example.mobilesigec.model;

public class UtensilioModelo {

    private int idUtensilio;
    private String nomeUtensilio;
    private String quantidade;
    private String estadoAtual;
    private boolean jaRetirado;
    private boolean isMarcado;

    public UtensilioModelo(int idUtensilio, String nomeUtensilio, String quantidade) {
        this(idUtensilio, nomeUtensilio, quantidade, "PRONTO", false);
    }
    public UtensilioModelo(int idUtensilio, String nomeUtensilio, String quantidade,
                           String estadoAtual, boolean jaRetirado) {
        this.idUtensilio = idUtensilio;
        this.nomeUtensilio = nomeUtensilio;
        this.quantidade = quantidade;
        this.estadoAtual = (estadoAtual != null && !estadoAtual.isEmpty()) ? estadoAtual : "PRONTO";
        this.jaRetirado = jaRetirado;
        this.isMarcado = jaRetirado;
    }

    public int getIdUtensilio() { return idUtensilio; }
    public String getNomeUtensilio() { return nomeUtensilio; }
    public String getQuantidade() { return quantidade; }
    public String getEstadoAtual() { return estadoAtual; }
    public void setEstadoAtual(String estadoAtual) { this.estadoAtual = estadoAtual; }

    public boolean isJaRetirado() { return jaRetirado; }
    public void setJaRetirado(boolean jaRetirado) { this.jaRetirado = jaRetirado; }

    public boolean isMarcado() { return isMarcado; }
    public void setMarcado(boolean marcado) { this.isMarcado = marcado; }
}