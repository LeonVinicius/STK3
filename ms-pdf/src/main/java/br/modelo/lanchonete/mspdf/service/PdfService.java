package br.modelo.lanchonete.mspdf.service;

import br.modelo.lanchonete.mspdf.dto.HistoricoItem;
import br.modelo.lanchonete.mspdf.dto.HistoricoPdfRequest;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Value("${pdf.max-linhas:10000}")
    private int maxLinhas;

    public byte[] gerarHistorico(HistoricoPdfRequest req) {
        List<HistoricoItem> logs = req.getLogs();
        if (logs == null) {
            throw new IllegalArgumentException("Lista de logs nao pode ser nula");
        }
        if (logs.size() > maxLinhas) {
            throw new IllegalArgumentException(
                    "Numero de linhas excede o limite (" + maxLinhas + ")");
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 54, 36);

        try {
            PdfWriter.getInstance(doc, baos);
            doc.open();

            // ---- Titulo ----
            Font fontTitulo = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(180, 30, 30));
            Paragraph titulo = new Paragraph("StockLanches - Historico de Movimentacoes", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            doc.add(titulo);

            doc.add(new Paragraph(" "));

            // ---- Cabecalho de informacoes ----
            Font fontInfo = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
            String geradoEm = LocalDateTime.now().format(FMT);
            String geradoPor = req.getGeradoPor() != null ? req.getGeradoPor() : "Sistema";
            String filtro = (req.getFiltroAplicado() != null && !req.getFiltroAplicado().isBlank())
                    ? req.getFiltroAplicado() : "Todos";

            doc.add(new Paragraph("Gerado em:    " + geradoEm, fontInfo));
            doc.add(new Paragraph("Gerado por:   " + geradoPor, fontInfo));
            doc.add(new Paragraph("Filtro:       " + filtro, fontInfo));
            doc.add(new Paragraph("Total de registros: " + logs.size(), fontInfo));

            doc.add(new Paragraph(" "));

            // ---- Tabela ----
            PdfPTable table = new PdfPTable(new float[]{3f, 2f, 4f, 2f, 3f});
            table.setWidthPercentage(100);

            adicionarCabecalho(table, "Data/Hora");
            adicionarCabecalho(table, "Tipo");
            adicionarCabecalho(table, "Produto");
            adicionarCabecalho(table, "Qtd");
            adicionarCabecalho(table, "Usuario");

            Font fontLinha = new Font(Font.HELVETICA, 9, Font.NORMAL);
            boolean alternar = false;
            Color corPar = new Color(248, 248, 248);

            for (HistoricoItem item : logs) {
                Color bg = alternar ? corPar : Color.WHITE;
                adicionarCelula(table, safe(item.getDataHora()), fontLinha, bg);
                adicionarCelula(table, safe(item.getTipo()), fontLinha, bg);
                adicionarCelula(table, safe(item.getNomeProduto()), fontLinha, bg);
                adicionarCelula(table, item.getQuantidade() == null ? "-" : item.getQuantidade().toString(), fontLinha, bg);
                adicionarCelula(table, safe(item.getUsuarioResponsavel()), fontLinha, bg);
                alternar = !alternar;
            }

            if (logs.isEmpty()) {
                PdfPCell vazio = new PdfPCell(new Phrase("Nenhuma movimentacao registrada.", fontLinha));
                vazio.setColspan(5);
                vazio.setHorizontalAlignment(Element.ALIGN_CENTER);
                vazio.setPadding(10);
                table.addCell(vazio);
            }

            doc.add(table);

            // ---- Rodape ----
            doc.add(new Paragraph(" "));
            Font fontRodape = new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY);
            Paragraph rodape = new Paragraph(
                    "Documento gerado automaticamente pelo sistema StockLanches - Projeto Ranger Vermelho",
                    fontRodape);
            rodape.setAlignment(Element.ALIGN_CENTER);
            doc.add(rodape);

            doc.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Falha ao gerar PDF: " + e.getMessage(), e);
        }

        return baos.toByteArray();
    }

    private void adicionarCabecalho(PdfPTable table, String texto) {
        Font fontHeader = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
        PdfPCell c = new PdfPCell(new Phrase(texto, fontHeader));
        c.setBackgroundColor(new Color(180, 30, 30));
        c.setPadding(6);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(c);
    }

    private void adicionarCelula(PdfPTable table, String texto, Font font, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(texto, font));
        c.setPadding(5);
        c.setBackgroundColor(bg);
        table.addCell(c);
    }

    private String safe(String s) {
        return s == null ? "-" : s;
    }
}
