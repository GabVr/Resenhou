(() => {
  const areaLivros = document.querySelector("#catalogResults, #diarioLista");
  const elementoModal = document.querySelector("#ratingModal");
  const modal = bootstrap.Modal.getOrCreateInstance(elementoModal);

  const formulario = document.querySelector("#avaliacaoForm");
  const lista = document.querySelector("#listaAvaliacoes");
  const mensagem = document.querySelector("#mensagemAvaliacoes");
  const erroFormulario = document.querySelector("#erroAvaliacao");
  const tituloFormulario = document.querySelector("#tituloFormularioAvaliacao");
  const salvar = document.querySelector("#salvarAvaliacao");
  const cancelar = document.querySelector("#cancelarEdicaoAvaliacao");

  let livroId = null;
  let editandoId = null;
  let avaliacoes = [];
  let minhasIds = new Set();
  let ocupado = false;
  let carregado = false;

  function atualizarControles() {
    const bloquear = ocupado || !carregado;

    formulario.elements.nota.disabled = bloquear;
    formulario.elements.texto.disabled = bloquear;
    salvar.disabled = bloquear;
    cancelar.disabled = ocupado;

    lista.querySelectorAll("button").forEach((botao) => {
      botao.disabled = bloquear;
    });
  }

  function cabecalhos() {
    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const nome = document.querySelector('meta[name="_csrf_header"]')?.content;

    if (!token || !nome) {
      throw new Error("Recarregue a página antes de continuar.");
    }

    return {
      "Content-Type": "application/json",
      [nome]: token,
    };
  }

  async function requisicao(url, opcoes = {}) {
    const resposta = await fetch(url, opcoes);

    if (resposta.redirected || resposta.status === 401) {
      throw new Error("Faça login novamente para acessar as avaliações.");
    }

    if (!resposta.ok) {
      let detalhe;

      try {
        detalhe = await resposta.json();
      } catch {
        detalhe = null;
      }

      throw new Error(
        detalhe?.message ||
        detalhe?.detail ||
        `Não foi possível concluir a operação: HTTP ${resposta.status}`
      );
    }

    return resposta.status === 204 ? null : resposta.json();
  }

  function escapar(valor) {
    const caracteres = {
      "&": "&amp;",
      "<": "&lt;",
      ">": "&gt;",
      '"': "&quot;",
      "'": "&#39;",
    };

    return String(valor ?? "").replace(
      /[&<>"']/g,
      (caractere) => caracteres[caractere]
    );
  }

  function limparFormulario() {
    editandoId = null;
    formulario.reset();
    tituloFormulario.textContent = "Escrever avaliação";
    salvar.textContent = "Publicar avaliação";
    cancelar.classList.add("d-none");
    erroFormulario.classList.add("d-none");
  }

  function renderizar() {
    lista.innerHTML = avaliacoes.map((avaliacao) => {
      const minha = minhasIds.has(Number(avaliacao.id));
      const nota = Number(avaliacao.nota).toLocaleString("pt-BR");
      const data = avaliacao.data
        ? avaliacao.data.split("-").reverse().join("/")
        : "";

      return `
        <article class="border rounded p-3 mb-3">
          <div class="d-flex justify-content-between gap-2">
            <strong>
              ${minha ? "Você" : `Leitor #${Number(avaliacao.usuarioId)}`}
            </strong>
            <span>Nota: ${escapar(nota)} / 5</span>
          </div>

          <small class="text-muted">${escapar(data)}</small>

          <p class="mt-2 mb-0" style="white-space: pre-wrap;">${escapar(avaliacao.texto)}</p>

          ${minha ? `
            <div class="d-flex gap-2 mt-3">
              <button type="button"
                      class="btn btn-outline-moss btn-sm"
                      data-avaliacao-action="editar"
                      data-id="${Number(avaliacao.id)}">
                Editar
              </button>

              <button type="button"
                      class="btn btn-outline-danger btn-sm"
                      data-avaliacao-action="excluir"
                      data-id="${Number(avaliacao.id)}">
                Excluir
              </button>
            </div>
          ` : ""}
        </article>
      `;
    }).join("");

    mensagem.textContent = avaliacoes.length
      ? `${avaliacoes.length} avaliação(ões)`
      : "Este livro ainda não recebeu avaliações.";

    atualizarControles();
  }

  async function carregarAvaliacoes() {
    carregado = false;
    atualizarControles();

    const [doLivro, minhas] = await Promise.all([
      requisicao(`/api/avaliacoes/buscar/livro?livroId=${livroId}`),
      requisicao("/api/avaliacoes/minhas"),
    ]);

    avaliacoes = doLivro;
    minhasIds = new Set(minhas.map((item) => Number(item.id)));
    carregado = true;

    renderizar();
  }

  areaLivros.addEventListener("click", async (evento) => {
    const botao = evento.target.closest(
      'button[data-action="avaliacoes"]'
    );

    if (!botao || ocupado) return;

    livroId = Number(botao.dataset.id);
    ocupado = true;
    carregado = false;
    avaliacoes = [];
    minhasIds = new Set();

    limparFormulario();
    lista.innerHTML = "";
    mensagem.textContent = "Carregando avaliações...";

    document.querySelector("#livroAvaliacoes").textContent =
    botao.dataset.livroTitulo ||
    botao.closest(".book-card")?.querySelector("h3")?.textContent ||
    `Livro #${livroId}`;
    atualizarControles();
    modal.show();

    try {
      await carregarAvaliacoes();
    } catch (erro) {
      mensagem.textContent = erro.message;
    } finally {
      ocupado = false;
      atualizarControles();
    }
  });

  cancelar.addEventListener("click", () => {
    if (!ocupado) limparFormulario();
  });

  lista.addEventListener("click", async (evento) => {
    const botao = evento.target.closest("button[data-avaliacao-action]");

    if (!botao || ocupado || !carregado) return;

    const id = Number(botao.dataset.id);
    const avaliacao = avaliacoes.find((item) => Number(item.id) === id);

    if (!avaliacao || !minhasIds.has(id)) return;

    if (botao.dataset.avaliacaoAction === "editar") {
      editandoId = id;
      formulario.elements.nota.value = String(Number(avaliacao.nota));
      formulario.elements.texto.value = avaliacao.texto;
      tituloFormulario.textContent = "Editar minha avaliação";
      salvar.textContent = "Salvar alterações";
      cancelar.classList.remove("d-none");
      erroFormulario.classList.add("d-none");
      formulario.scrollIntoView({ behavior: "smooth", block: "nearest" });
      return;
    }

    if (!window.confirm("Deseja excluir sua avaliação?")) return;

    ocupado = true;
    atualizarControles();

    try {
      await requisicao(`/api/avaliacoes/${id}`, {
        method: "DELETE",
        headers: cabecalhos(),
      });
    } catch (erro) {
      mensagem.textContent = erro.message;
      ocupado = false;
      atualizarControles();
      return;
    }

    if (editandoId === id) limparFormulario();

    try {
      await carregarAvaliacoes();
    } catch (erro) {
      mensagem.textContent =
        "Avaliação excluída. Feche e abra novamente para atualizar.";
    } finally {
      ocupado = false;
      atualizarControles();
    }
  });

  formulario.addEventListener("submit", async (evento) => {
    evento.preventDefault();

    if (ocupado || !carregado || !formulario.reportValidity()) return;

    const nota = Number(formulario.elements.nota.value);
    const texto = formulario.elements.texto.value.trim();

    erroFormulario.classList.add("d-none");

    if (!texto || texto.length > 2000 ||
        !Number.isFinite(nota) || nota < 0 || nota > 5 ||
        !Number.isInteger(nota * 2)) {
      erroFormulario.textContent =
        "Informe nota de 0 a 5 em passos de 0,5 e um comentário de até 2.000 caracteres.";
      erroFormulario.classList.remove("d-none");
      return;
    }

    ocupado = true;
    atualizarControles();

    try {
      await requisicao(
        editandoId === null
          ? "/api/avaliacoes"
          : `/api/avaliacoes/${editandoId}`,
        {
          method: editandoId === null ? "POST" : "PUT",
          headers: cabecalhos(),
          body: JSON.stringify({ livroId, nota, texto }),
        }
      );
    } catch (erro) {
      erroFormulario.textContent = erro.message;
      erroFormulario.classList.remove("d-none");
      ocupado = false;
      atualizarControles();
      return;
    }

    limparFormulario();

    try {
      await carregarAvaliacoes();
    } catch (erro) {
      mensagem.textContent =
        "Avaliação salva. Feche e abra novamente para atualizar.";
    } finally {
      ocupado = false;
      atualizarControles();
    }
  });

  // Evita fechar e trocar de livro durante uma requisição.
  elementoModal.addEventListener("hide.bs.modal", (evento) => {
    if (ocupado) evento.preventDefault();
  });
})();