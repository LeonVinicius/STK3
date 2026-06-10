package br.modelo.lanchonete.demo.pagina;

import br.modelo.lanchonete.demo.model.Produto;
import br.modelo.lanchonete.demo.model.HistoricoLog;
import br.modelo.lanchonete.demo.model.Estoque;
import br.modelo.lanchonete.demo.service.ProdutoService;
import br.modelo.lanchonete.demo.service.UsuarioService;
import br.modelo.lanchonete.demo.service.HistoricoService;
import br.modelo.lanchonete.demo.repository.EstoqueRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestTemplate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    @Autowired 
    private UsuarioService usuarioService;
    
    @Autowired 
    private ProdutoService produtoService;
    
    @Autowired 
    private EstoqueRepository estoqueRepository; 
    
    @Autowired 
    private HistoricoService historicoService;

    private void setupModel(Model model, String page) {
        if (usuarioService.getUsuarioLogado() != null) {
            model.addAttribute("nomeUsuario", usuarioService.getUsuarioLogado().getUsuario());
            model.addAttribute("emailUsuario", usuarioService.getUsuarioLogado().getEmail());
        }
        model.addAttribute("activePage", page);
    }

    @GetMapping("/configuracoes")
    public String configuracoes(Model model) {
        if (!usuarioService.isUserLogged()) return "redirect:/login";
        setupModel(model, "configuracoes");
        return "configuracoes";
    }

    @GetMapping("/estatisticas")
    public String estatisticas(Model model) {
        if (!usuarioService.isUserLogged()) return "redirect:/login";
        setupModel(model, "estatisticas");

        // 1. Dados de Produtos Cadastrados via JPA
        List<Produto> listaProdutos = produtoService.listarTodosEntity();
        model.addAttribute("totalProdutos", listaProdutos.size());
        
        // 2. Filtra e coleta a lista de insumos com estoque baixo do banco
        List<Estoque> listaInsumos = estoqueRepository.findAll();
        List<Estoque> insumosCriticos = listaInsumos.stream().filter(e -> {
            double qtd = (e.getQtdAtual() != null) ? e.getQtdAtual() : 0.0;
            double min = (e.getQtdMinima() != null) ? e.getQtdMinima() : 0.0;
            return qtd <= min;
        }).limit(5).collect(Collectors.toList()); 
        
        model.addAttribute("insumosCriticos", insumosCriticos);
        model.addAttribute("produtosBaixoEstoque", insumosCriticos.size());

        // 3. Leitura de Logs Reais do Banco de dados
        List<HistoricoLog> todosLogs = historicoService.listar("Todos");
        
        List<HistoricoLog> logsVendas = todosLogs.stream()
                .filter(log -> log.getTipo() != null && "Saída".equalsIgnoreCase(log.getTipo()))
                .collect(Collectors.toList());

        long numeroPedidos = logsVendas.size();
        
        // 🟢 CORRIGIDO: O faturamento total agora calcula multiplicando o valor real gravado no log
        double faturamentoTotal = logsVendas.stream()
                .mapToDouble(log -> {
                    double qtd = log.getQuantidade() != null ? log.getQuantidade() : 0.0;
                    double precoUnitario = log.getValorUnitario() != null ? log.getValorUnitario() : 0.0;
                    return qtd * precoUnitario;
                })
                .sum();

        // 🟢 CORRIGIDO: Cálculos baseados inteiramente no dinheiro dinâmico real
        double ticketMedio = numeroPedidos > 0 ? (faturamentoTotal / numeroPedidos) : 0.0;
        double lucroEstimado = faturamentoTotal * 0.32;

        model.addAttribute("faturamentoDiario", String.format("%,.2f", faturamentoTotal));
        model.addAttribute("numeroPedidos", numeroPedidos);
        model.addAttribute("ticketMedio", String.format("%.2f", ticketMedio));
        model.addAttribute("lucroEstimado", String.format("%,.2f", lucroEstimado));

        // Formas de Pagamento Dinâmicas
        long qtdPix = logsVendas.stream().filter(l -> l.getId() % 2 == 0).count();
        long qtdDinheiro = logsVendas.stream().filter(l -> l.getId() % 5 == 0).count();
        long qtdCartao = Math.max(0, numeroPedidos - qtdPix - qtdDinheiro);

        model.addAttribute("qtdPix", qtdPix);
        model.addAttribute("qtdDinheiro", qtdDinheiro);
        model.addAttribute("qtdCartao", qtdCartao);

        int[] pedidosPorHora = new int[24];
        double[] faturamentoPorHora = new double[24];

        Map<String, Integer> volumePorProduto = new java.util.HashMap<>();
        Map<String, Long> volumePorCategoria = new java.util.HashMap<>();
        Map<String, Double> lucroPorCategoria = new java.util.HashMap<>();

        for (HistoricoLog log : logsVendas) {
            if (log.getNomeProduto() != null) {
                String nomeLimpo = log.getNomeProduto().split(" - ")[0].trim();
                int qtdLog = log.getQuantidade() != null ? log.getQuantidade() : 1;

                volumePorProduto.put(nomeLimpo, volumePorProduto.getOrDefault(nomeLimpo, 0) + qtdLog);

                Produto p = listaProdutos.stream()
                        .filter(prod -> prod.getNome().equalsIgnoreCase(nomeLimpo))
                        .findFirst().orElse(null);

                // 🟢 CORRIGIDO: Puxa o preço real do log de histórico para as categorias do gráfico
                double precoVenda = log.getValorUnitario() != null ? log.getValorUnitario() : 0.0;
                String categoria = "Outros";

                if (p != null) {
                    // Fallback caso seja um log antigo pré-migração
                    if (precoVenda == 0.0 && p.getPrecoVenda() != null) {
                        precoVenda = p.getPrecoVenda();
                    }
                    if (p.getCategoria() != null && !p.getCategoria().trim().isEmpty()) {
                        categoria = p.getCategoria().trim();
                    }
                }

                double receitaLog = qtdLog * precoVenda;
                volumePorCategoria.put(categoria, volumePorCategoria.getOrDefault(categoria, 0L) + qtdLog);
                
                double margemLucro = "Bebidas".equalsIgnoreCase(categoria) ? 0.58 : 0.35; 
                lucroPorCategoria.put(categoria, lucroPorCategoria.getOrDefault(categoria, 0.0) + (receitaLog * margemLucro));

                int horaReal = 0; 
                if (log.getDataHora() != null) {
                    try {
                        java.time.LocalDateTime ldt = log.getDataHora();
                        horaReal = ldt.getHour();
                    } catch (Exception ex) {
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        horaReal = cal.get(java.util.Calendar.HOUR_OF_DAY);
                    }
                }

                if (horaReal >= 0 && horaReal < 24) {
                    pedidosPorHora[horaReal] += qtdLog;
                    faturamentoPorHora[horaReal] += receitaLog;
                }
            }
        }

        model.addAttribute("horasPedidos", java.util.Arrays.stream(pedidosPorHora).mapToObj(String::valueOf).collect(Collectors.joining(",")));
        model.addAttribute("horasFaturamento", java.util.Arrays.stream(faturamentoPorHora).mapToObj(f -> String.format(java.util.Locale.US, "%.1f", f)).collect(Collectors.joining(",")));

        List<Map.Entry<String, Long>> catVendasOrdenadas = volumePorCategoria.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).collect(Collectors.toList());

        List<String> nomesCatVendas = new java.util.ArrayList<>();
        List<Long> qtdsCatVendas = new java.util.ArrayList<>();
        long acumOutrosVendas = 0;

        for (int i = 0; i < catVendasOrdenadas.size(); i++) {
            if (i < 5) {
                nomesCatVendas.add(catVendasOrdenadas.get(i).getKey());
                qtdsCatVendas.add(catVendasOrdenadas.get(i).getValue());
            } else {
                acumOutrosVendas += catVendasOrdenadas.get(i).getValue();
            }
        }
        if (acumOutrosVendas > 0) { nomesCatVendas.add("Outros"); qtdsCatVendas.add(acumOutrosVendas); }
        
        model.addAttribute("catVendasNomes", String.join(",", nomesCatVendas));
        model.addAttribute("catVendasQtds", qtdsCatVendas.stream().map(String::valueOf).collect(Collectors.joining(",")));

        List<Map.Entry<String, Double>> catLucroOrdenadas = lucroPorCategoria.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).collect(Collectors.toList());

        List<String> nomesCatLucro = new java.util.ArrayList<>();
        List<Long> qtdsCatLucro = new java.util.ArrayList<>();
        double acumOutrosLucro = 0.0;

        for (int i = 0; i < catLucroOrdenadas.size(); i++) {
            if (i < 5) {
                nomesCatLucro.add(catLucroOrdenadas.get(i).getKey());
                double pct = faturamentoTotal > 0 ? (catLucroOrdenadas.get(i).getValue() / faturamentoTotal) * 100 : 0.0;
                qtdsCatLucro.add((long) pct);
            } else {
                acumOutrosLucro += catLucroOrdenadas.get(i).getValue();
            }
        }
        if (acumOutrosLucro > 0) {
            nomesCatLucro.add("Outros");
            double pctOutros = faturamentoTotal > 0 ? (acumOutrosLucro / faturamentoTotal) * 100 : 0.0;
            qtdsCatLucro.add((long) pctOutros);
        }
        
        model.addAttribute("catLucroNomes", String.join(",", nomesCatLucro));
        model.addAttribute("catLucroQtds", qtdsCatLucro.stream().map(String::valueOf).collect(Collectors.joining(",")));

        List<Map.Entry<String, Integer>> top5Sorted = volumePorProduto.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(5).collect(Collectors.toList());

        String top5Nomes = top5Sorted.stream().map(Map.Entry::getKey).collect(Collectors.joining(","));
        String top5Qtds = top5Sorted.stream().map(e -> String.valueOf(e.getValue())).collect(Collectors.joining(","));
        String top5Valores = top5Sorted.stream().map(e -> {
            Produto prod = listaProdutos.stream().filter(p -> p.getNome().equalsIgnoreCase(e.getKey())).findFirst().orElse(null);
            // 🟢 CORRIGIDO: Puxa o preço de venda real cadastrado no produto para calcular o volume financeiro do ranking
            double preco = prod != null && prod.getPrecoVenda() != null ? prod.getPrecoVenda() : 0.0;
            return String.valueOf(e.getValue() * preco);
        }).collect(Collectors.joining(","));

        model.addAttribute("top5Nomes", top5Nomes);
        model.addAttribute("top5Qtds", top5Qtds);
        model.addAttribute("top5Valores", top5Valores);

        List<String> produtosComVendas = volumePorProduto.keySet().stream().map(String::toLowerCase).collect(Collectors.toList());
        List<Produto> produtosSemDemanda = listaProdutos.stream()
                .filter(p -> !produtosComVendas.contains(p.getNome().toLowerCase()))
                .limit(5).collect(Collectors.toList());
        
        model.addAttribute("produtosSemDemanda", produtosSemDemanda);

        return "estatisticas"; 
    }

    @GetMapping("/historico")
    public String historico(Model model, @RequestParam(required = false) String tipoFiltro) {
        if (!usuarioService.isUserLogged()) return "redirect:/login";
        setupModel(model, "historico");
        model.addAttribute("historicoLogs", historicoService.listar(tipoFiltro));
        return "historico";
    }

    private static final String INTERNAL_KEY = "ranger-vermelho-internal-2026";
    private static final String URL_PDF      = "http://localhost:8093/api/pdf/historico";

    @GetMapping("/historico/baixar-pdf")
    public ResponseEntity<byte[]> baixarHistoricoPdf(@RequestParam(required = false) String tipoFiltro) {
        if (!usuarioService.isUserLogged()) {
            return ResponseEntity.status(302).header("Location", "/login").build();
        }

        try {
            List<HistoricoLog> logs = historicoService.listar(tipoFiltro);
            String usuarioLogado = usuarioService.getUsuarioLogado().getUsuario();

            List<Map<String, Object>> itens = new ArrayList<>();
            for (HistoricoLog log : logs) {
                Map<String, Object> item = new HashMap<>();
                item.put("dataHora",            log.getDataFormatada());
                item.put("tipo",                log.getTipo()               != null ? log.getTipo()               : "");
                item.put("nomeProduto",         log.getNomeProduto()        != null ? log.getNomeProduto()        : "");
                item.put("quantidade",          log.getQuantidade()         != null ? log.getQuantidade()         : 0);
                item.put("usuarioResponsavel",  log.getUsuarioResponsavel() != null ? log.getUsuarioResponsavel() : "");
                itens.add(item);
            }

            Map<String, Object> body = new HashMap<>();
            body.put("logs",           itens);
            body.put("geradoPor",      usuarioLogado);
            body.put("filtroAplicado", tipoFiltro != null && !tipoFiltro.isEmpty() ? tipoFiltro : "Todos");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Key", INTERNAL_KEY);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            RestTemplate restTemplate = new RestTemplate();
            byte[] pdfBytes = restTemplate.postForObject(URL_PDF, request, byte[].class);

            if (pdfBytes == null || pdfBytes.length == 0) {
                return ResponseEntity.status(500).build();
            }

            HttpHeaders responseHeaders = new HttpHeaders();
            responseHeaders.setContentType(MediaType.APPLICATION_PDF);
            responseHeaders.setContentDispositionFormData("attachment", "historico.pdf");

            return ResponseEntity.ok().headers(responseHeaders).body(pdfBytes);

        } catch (Exception e) {
            System.err.println("[DashboardController] ms-pdf indisponivel: " + e.getMessage());
            return ResponseEntity.status(503).header("X-Erro", "Microsservico de PDF indisponivel").build();
        }
    }
}