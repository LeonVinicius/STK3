package br.modelo.lanchonete.mspdf.dto;

import java.util.List;

public class HistoricoPdfRequest {
    private List<HistoricoItem> logs;
    private String geradoPor;
    private String filtroAplicado;

    public List<HistoricoItem> getLogs() { return logs; }
    public void setLogs(List<HistoricoItem> logs) { this.logs = logs; }

    public String getGeradoPor() { return geradoPor; }
    public void setGeradoPor(String geradoPor) { this.geradoPor = geradoPor; }

    public String getFiltroAplicado() { return filtroAplicado; }
    public void setFiltroAplicado(String filtroAplicado) { this.filtroAplicado = filtroAplicado; }
}
