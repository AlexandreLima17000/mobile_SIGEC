package com.example.mobilesigec.model;

public class TurmaModelo {

    private int idTurma;
    private String nomeTurma;
    private String nomeLaboratorio;

    // Construtor para facilitar a criação do objeto
    public TurmaModelo(int idTurma, String nomeTurma, String nomeLaboratorio) {
        this.idTurma = idTurma;
        this.nomeTurma = nomeTurma;
        this.nomeLaboratorio = nomeLaboratorio;
    }

    // Getters para podermos acessar o ID quando o usuário selecionar a turma no Spinner
    public int getIdTurma() {
        return idTurma;
    }

    public String getNomeTurma() {
        return nomeTurma;
    }

    public String getNomeLaboratorio() {
        return nomeLaboratorio;
    }

    /**
     * Retorna o nome da Unidade formatado no padrão oficial do SENAC.
     * Exemplo: "Unidade: 08 CEP JO - Taguatinga"
     */
    public String getUnidadeFormatada() {
        if (nomeLaboratorio == null || nomeLaboratorio.trim().isEmpty()) {
            return "Unidade: 08 CEP JO - Taguatinga";
        }

        String labLower = nomeLaboratorio.toLowerCase().trim();

        if (labLower.contains("ceilandia") || labLower.contains("ceilândia") || labLower.contains("confeitaria")) {
            return "Unidade: 01 CEP - Ceilândia";
        } else if (labLower.contains("jesse") || labLower.contains("jessé") || labLower.contains("fria") || labLower.contains("utensil")) {
            return "Unidade: 05 CEP - Jessé Freire";
        } else if (labLower.contains("senac")) {
            return "Unidade: " + nomeLaboratorio;
        }

        return "Unidade: 08 CEP JO - Taguatinga";
    }

    /*
     * O SEGREDO DO SPINNER:
     * O Spinner chama automaticamente o método toString() de qualquer objeto
     * que você colocar dentro dele para saber o que escrever na tela.
     */
    @Override
    public String toString() {
        return nomeTurma;
    }
}