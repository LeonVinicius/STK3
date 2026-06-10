package br.modelo.lanchonete.mspdf.controller;

import br.modelo.lanchonete.mspdf.dto.HistoricoPdfRequest;
import br.modelo.lanchonete.mspdf.service.PdfService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/pdf")
public class PdfController {

    private final PdfService pdfService;
    private final String chaveInterna;

    public PdfController(PdfService pdfService,
                         @Value("${seguranca.internal-key}") String chaveInterna) {
        this.pdfService = pdfService;
        this.chaveInterna = chaveInterna;
    }

    @PostMapping(value = "/historico", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<?> gerarHistorico(@RequestBody HistoricoPdfRequest req,
                                            @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (!chaveInterna.equals(key)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Chave interna invalida");
        }

        byte[] pdf = pdfService.gerarHistorico(req);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "historico_" + timestamp + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentLength(pdf.length);

        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
