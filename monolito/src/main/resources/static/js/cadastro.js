/**
 * Script de controle e validacao da tela de cadastro - StockLanches
 */

function carregarNovoCaptcha() {
    const img = document.getElementById('captchaImage');
    const loading = document.getElementById('captchaLoading');
    const idInput = document.getElementById('captchaId');
    const tentativaInput = document.getElementById('captchaTentativa');

    img.classList.add('hidden');
    loading.classList.remove('hidden');
    tentativaInput.value = '';

    fetch('http://localhost:8091/api/captcha/novo')
        .then(response => {
            if (!response.ok) throw new Error();
            return response.json();
        })
        .then(data => {
            idInput.value = data.id;
            img.src = data.imagemBase64;
            img.classList.remove('hidden');
            loading.classList.add('hidden');
        })
        .catch(() => {
            loading.textContent = "Erro ao carregar validação.";
        });
}

// Dispara o carregamento do captcha inicial assim que o DOM estiver pronto
document.addEventListener('DOMContentLoaded', carregarNovoCaptcha);

// Validação frontend de e-mail duplicado e senhas cruzadas
async function validarFormCadastro(e) {
    e.preventDefault();
    const email = document.getElementById('email').value.trim();
    const senha = document.getElementById('senha').value;
    const confirm = document.getElementById('confirm_password').value;

    // Validação de senhas
    if (senha !== confirm) {
        mostrarErroCadastro('As senhas não coincidem!');
        return false;
    }

    // Verifica e-mail duplicado via API
    try {
        const resp = await fetch('/api/usuarios/email-disponivel?email=' + encodeURIComponent(email));
        if (resp.ok) {
            const data = await resp.json();
            if (!data.disponivel) {
                mostrarErroCadastro('Este e-mail já está cadastrado. Tente outro ou faça login.');
                return false;
            }
        }
    } catch (err) {
        // Se a API falhar, deixa o backend validar na marra
    }

    // ✨ CORREÇÃO PREVENTIVA DA TELA ESCURA CONGELADA ✨
    // Limpa travamentos de overflow e remove overlays do Tailwind/Modais antes do redirect de sucesso
    document.body.style.overflow = 'unset';
    document.querySelectorAll('.modal-backdrop, .fixed, .inset-0').forEach(el => {
        if (el.classList.contains('bg-black/50') || el.classList.contains('bg-slate-900/50')) {
            el.remove();
        }
    });

    // Submete o formulario de forma limpa
    e.target.removeEventListener('submit', validarFormCadastro);
    e.target.submit();
}

function mostrarErroCadastro(msg) {
    let el = document.getElementById('erro-frontend');
    if (!el) {
        el = document.createElement('div');
        el.id = 'erro-frontend';
        el.className = 'mb-4 bg-rose-50 border border-rose-200 text-rose-700 px-4 py-2.5 rounded-xl text-xs font-medium flex items-center gap-2';
        el.innerHTML = '<i class="fas fa-circle-exclamation"></i><span></span>';
        const form = document.getElementById('formCadastro');
        form.parentNode.insertBefore(el, form);
    }
    el.querySelector('span').textContent = msg;
    el.style.display = 'flex';
    el.scrollIntoView({behavior:'smooth', block:'center'});
}