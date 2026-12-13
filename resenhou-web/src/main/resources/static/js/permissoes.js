async function carregarPermissoes() {
  document.body.removeAttribute("data-admin");

  try {
    const resposta = await fetch("/api/perfil", {
      headers: {
        Accept: "application/json",
      },
    });

    if (resposta.redirected || !resposta.ok) return;

    const perfil = await resposta.json();

    if (perfil.tipo === "ADMINISTRADOR") {
      document.body.dataset.admin = "true";
    }
  } catch (erro) {
    console.error("Não foi possível consultar as permissões.", erro);
  }
}

carregarPermissoes();