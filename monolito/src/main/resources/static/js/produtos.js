// ==========================================================================
// PRODUTOS.JS - Gerenciamento de Fichas Técnicas e Categorias do Cardápio
// ==========================================================================

let imagemStringGlobal = null;
let ingredientesSelecionados = [];
let idProdutoEmEdicao = null;

document.addEventListener('DOMContentLoaded', () => {
    const btnCat = document.getElementById('btnSalvarCategoriaFisica');
    if (btnCat) {
        btnCat.addEventListener('click', (e) => {
            e.preventDefault();
            salvarNovaCategoriaExplicita();
        });
    }
});

// Retorna os headers CSRF + Content-Type para requisições seguras ao Monolito
function getCsrfHeaders() {
    const csrfMeta   = document.querySelector('meta[name="_csrf"]');
    const headerMeta = document.querySelector('meta[name="_csrf_header"]');
    const headers = { 'Content-Type': 'application/json' };
    if (csrfMeta && headerMeta && csrfMeta.content && headerMeta.content) {
        headers[headerMeta.content] = csrfMeta.content;
    }
    return headers;
}

async function salvarNovaCategoriaExplicita() {
    const inputElement = document.getElementById('cadastroCategoriaNomeUnico');
    const nomeCat = inputElement ? inputElement.value.trim() : '';
    
    if (!nomeCat) { 
        alert("Por favor, digite um nome válido!"); 
        return; 
    }

    try {
        const response = await fetch('/api/categorias', {
            method: 'POST',
            headers: getCsrfHeaders(),
            body: JSON.stringify({ nome: nomeCat }) 
        });
        if (response.ok) {
            window.location.reload();
        } else {
            // 🧙‍♂️ CAPTURA DINÂMICA: Lê a mensagem da Exception do ValidadorTamanho do Java
            const txtErro = await response.text();
            alert(txtErro);
        }
    } catch (error) {
        alert("Erro de conexão.");
    }
}

async function deletarCategoria(id) {
    if (!confirm('Deseja realmente excluir esta categoria? Os produtos vinculados serão movidos para "Geral".')) return;
    try {
        const response = await fetch('/api/categorias/' + id, { 
            method: 'DELETE',
            headers: getCsrfHeaders()
        });
        if (response.ok) {
            window.location.reload();
        } else {
            const txtErro = await response.text();
            alert("Erro ao excluir: " + txtErro);
        }
    } catch (e) { 
        alert('Erro de conexão ao remover categoria.'); 
    }
}

function abrirModalProduto(id = null) {
    idProdutoEmEdicao = id;
    const titulo = document.getElementById('modalProdutoTitulo');
    const btnExcluir = document.getElementById('btnExcluirProduto');
    const btnSalvar = document.getElementById('btnSalvarProdutoGeral');
    
    if (id === null) {
        titulo.textContent = "Novo Produto";
        if(btnExcluir) btnExcluir.style.display = "none";
        if(btnSalvar) btnSalvar.textContent = "Cadastrar";
        limparFormularioProduto();
    } else {
        titulo.textContent = "Editar Ficha do Produto";
        if(btnExcluir) btnExcluir.style.display = "inline-flex";
        if(btnSalvar) btnSalvar.textContent = "Salvar Alterações";
    }
    document.getElementById('modalProduto').style.display = 'flex';
}

function fecharModalProduto() { document.getElementById('modalProduto').style.display = 'none'; }
function abrirModalCategoria() { document.getElementById('modalCategoria').style.display = 'flex'; }
function fecharModalCategoria() { document.getElementById('modalCategoria').style.display = 'none'; }

function limparFormularioProduto() {
    document.getElementById('prodNome').value = '';
    document.getElementById('prodPreco').value = '0';
    document.getElementById('toggleFicha').checked = false;
    toggleAreaFicha(false);
    document.getElementById('previewImg').style.display = 'none';
    document.getElementById('previewIcon').style.display = 'block';
    imagemStringGlobal = null;
    ingredientesSelecionados = [];
    renderLista();
}

function previewImagem(input) {
    const file = input.files[0];
    if (file) {
        const reader = new FileReader();
        reader.onload = function(e) {
            document.getElementById('previewImg').src = e.target.result;
            document.getElementById('previewImg').style.display = 'block';
            document.getElementById('previewIcon').style.display = 'none';
            imagemStringGlobal = e.target.result;
        }
        reader.readAsDataURL(file);
    }
}

async function abrirModalEditarProduto(id) {
    abrirModalProduto(id);
    try {
        const response = await fetch('/api/produtos/' + id);
        const produto = await response.json();
        
        document.getElementById('prodNome').value = produto.nome;
        document.getElementById('prodCat').value = produto.categoria;
        document.getElementById('prodPreco').value = produto.precoVenda;
        
        const fichaAtiva = produto.usaControleEstoque === true;
        document.getElementById('toggleFicha').checked = fichaAtiva;
        toggleAreaFicha(fichaAtiva);

        if (produto.imagemBase64) {
            document.getElementById('previewImg').src = produto.imagemBase64;
            document.getElementById('previewImg').style.display = 'block';
            document.getElementById('previewIcon').style.display = 'none';
            imagemStringGlobal = produto.imagemBase64;
        }
        
        ingredientesSelecionados = (produto.fichaTecnica || []).map(item => ({
            id: item.insumoId || (item.insumo ? item.insumo.id : null),
            nome: item.insumoNome || (item.insumo ? item.insumo.nome : 'Insumo'),
            quantidade: item.quantidade != null ? item.quantidade : (item.quantidadeInsumo != null ? item.quantidadeInsumo : 0),
            unidade: item.unidade
        }));
        renderLista();
    } catch (error) {
        alert("Erro ao ler dados do produto.");
    }
}

