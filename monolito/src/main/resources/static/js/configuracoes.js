// ==========================================================================
// CONFIGURACOES.JS - Lógica de Customização Visuall, Datas e Segurança
// ==========================================================================

document.addEventListener('DOMContentLoaded', () => {
    inicializarDataAtual();
    inicializarGerenciamentoTemas();
});

/**
 * Renderiza e formata a data no topo superior direito da tela
 */
function inicializarDataAtual() {
    const elementoData = document.getElementById('currentDate');
    if (elementoData) {
        const d = new Date();
        elementoData.textContent = d.toLocaleDateString('pt-BR', { 
            weekday: 'long', 
            day: 'numeric', 
            month: 'long' 
        });
    }
}

/**
 * Monitora os cliques nos cards de temas e sincroniza a seleção visual
 */
function inicializarGerenciamentoTemas() {
    const cards = document.querySelectorAll('.theme-card');
    const savedTheme = localStorage.getItem('sl-theme') || 'light';

    // Garante que o card correspondente ao tema salvo inicie marcado na tela
    cards.forEach(card => {
        const themeId = card.getAttribute('data-theme-id');
        if (themeId === savedTheme) {
            card.classList.add('selected');
        } else {
            card.classList.remove('selected');
        }

        // Adiciona escuta de evento de clique para alteração dinâmica
        card.addEventListener('click', function () {
            const selectedTheme = this.getAttribute('data-theme-id');
            
            // Injeta o atributo root no HTML mapeado pelo estilo-clean.css
            document.documentElement.setAttribute('data-theme', selectedTheme);
            
            // Sincroniza classes visuais nas bordas
            cards.forEach(c => c.classList.remove('selected'));
            this.classList.add('selected');
            
            // Salva de forma permanente no navegador para não se perder nas trocas de abas
            localStorage.setItem('sl-theme', selectedTheme);
        });
    });
}

/**
 * Validação de segurança de front-end antes de submeter ao back-end
 */

/**
 * Salva a preferência de notificações de estoque no localStorage.
 * O notificacoes.js lê essa chave antes de exibir o badge.
 */
function salvarPreferenciaNotificacao(ativo) {
    localStorage.setItem('sl-notif-estoque', ativo ? '1' : '0');
    const msg = ativo
        ? '🔔 Alertas de estoque ativados!'
        : '🔕 Alertas de estoque desativados.';
    // Reutiliza o toast se existir, senão usa alert
    if (typeof toast === 'function') {
        toast(msg, 'ok');
    } else {
        alert(msg);
    }
}

// Restaura o estado salvo do toggle ao carregar a página
document.addEventListener('DOMContentLoaded', function () {
    var toggle = document.getElementById('toggle-estoque-critico');
    if (toggle) {
        var val = localStorage.getItem('sl-notif-estoque');
        // padrão = ativo (null = nunca configurado)
        toggle.checked = (val === null || val === '1');
    }
});
