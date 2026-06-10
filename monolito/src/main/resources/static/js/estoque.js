// ==========================================================================
// ESTOQUE.JS - Controle de Insumos Real integrado via API Monolítica
// ==========================================================================

let insumos = []; 
let insumoEmEdicaoId = null; 
let filtroStatusGlobal = 'todos';
let termoBuscaGlobal   = '';

// Captura metadados de segurança estruturados do Thymeleaf
function getCsrfHeaders() {
    const csrfMeta   = document.querySelector('meta[name="_csrf"]');
    const headerMeta = document.querySelector('meta[name="_csrf_header"]');
    const headers = { 'Content-Type': 'application/json' };
    if (csrfMeta && headerMeta && csrfMeta.content && headerMeta.content) {
        headers[headerMeta.content] = csrfMeta.content;
    }
    return headers;
}

document.addEventListener('DOMContentLoaded', () => {
    carregarInsumosDoBanco(); 

    const searchInsumo = document.getElementById('searchInsumo');
    if (searchInsumo) {
        searchInsumo.addEventListener('input', e => {
            termoBuscaGlobal = e.target.value;
            renderTabela();
        });
    }

    const filtroStatusSel = document.getElementById('filtroStatus');
    if (filtroStatusSel) {
        filtroStatusSel.addEventListener('change', e => {
            filtroStatusGlobal = e.target.value;
            renderTabela();
        });
    }
});

async function carregarInsumosDoBanco() {
    try {
        const response = await fetch('/api/estoque');
        if (response.ok) {
            insumos = await response.json();
            renderTabela();
        } else {
            console.error("Erro ao carregar insumos.");
        }
    } catch (error) {
        console.error("Erro de conexão ao buscar insumos:", error);
    }
}

function calcularStatus(insumo) {
    if (!insumo.qtdMinima || insumo.qtdMinima === 0) return 'adequado';
    const ratio = insumo.qtdAtual / insumo.qtdMinima;
    if (ratio >= 1)   return 'adequado';
    if (ratio >= 0.5) return 'alerta';
    return 'critico';
}

function statusLabel(s) {
    return { adequado: 'Adequado', alerta: 'Alerta', critico: 'Crítico' }[s] || s;
}

function statusIcon(s) {
    return { adequado: 'fa-check-circle', alerta: 'fa-exclamation-triangle', critico: 'fa-exclamation-triangle' }[s];
}

// 🟢 CORRIGIDO: Agora a formatação aceita decimais e exibe até 3 casas (ex: 2,5 ou 0,750)
function fmt(n) { 
    if (n === undefined || n === null || isNaN(n)) return '0';
    return n.toLocaleString('pt-BR', { minimumFractionDigits: 0, maximumFractionDigits: 3 }); 
}

function toast(msg, tipo = 'ok') {
    const t = document.getElementById('toast');
    if (!t) return;
    const i = t.querySelector('i');
    const s = t.querySelector('span');
    i.className = `fas ${tipo === 'ok' ? 'fa-check-circle ok' : 'fa-times-circle err'}`;
    s.textContent = msg;
    t.classList.add('show');
    setTimeout(() => t.classList.remove('show'), 3000);
}

