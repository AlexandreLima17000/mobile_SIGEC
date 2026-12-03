package com.example.mobilesigec.model;

public class ReceitaModelo {

    private int idReceita;
    private String nomeReceita;
    private String nomeTurma;
    private String nomeLaboratorio;

    private int idAgendamento;
    private int idTurma;
    private int idCurso;
    private int idCursoFicha;

    public ReceitaModelo(int idReceita, String nomeReceita, String nomeTurma, String nomeLaboratorio) {
        this(idReceita, nomeReceita, nomeTurma, nomeLaboratorio, -1, -1, -1, -1);
    }
    public ReceitaModelo(int idReceita, String nomeReceita, String nomeTurma, String nomeLaboratorio,
                         int idAgendamento, int idTurma, int idCurso, int idCursoFicha) {
        this.idReceita = idReceita;
        this.nomeReceita = nomeReceita;
        this.nomeTurma = nomeTurma;
        this.nomeLaboratorio = nomeLaboratorio;
        this.idAgendamento = idAgendamento;
        this.idTurma = idTurma;
        this.idCurso = idCurso;
        this.idCursoFicha = idCursoFicha;
    }

    public int getIdReceita() {
        return idReceita;
    }

    public String getNomeReceita() {
        return nomeReceita;
    }

    public String getNomeTurma() {
        return nomeTurma;
    }

    public String getNomeLaboratorio() {
        return nomeLaboratorio;
    }

    public int getIdAgendamento() {
        return idAgendamento;
    }

    public int getIdTurma() {
        return idTurma;
    }

    public int getIdCurso() {
        return idCurso;
    }

    public int getIdCursoFicha() {
        return idCursoFicha;
    }

    @Override
    public String toString() {
        return nomeReceita;
    }


}