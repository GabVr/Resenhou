(() => {
  const area = document.querySelector("#minhasAvaliacoesLista");
  const busca = document.querySelector("#buscaMinhasAvaliacoes");
  const mensagem = document.querySelector("#mensagemMinhasAvaliacoes");
  const formulario = document.querySelector("#editarMinhaAvaliacaoForm");
  const erroFormulario = document.querySelector("#erroMinhaAvaliacao");
  const salvar = document.querySelector("#salvarMinhaAvaliacao");
  const elementoModal = document.querySelector("#editarMinhaAvaliacaoModal");
  const modal = bootstrap.Modal.getOrCreateInstance(elementoModal);

  let avaliacoes = [];
  let livros = new Map();
  let editando = null;
  let ocupado = false;

  formulario.elements.nota.innerHTML = Array.from(
    { length: 11 },
    (_, indice) => {
      const nota = indice / 2;

      return `<option value="${nota}">
        ${nota.toLocaleString("pt-BR")}
      </option>`;
    }
  ).join("");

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

  function tituloLivro(id) {
    return livros.get(Number(id))?.titulo || `Livro #${id}`;
  }

  function atualizarControles() {
    salvar.disabled = ocupado;
    formulario.elements.nota.disabled = ocupado;
    formulario.elements.texto.disabled = ocupado;

    area.querySelectorAll("button").forEach((botao) => {
      botao.disabled = ocupado;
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
      throw new Error("Faça login novamente para continuar.");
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

  function renderizar() {
    const termo = busca.value.trim().toLocaleLowerCase("pt-BR");

    const resultados = avaliacoes.filter((avaliacao) =>
      `${tituloLivro(avaliacao.livroId)} ${avaliacao.texto}`
        .toLocaleLowerCase("pt-BR")
        .includes(termo)
    );

    area.innerHTML = resultados.map((avaliacao) => {
      const nota = Number(avaliacao.nota).toLocaleString("pt-BR");
      const data = avaliacao.data
        ? avaliacao.data.split("-").reverse().join("/")
        : "";

      return `
        <div class="col-md-6 col-lg-4">
          <article class="card h-100">
            <div class="card-body">
              <h2 class="h5">
                ${escapar(tituloLivro(avaliacao.livroId))}
              </h2>
              <strong>Nota: ${escapar(nota)} / 5</strong>
              <small class="d-block text-muted">${escapar(data)}</small>

              <p class="mt-3" style="white-space: pre-wrap;">${escapar(avaliacao.texto)}</p>

              <div class="d-flex gap-2">
                <button class="btn btn-outline-moss btn-sm"
                        type="button" data-action="editar"
                        data-id="${Number(avaliacao.id)}">
                  Editar
                </button>
                <button class="btn btn-outline-danger btn-sm"
                        type="button" data-action="excluir"
                        data-id="${Number(avaliacao.id)}">
                  Excluir
                </button>
              </div>
            </div>
          </article>
        </div>
      `;
    }).join("");

    mensagem.textContent = resultados.length
      ? `${resultados.length} avaliação(ões)`
      : avaliacoes.length
        ? "Nenhuma avaliação corresponde à busca."
        : "Você ainda não publicou avaliações.";

    atualizarControles();
  }

  busca.addEventListener("input", renderizar);

  area.addEventListener("click", async (evento) => {
    const botao = evento.target.closest("button[data-action]");
    if (!botao || ocupado) return;

    const id = Number(botao.dataset.id);
    const avaliacao = avaliacoes.find((item) => Number(item.id) === id);
    if (!avaliacao) return;

    if (botao.dataset.action === "editar") {
      editando = avaliacao;
      formulario.elements.nota.value = String(Number(avaliacao.nota));
      formulario.elements.texto.value = avaliacao.texto;

      document.querySelector("#livroMinhaAvaliacao").textContent =
        tituloLivro(avaliacao.livroId);

      erroFormulario.classList.add("d-none");
      modal.show();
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

      avaliacoes = avaliacoes.filter((item) => Number(item.id) !== id);
      renderizar();
    } catch (erro) {
      mensagem.textContent = erro.message;
    } finally {
      ocupado = false;
      atualizarControles();
    }
  });

  formulario.addEventListener("submit", async (evento) => {
    evento.preventDefault();

    if (ocupado || !editando || !formulario.reportValidity()) return;

    const nota = Number(formulario.elements.nota.value);
    const texto = formulario.elements.texto.value.trim();

    erroFormulario.classList.add("d-none");

    if (!texto || texto.length > 2000 ||
        !Number.isFinite(nota) || nota < 0 || nota > 5 ||
        !Number.isInteger(nota * 2)) {
      erroFormulario.textContent = "Informe uma nota válida e um comentário.";
      erroFormulario.classList.remove("d-none");
      return;
    }

    ocupado = true;
    atualizarControles();

    try {
      const atualizada = await requisicao(
        `/api/avaliacoes/${editando.id}`,
        {
          method: "PUT",
          headers: cabecalhos(),
          body: JSON.stringify({
            livroId: editando.livroId,
            nota,
            texto,
          }),
        }
      );

      avaliacoes = avaliacoes.map((item) =>
        Number(item.id) === Number(atualizada.id) ? atualizada : item
      );

      renderizar();
      editando = null;

      // Libera o fechamento após a requisição terminar.
      ocupado = false;
      modal.hide();
    } catch (erro) {
      erroFormulario.textContent = erro.message;
      erroFormulario.classList.remove("d-none");
    } finally {
      ocupado = false;
      atualizarControles();
    }
  });

  elementoModal.addEventListener("hide.bs.modal", (evento) => {
    if (ocupado) evento.preventDefault();
  });

  async function carregar() {
    try {
      avaliacoes = await requisicao("/api/avaliacoes/minhas");

      try {
        const catalogo = await requisicao("/api/livros");
        livros = new Map(catalogo.map((livro) => [Number(livro.id), livro]));
      } catch {
        // As avaliações continuam acessíveis sem os títulos do catálogo.
      }

      renderizar();
    } catch (erro) {
      mensagem.textContent = erro.message;
    }
  }

  carregar();
})();