function confirmarAdicaoInsumoCombo() {
    const combo = document.getElementById('comboInsumosEstoque');
    const selectedOption = combo.options[combo.selectedIndex];
    
    if (!selectedOption || combo.value === "") {
        alert('Por favor, selecione um ingrediente válido na lista!');
        return;
    }

    const idInsumo = parseInt(combo.value);
    const nomeInsumo = selectedOption.getAttribute('data-nome');
    const unidadeInsumo = selectedOption.getAttribute('data-unidade');

    if (ingredientesSelecionados.some(ing => ing.id === idInsumo)) {
        alert('Este ingrediente já foi adicionado à composição deste produto!');
        return;
    }

    ingredientesSelecionados.push({
        id: idInsumo,
        nome: nomeInsumo,
        quantidade: 1,
        unidade: unidadeInsumo
    });

    renderLista();
    combo.value = ""; 
}

function removerIngredienteDaLista(index) { ingredientesSelecionados.splice(index, 1); renderLista(); }

function atualizarQuantidadeIngrediente(index, qte) { 
    if(ingredientesSelecionados[index]) {
        ingredientesSelecionados[index].quantidade = parseFloat(qte) || 0; 
    }
}

function renderLista() {
    const container = document.getElementById('listaIngredientes');
    if (!container) return;
    container.innerHTML = '';
    
    ingredientesSelecionados.forEach((ing, index) => {
        const itemDiv = document.createElement('div');
        itemDiv.style = "display: flex; align-items: center; justify-content: space-between; gap: 10px; background: var(--bg-main); padding: 8px 12px; border: 1px solid var(--border-color); border-radius: 8px;";
        itemDiv.innerHTML = `
            <span style="font-weight: 500; font-size: 0.9rem; color: var(--text-primary); flex: 1;">${ing.nome}</span>
            <div style="display: flex; align-items: center; gap: 5px;">
                <input type="number" step="0.001" value="${ing.quantidade}" oninput="atualizarQuantidadeIngrediente(${index}, this.value)" style="width: 75px; padding: 5px; border: 1px solid var(--border-color); border-radius: 6px; text-align: center; background: var(--bg-card); color: var(--text-primary);" min="0">
                <span style="font-size: 0.85rem; color: var(--text-muted); width: 30px;">${ing.unidade}</span>
            </div>
            <button type="button" onclick="removerIngredienteDaLista(${index})" style="background: none; border: none; color: #ef4444; cursor: pointer; padding: 5px;"><i class="fas fa-trash-can"></i></button>
        `;
        container.appendChild(itemDiv);
    });
}

async function salvarProduto() {
    const nome = document.getElementById('prodNome').value.trim();
    if (!nome) { alert('Digite o nome do produto.'); return; }
    
    const preco = parseFloat(document.getElementById('prodPreco').value);
    if (!isNaN(preco) && preco < 0) { alert('O preço de venda não pode ser negativo.'); return; }

    const fichaAtiva = document.getElementById('toggleFicha').checked;

    const produto = {
        nome: nome,
        categoria: document.getElementById('prodCat').value,
        precoVenda: preco || 0,
        imagemBase64: imagemStringGlobal,
        usaControleEstoque: fichaAtiva,
        fichaTecnica: fichaAtiva ? ingredientesSelecionados.map(ing => ({
            insumoId: ing.id,
            quantidade: ing.quantidade,
            unidade: ing.unidade
        })) : []
    };

    if (idProdutoEmEdicao !== null) {
        produto.id = idProdutoEmEdicao;
    }

    try {
        const response = await fetch('/produtos/salvar', {
            method: 'POST',
            headers: getCsrfHeaders(),
            body: JSON.stringify(produto)
        });

        if (response.ok) {
            if (!fichaAtiva && idProdutoEmEdicao === null) {
                await fetch('/api/estoque/garantir-insumo', {
                    method: 'POST',
                    headers: getCsrfHeaders(),
                    body: JSON.stringify({ nome: nome, unidade: 'un' })
                }).catch(() => {});
            }
            window.location.reload();
        } else {
            // 🧙‍♂️ CAPTURA DINÂMICA: Exibe o erro de estouro de caracteres gerado pelo Java
            const msg = await response.text();
            alert(msg);
        }
    } catch (e) {
        alert('Erro de conexão ao salvar.');
    }
}

async function deletarProduto() {
    if (!idProdutoEmEdicao || !confirm("Deseja realmente excluir este produto?")) return;
    try {
        const response = await fetch('/produtos/' + idProdutoEmEdicao, {
            method: 'DELETE',
            headers: getCsrfHeaders()
        });
        if (response.ok) {
            window.location.reload();
        } else {
            alert('Erro ao excluir o produto.');
        }
    } catch (e) {
        alert('Erro de conexão ao excluir.');
    }
}

function toggleAreaFicha(estaAtivo) { document.getElementById('areaFichaTecnica').style.display = estaAtivo ? 'block' : 'none'; }