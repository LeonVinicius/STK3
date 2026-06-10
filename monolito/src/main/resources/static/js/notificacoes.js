// ==========================================================================
// NOTIFICACOES.JS — Sino de alertas de estoque crítico
// Inclua este script em todas as páginas internas.
// ==========================================================================

(function () {
    'use strict';

    const POLL_INTERVAL = 30_000; // 30 segundos
    let intervalId = null;

    // ------------------------------------------------------------------
    // Injeta o HTML do sino + painel no DOM (chamado uma vez no load)
    // ------------------------------------------------------------------
    function injetarSino() {
        // Encontra a topbar existente para inserir o sino
        const topbar = document.querySelector('.topbar');
        if (!topbar) return;

        // Remove sino antigo se existir (reload seguro)
        const sinoAntigo = document.getElementById('notif-wrapper');
        if (sinoAntigo) sinoAntigo.remove();

        const wrapper = document.createElement('div');
        wrapper.id = 'notif-wrapper';
        wrapper.style.cssText = 'position:relative;display:inline-flex;align-items:center;';

        wrapper.innerHTML = `
            <button class="notif-btn" id="notif-btn" title="Alertas de Estoque Crítico" onclick="togglePainelNotif(event)">
                <i class="fas fa-bell"></i>
                <span class="notif-badge" id="notif-badge" style="display:none;">0</span>
            </button>

            <div id="notif-painel" style="
                display:none;
                position:absolute;
                top:44px; right:0;
                width:340px;
                background:var(--bg-card);
                border:1px solid var(--border-color);
                border-radius:12px;
                box-shadow:0 8px 24px rgba(0,0,0,.12);
                z-index:9999;
                overflow:hidden;
            ">
                <div style="
                    display:flex;justify-content:space-between;align-items:center;
                    padding:14px 16px 10px;
                    border-bottom:1px solid var(--border-color);
                ">
                    <span style="font-weight:700;font-size:.9rem;color:var(--text-primary);">
                        <i class="fas fa-triangle-exclamation" style="color:#ef4444;margin-right:6px;"></i>
                        Alertas de Estoque
                    </span>
                    <button onclick="fecharPainelNotif()" style="
                        border:none;background:none;cursor:pointer;
                        font-size:1.1rem;color:var(--text-muted);line-height:1;
                    ">&times;</button>
                </div>
                <div id="notif-lista" style="
                    max-height:320px;overflow-y:auto;
                    padding:8px 0;
                ">
                    <div id="notif-loading" style="
                        text-align:center;padding:24px;
                        font-size:.82rem;color:var(--text-secondary);
                    ">
                        <i class="fas fa-spinner fa-spin"></i> Carregando...
                    </div>
                </div>
                <div style="
                    padding:10px 16px;
                    border-top:1px solid var(--border-color);
                    text-align:right;
                ">
                    <a href="/consultar" style="
                        font-size:.78rem;font-weight:600;color:#2563eb;text-decoration:none;
                    ">Ver Estoque Completo →</a>
                </div>
            </div>
        `;

        topbar.appendChild(wrapper);
    }

    // ------------------------------------------------------------------
    // Busca dados da API e atualiza badge + painel
    // ------------------------------------------------------------------
    let _primeiraVerificacao = true; // controla o pop-up automático inicial

    async function atualizarNotificacoes() {
        // Respeita a preferência salva em configurações
        const pref = localStorage.getItem('sl-notif-estoque');
        if (pref === '0') {
            // Notificações desativadas pelo usuário
            const badge = document.getElementById('notif-badge');
            if (badge) badge.style.display = 'none';
            return;
        }
        try {
            const resp = await fetch('/api/notificacoes/estoque-critico');
            if (!resp.ok) return;

            const data = await resp.json();
            const total   = data.total   || 0;
            const insumos = data.insumos || [];

            // --- Badge ---
            const badge = document.getElementById('notif-badge');
            if (badge) {
                badge.textContent = total > 9 ? '9+' : total;
                badge.style.display = total > 0 ? 'flex' : 'none';
            }

            // --- Painel ---
            const lista = document.getElementById('notif-lista');
            if (!lista) return;

            if (total === 0) {
                lista.innerHTML = `
                    <div style="text-align:center;padding:28px 16px;">
                        <i class="fas fa-check-circle" style="font-size:1.8rem;color:#22c55e;display:block;margin-bottom:8px;"></i>
                        <span style="font-size:.82rem;color:var(--text-secondary);">Todos os insumos estão OK!</span>
                    </div>`;
                _primeiraVerificacao = false;
                return;
            }

            lista.innerHTML = insumos.map(ins => {
                const pct = ins.qtdMinima > 0
                    ? Math.round((ins.qtdAtual / ins.qtdMinima) * 100)
                    : 0;
                const cor = ins.qtdAtual === 0 ? '#dc2626' : '#f59e0b';
                const label = ins.qtdAtual === 0 ? 'Zerado' : 'Crítico';
                return `
                    <div style="
                        display:flex;align-items:center;gap:12px;
                        padding:10px 16px;
                        border-bottom:1px solid var(--border-color);
                    ">
                        <div style="
                            width:36px;height:36px;border-radius:8px;
                            background:${cor}1a;
                            display:flex;align-items:center;justify-content:center;
                            flex-shrink:0;
                        ">
                            <i class="fas fa-exclamation-triangle" style="color:${cor};font-size:.85rem;"></i>
                        </div>
                        <div style="flex:1;min-width:0;">
                            <div style="
                                font-size:.82rem;font-weight:600;
                                color:var(--text-primary);
                                white-space:nowrap;overflow:hidden;text-overflow:ellipsis;
                            ">${ins.nome}</div>
                            <div style="font-size:.74rem;color:var(--text-secondary);margin-top:2px;">
                                ${ins.qtdAtual} ${ins.unidade} restantes
                                (mín. ${ins.qtdMinima} ${ins.unidade})
                            </div>
                        </div>
                        <span style="
                            font-size:.7rem;font-weight:700;
                            color:${cor};background:${cor}1a;
                            padding:2px 8px;border-radius:20px;flex-shrink:0;
                        ">${label}</span>
                    </div>`;
            }).join('');

            // Pop-up automático temporário: abre o painel por 5 s na primeira verificação
            if (_primeiraVerificacao && total > 0) {
                _primeiraVerificacao = false;
                const painel = document.getElementById('notif-painel');
                if (painel && painel.style.display === 'none') {
                    painel.style.display = 'block';
                    // Fecha automaticamente após 5 segundos
                    setTimeout(() => {
                        if (painel.style.display !== 'none') {
                            painel.style.transition = 'opacity 0.4s';
                            painel.style.opacity = '0';
                            setTimeout(() => {
                                painel.style.display = 'none';
                                painel.style.opacity = '1';
                                painel.style.transition = '';
                            }, 400);
                        }
                    }, 5000);
                }
            } else {
                _primeiraVerificacao = false;
            }

        } catch (e) {
            console.warn('[Notificações] Falha ao buscar alertas:', e);
        }
    }

    // ------------------------------------------------------------------
    // Abre / fecha o painel
    // ------------------------------------------------------------------
    window.togglePainelNotif = function (e) {
        if (e) e.stopPropagation();
        const painel = document.getElementById('notif-painel');
        if (!painel) return;
        const aberto = painel.style.display !== 'none';
        painel.style.display = aberto ? 'none' : 'block';
        if (!aberto) atualizarNotificacoes();
    };

    window.fecharPainelNotif = function () {
        const painel = document.getElementById('notif-painel');
        if (painel) painel.style.display = 'none';
    };

    // Clique fora fecha o painel
    document.addEventListener('click', function (e) {
        const wrapper = document.getElementById('notif-wrapper');
        if (wrapper && !wrapper.contains(e.target)) {
            fecharPainelNotif();
        }
    });

    // ------------------------------------------------------------------
    // Inicialização
    // ------------------------------------------------------------------
    document.addEventListener('DOMContentLoaded', function () {
        // Ao chegar em qualquer página interna (pós-login), reseta o contador
        // de erros de login para que o captcha não apareça na próxima vez.
        sessionStorage.removeItem('sl-login-erros');

        injetarSino();
        atualizarNotificacoes();
        intervalId = setInterval(atualizarNotificacoes, POLL_INTERVAL);
    });

})();