function renderTabela() {
    const tbody = document.getElementById('tbodyInsumos');
    if (!tbody) return;

    let lista = [...insumos];

    if (termoBuscaGlobal) {
        lista = lista.filter(i => i.nome.toLowerCase().includes(termoBuscaGlobal.toLowerCase()));
    }

    if (filtroStatusGlobal !== 'todos') {
        lista = lista.filter(i => calcularStatus(i) === filtroStatusGlobal);
    }

    if (!lista.length) {
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="table-empty" style="text-align:center; padding:2rem; color:var(--text-muted);">
                    <i class="fas fa-box-open" style=\"font-size:1.5rem; margin-bottom:0.5rem;\"></i><br>Nenhum insumo encontrado.
                </td>
            </tr>`;
        renderSummary();
        return;
    }

    tbody.innerHTML = lista.map(insumo => {
        const status = calcularStatus(insumo);
        // Evita divisões por zero se a quantidade mínima não estiver preenchida
        const minSeguro = insumo.qtdMinima && insumo.qtdMinima > 0 ? insumo.qtdMinima : 1;
        const ratio  = Math.min(insumo.qtdAtual / minSeguro, 1);
        const idPad  = String(insumo.id).padStart(3, '0');

        return `
        <tr>
            <td class="td-id">#${idPad}</td>
            <td class="td-nome" style="font-weight:600;">${insumo.nome}</td>
            <td>
                <div class="qty-cell">
                    <span class="qty-value" style="font-weight:600;">${fmt(insumo.qtdAtual)} <small style="color:var(--text-muted);font-weight:400">${insumo.unidade}</small></span>
                    <div class="qty-bar-bg">
                        <div class="qty-bar-fill ${status}" style="width:${(ratio * 100).toFixed(1)}%"></div>
                    </div>
                </div>
            </td>
            <td style="color:var(--text-secondary);font-size:0.85rem">${insumo.unidade}</td>
            <td>
                <span class="status-badge ${status}">
                    <i class="fas ${statusIcon(status)}"></i> ${statusLabel(status)}
                </span>
            </td>
            <td class="td-acoes">
                <div class="btn-acoes-group">
                    <button class="btn-icon blue" title="Editar" onclick="abrirModalEditar(${insumo.id})">
                        <i class="fas fa-pen"></i>
                    </button>
                    <button class="btn-icon red" title="Excluir" onclick="abrirModalExcluir(${insumo.id})">
                        <i class="fas fa-trash"></i>
                    </button>
                </div>
            </td>
        </tr>`;
    }).join('');

    renderSummary();
}

function renderSummary() {
    const tInsumos = document.getElementById('totalInsumos');
    const tAdequado = document.getElementById('totalAdequado');
    const tCritico = document.getElementById('totalCritico');
    
    if(tInsumos) tInsumos.textContent = insumos.length;
    if(tAdequado) tAdequado.textContent = insumos.filter(i => calcularStatus(i) === 'adequado').length;
    if(tCritico) tCritico.textContent = insumos.filter(i => calcularStatus(i) === 'critico').length;
}

function abrirModalAdicionar() {
    insumoEmEdicaoId = null;
    document.getElementById('formInsumoTitle').textContent = 'Adicionar Insumo';
    document.getElementById('formInsumoNome').value    = '';
    document.getElementById('formInsumoQtd').value     = '0';
    document.getElementById('formInsumoMin').value     = '0';
    document.getElementById('formInsumoUnd').value     = 'un';
    document.getElementById('modalInsumo').classList.add('open');
}

function abrirModalEditar(id) {
    const insumo = insumos.find(i => i.id == id);
    if (!insumo) return;
    
    insumoEmEdicaoId = id;
    document.getElementById('formInsumoTitle').textContent = 'Editar Insumo';
    document.getElementById('formInsumoNome').value = insumo.nome;
    document.getElementById('formInsumoQtd').value  = insumo.qtdAtual;
    document.getElementById('formInsumoMin').value  = insumo.qtdMinima;
    document.getElementById('formInsumoUnd').value  = insumo.unidade;
    document.getElementById('modalInsumo').classList.add('open');
}

function fecharModalInsumo() {
    document.getElementById('modalInsumo').classList.remove('open');
}

async function salvarInsumo() {
    const nome  = document.getElementById('formInsumoNome').value.trim();
    const qtd   = parseFloat(document.getElementById('formInsumoQtd').value);
    const min   = parseFloat(document.getElementById('formInsumoMin').value);
    const und   = document.getElementById('formInsumoUnd').value;

    if (!nome || isNaN(qtd) || isNaN(min)) {
        alert('Por favor, preencha todos os campos do insumo corretamente.');
        return;
    }

    if (qtd < 0) { 
        toast('A quantidade atual não pode ser negativa.', 'err'); 
        return; 
    }
    if (min < 0) { 
        toast('A quantidade mínima não pode ser negativa.', 'err'); 
        return; 
    }

    const payload = {
        nome: nome,
        qtdAtual: qtd,
        qtdMinima: min,
        unidade: und
    };

    if (insumoEmEdicaoId !== null) {
        payload.id = insumoEmEdicaoId;
    }

    try {
        const response = await fetch('/api/estoque/salvar', {
            method: 'POST',
            headers: getCsrfHeaders(),
            body: JSON.stringify(payload)
        });

        if (response.ok) {
            toast(insumoEmEdicaoId !== null ? 'Insumo atualizado!' : 'Insumo cadastrado!');
            fecharModalInsumo();
            carregarInsumosDoBanco(); 
        } else {
            const txtErro = await response.text();
            alert(txtErro);
        }
    } catch (error) {
        console.error("Erro ao salvar:", error);
        alert("Falha na comunicação com o servidor.");
    }
}

function abrirModalExcluir(id) {
    const insumo = insumos.find(i => i.id == id);
    if (!insumo) return;
    insumoEmEdicaoId = id;
    document.getElementById('excluirNome').textContent = insumo.nome;
    document.getElementById('modalExcluir').classList.add('open');
}

function fecharModalExcluir() {
    document.getElementById('modalExcluir').classList.remove('open');
}

async function confirmarExcluir() {
    if (insumoEmEdicaoId === null) return;

    try {
        const response = await fetch(`/api/estoque/${insumoEmEdicaoId}`, {
            method: 'DELETE',
            headers: getCsrfHeaders()
        });

        if (response.ok) {
            toast('Insumo removido com sucesso!');
            fecharModalExcluir();
            carregarInsumosDoBanco();
        } else {
            const txtErro = await response.text();
            alert("Erro ao excluir: " + txtErro);
        }
    } catch (error) {
        console.error("Erro ao deletar:", error);
    }
}