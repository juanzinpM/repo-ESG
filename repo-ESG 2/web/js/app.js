"use strict";

const css = getComputedStyle(document.documentElement);
const COR_PILAR = {
  AMBIENTAL: css.getPropertyValue("--pilar-AMBIENTAL").trim(),
  SOCIAL: css.getPropertyValue("--pilar-SOCIAL").trim(),
  GOVERNANCA: css.getPropertyValue("--pilar-GOVERNANCA").trim(),
};
const TIPO_META = { REDUCAO: "redução", AUMENTO: "aumento", LIMITE: "limite máximo" };
const NOME_PILAR = { AMBIENTAL: "Ambiental", SOCIAL: "Social", GOVERNANCA: "Governança" };

const ICONE = {
  ATINGIDA: "✓", NO_CAMINHO: "✓", ATENCAO: "!", EM_RISCO: "▲", CRITICA: "✕", SEM_DADOS: "–",
  VALIDA: "✓", CONFIRMADA: "✓", SUSPEITA: "?", CRITICO: "✕", ALTO: "▲", MEDIO: "!", BAIXO: "i",
};
const ROTULO = {
  ATINGIDA: "Atingida", NO_CAMINHO: "No caminho", ATENCAO: "Atenção", EM_RISCO: "Em risco",
  CRITICA: "Crítica", SEM_DADOS: "Sem dados", VALIDA: "Válida", CONFIRMADA: "Confirmada",
  SUSPEITA: "Suspeita", CRITICO: "Crítico", ALTO: "Alto", MEDIO: "Médio", BAIXO: "Baixo",
};

async function api(url, opcoes = {}) {
  const resp = await fetch(url, opcoes);
  const texto = await resp.text();
  const dados = texto ? JSON.parse(texto) : null;
  if (!resp.ok) {
    throw new Error(dados && dados.mensagem ? dados.mensagem : `Erro HTTP ${resp.status}`);
  }
  return dados;
}

function esc(valor) {
  return String(valor ?? "").replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const fmtNum = (v, casas) => {
  if (v === null || v === undefined || Number.isNaN(v)) return "–";
  const c = casas ?? (Math.abs(v) >= 100 ? 0 : Math.abs(v) >= 10 ? 1 : 2);
  return v.toLocaleString("pt-BR", { minimumFractionDigits: c, maximumFractionDigits: c });
};
const fmtPct = v => fmtNum(v, 0) + "%";
const MESES = ["jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez"];
const fmtMes = p => { const [a, m] = p.split("-"); return `${MESES[+m - 1]}/${a.slice(2)}`; };
const paraData = p => { const [a, m] = p.split("-"); return new Date(+a, +m - 1, 1); };
const fmtDataHora = iso => iso ? new Date(iso).toLocaleString("pt-BR") : "–";

function selo(codigo, rotulo) {
  return `<span class="status st-${esc(codigo)}"><i aria-hidden="true">${ICONE[codigo] || "•"}</i>${esc(rotulo || ROTULO[codigo] || codigo)}</span>`;
}

function mostrarMensagem(id, tipo, html) {
  const el = document.getElementById(id);
  el.className = "mensagem " + tipo;
  el.innerHTML = html;
}

const tooltip = document.getElementById("tooltip");
function mostrarDica(evento, html) {
  tooltip.innerHTML = html;
  tooltip.hidden = false;
  const larg = tooltip.offsetWidth;
  const x = evento.clientX + 14 + larg > window.innerWidth ? evento.clientX - larg - 14 : evento.clientX + 14;
  tooltip.style.left = x + "px";
  tooltip.style.top = (evento.clientY + 14) + "px";
}
const esconderDica = () => { tooltip.hidden = true; };

const PAGINAS = {
  painel: { titulo: "Painel", carregar: carregarPainel },
  cadastros: { titulo: "Cadastros", carregar: carregarCadastros },
  indicadores: { titulo: "Indicadores", carregar: carregarIndicadores },
  coleta: { titulo: "Lançar dados", carregar: carregarColeta },
  riscos: { titulo: "Riscos", carregar: carregarRiscos },
  transparencia: { titulo: "Relatório", carregar: carregarRelatorio },
};
let paginaAtual = "painel";
let ultimoPainel = null;
let ultimaSerie = null;

function navegar() {
  const nome = (location.hash || "#painel").slice(1);
  paginaAtual = PAGINAS[nome] ? nome : "painel";
  document.querySelectorAll(".pagina").forEach(p => { p.hidden = p.id !== "pagina-" + paginaAtual; });
  document.querySelectorAll(".abas a").forEach(a => {
    const ativa = a.dataset.pagina === paginaAtual;
    a.classList.toggle("ativo", ativa);
    if (ativa) a.setAttribute("aria-current", "page"); else a.removeAttribute("aria-current");
  });
  document.title = `${PAGINAS[paginaAtual].titulo} – MetaESG`;
  PAGINAS[paginaAtual].carregar().catch(erro => console.error(erro));
}

async function carregarCabecalho() {
  const [info, integridade] = await Promise.all([api("/api/info"), api("/api/integridade")]);
  const anterior = mesAnterior(info.mesAtual);
  document.getElementById("empresa").textContent =
    `${info.empresa}. Dados fechados até ${nomeMes(anterior)}; ${nomeMes(info.mesAtual)} ainda está em andamento.`;
  document.getElementById("aviso-ficticio").hidden = !info.dadosFicticios;
  document.getElementById("menu-rodape").textContent =
    `MetaESG ${info.versao}, APS de Linguagem de Programação Orientada a Objetos (UNIP). Dados guardados em: ${info.persistencia}.`;
  document.getElementById("selo-integridade").innerHTML = integridade.integra
    ? `${selo("VALIDA", "Histórico íntegro")} (${integridade.totalVerificado} medições conferidas)`
    : selo("CRITICO", "Histórico adulterado");
}

const MESES_LONGOS = ["janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto",
  "setembro", "outubro", "novembro", "dezembro"];
function nomeMes(p) { const [a, m] = p.split("-"); return `${MESES_LONGOS[+m - 1]} de ${a}`; }
function mesAnterior(p) { const d = paraData(p); d.setMonth(d.getMonth() - 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`; }

async function carregarPainel() {
  const d = await api("/api/painel");
  ultimoPainel = d;
  const c = d.contagemStatus;
  const noRumo = c.ATINGIDA + c.NO_CAMINHO;
  const pedemAcao = c.ATENCAO + c.EM_RISCO + c.CRITICA;
  const total = d.metas.length;
  document.getElementById("manchete").textContent =
    `${noRumo} das ${total} metas estão no rumo. ${pedemAcao} ${pedemAcao === 1 ? "pede" : "pedem"} ação.`;
  const p = d.indice.porPilar;
  const pilar = k => `<span class="chip" style="background:${COR_PILAR[k]}"></span>${NOME_PILAR[k]} <b>${fmtNum(p[k], 1)}</b>`;
  const ultimo = d.historico[d.historico.length - 1];
  document.getElementById("resumo-indice").innerHTML =
    `Índice ESG de ${ultimo ? nomeMes(ultimo.periodo) : "hoje"}: <b>${fmtNum(d.indice.geral, 1)}</b> de 100, ` +
    `maturidade ${esc(d.indice.classificacao.toLowerCase())}. Por pilar: ${pilar("AMBIENTAL")}, ${pilar("SOCIAL")} e ${pilar("GOVERNANCA")}.`;

  desenharTrilhas(d.metas);
  desenharHistorico(d.historico);

  document.getElementById("painel-alertas").innerHTML =
    d.alertas.slice(0, 4).map(itemAlerta).join("") || "<li>Nenhum risco identificado.</li>";
  document.getElementById("painel-melhorias").innerHTML = d.melhorias.map(m => `
    <li><div class="nome-melhoria">${esc(m.codigo)} ${esc(m.indicador)}</div>
      <div class="ganho">+${fmtNum(m.ganhoIndice, 1)} <small>pontos no índice</small></div>
      <div>${selo(m.status)}</div>
      <div class="acao">${esc(m.acao)}</div></li>`).join("");
}

function itemAlerta(a) {
  return `<li>
    <div class="cabeca-alerta">${selo(a.nivel)}<span class="titulo-alerta">${esc(a.titulo)}</span></div>
    <div class="texto-alerta">${esc(a.descricao)}</div>
    <div class="acao-alerta">O que fazer: ${esc(a.recomendacao)}</div></li>`;
}

let indicadoresCache = [];
async function carregarIndicadores() {
  if (!indicadoresCache.length) indicadoresCache = await api("/api/indicadores");
  const sel = document.getElementById("sel-indicador");
  if (!sel.options.length) {
    sel.innerHTML = indicadoresCache.map(i =>
      `<option value="${i.id}">${esc(i.codigo)} ${esc(i.nome)} (${esc(i.unidade)})</option>`).join("");
    sel.addEventListener("change", () => mostrarIndicador(sel.value));
  }
  await mostrarIndicador(sel.value);
}

async function mostrarIndicador(id) {
  const d = await api("/api/indicadores/" + id);
  ultimaSerie = d;
  const ind = d.indicador;
  document.getElementById("ind-titulo").textContent = `${ind.codigo} ${ind.nome}`;
  document.getElementById("ind-descricao").textContent =
    `${ind.descricao} Pilar ${NOME_PILAR[ind.pilar].toLowerCase()}. Referências: ${ind.referencia}.`;
  const r = d.metas[0] ? d.metas[0].resultado : null;
  const meta = r ? r.meta : null;
  const sinal = v => (v >= 0 ? "+" : "") + fmtNum(v);
  document.getElementById("ind-kpis").innerHTML = r ? `
    <div><dt>Último valor (${r.periodoAtual ? nomeMes(r.periodoAtual) : "sem dados"})</dt>
      <dd>${fmtNum(r.valorAtual)} <small>${esc(ind.unidade)}</small></dd>
      <span class="apoio">O planejado para o mês era ${fmtNum(r.valorPlanejado)}.</span></div>
    <div><dt>Meta</dt>
      <dd>${fmtNum(meta.valorAlvo)} <small>até ${fmtMes(meta.prazo)}</small></dd>
      <span class="apoio">${esc(meta.descricao)}.</span></div>
    <div><dt>Caminho percorrido</dt>
      <dd>${fmtPct(r.progresso)}</dd>
      <span class="apoio">${selo(r.status)} O planejado era ${fmtPct(r.progressoPlanejado)}.</span></div>
    <div><dt>No ritmo atual, chega a</dt>
      <dd>${fmtNum(r.projecaoNoPrazo)} <small>${esc(ind.unidade)}</small></dd>
      <span class="apoio">Variação de ${sinal(r.variacaoMensal)} por mês (${esc(r.tendenciaRotulo.toLowerCase())}).</span></div>`
    : "";
  desenharSerie(d);

  document.querySelector("#tabela-medicoes tbody").innerHTML = d.medicoes.slice(0, 15).map(m => `
    <tr><td>${m.id}</td><td>${fmtMes(m.periodo)}</td><td class="num">${fmtNum(m.valor, 2)}</td>
      <td>${esc(m.origemDescricao)}</td><td>${selo(m.status)}</td>
      <td>${fmtDataHora(m.registradoEm)}</td>
      <td><code title="${esc(m.hash)}">${esc((m.hash || "").slice(0, 12))}…</code></td></tr>`).join("");
}

async function carregarCadastros() {
  const [lista, metas] = await Promise.all([api("/api/indicadores"), api("/api/metas")]);
  const ordemPilar = { AMBIENTAL: 0, SOCIAL: 1, GOVERNANCA: 2 };
  const indicadores = lista.slice().sort((a, b) =>
    ordemPilar[a.pilar] - ordemPilar[b.pilar] || a.codigo.localeCompare(b.codigo));
  indicadoresCache = lista;
  const sel = document.getElementById("meta-indicador");
  const escolhido = sel.value;
  sel.innerHTML = indicadores.map(i =>
    `<option value="${esc(i.codigo)}">${esc(i.codigo)} ${esc(i.nome)}</option>`).join("");
  if (escolhido) sel.value = escolhido;
  const unidade = () => {
    const i = indicadores.find(x => x.codigo === sel.value);
    document.getElementById("meta-unidade").textContent = i ? `em ${i.unidade}` : "";
  };
  sel.onchange = unidade;
  unidade();
  const porIndicador = {};
  metas.forEach(r => { (porIndicador[r.indicador.id] = porIndicador[r.indicador.id] || []).push(r); });
  document.querySelector("#tabela-cadastros tbody").innerHTML = indicadores.map(i => {
    const lista = porIndicador[i.id] || [];
    const meta = lista.map(r => `${TIPO_META[r.meta.tipo]}: ${fmtNum(r.meta.valorBase, 2)} → ${fmtNum(r.meta.valorAlvo, 2)} até ${fmtMes(r.meta.prazo)}`).join("<br>") || "sem meta";
    const situacao = lista.map(r => selo(r.status, r.statusRotulo)).join("<br>") || "–";
    return `<tr><td>${esc(i.codigo)}</td><td>${esc(i.nome)}</td><td>${NOME_PILAR[i.pilar]}</td>
      <td>${esc(i.unidade)}</td><td>${i.agregacao === "SOMA" ? "Soma" : "Média"}</td>
      <td>${meta}</td><td>${situacao}</td></tr>`;
  }).join("");
}

function esquecerIndicadores() {
  indicadoresCache = [];
  document.getElementById("sel-indicador").innerHTML = "";
  document.getElementById("form-indicador").innerHTML = "";
}

async function enviarCadastro(evento, url, idMensagem, sucesso) {
  evento.preventDefault();
  const dados = Object.fromEntries(new FormData(evento.target));
  try {
    const criado = await api(url, {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(dados),
    });
    mostrarMensagem(idMensagem, "ok", sucesso(criado));
    evento.target.reset();
    esquecerIndicadores();
    await carregarCadastros();
    return criado;
  } catch (erro) {
    mostrarMensagem(idMensagem, "erro", esc(erro.message));
    return null;
  }
}

document.getElementById("form-novo-indicador").addEventListener("submit", async evento => {
  const criado = await enviarCadastro(evento, "/api/indicadores", "msg-indicador",
    i => `Indicador <b>${esc(i.codigo)}</b> cadastrado no pilar ${NOME_PILAR[i.pilar]}. Agora cadastre a meta dele.`);
  if (criado) {
    document.getElementById("meta-indicador").value = criado.codigo;
    document.getElementById("meta-indicador").dispatchEvent(new Event("change"));
  }
});

document.getElementById("form-nova-meta").addEventListener("submit", evento =>
  enviarCadastro(evento, "/api/metas", "msg-meta",
    m => `Meta nº ${m.id} cadastrada (${TIPO_META[m.tipo]}, ${fmtNum(m.valorBase, 2)} → ${fmtNum(m.valorAlvo, 2)} até ${fmtMes(m.prazo)}).`));

async function carregarColeta() {
  if (!indicadoresCache.length) indicadoresCache = await api("/api/indicadores");
  const sel = document.getElementById("form-indicador");
  if (!sel.options.length) {
    sel.innerHTML = indicadoresCache.map(i =>
      `<option value="${esc(i.codigo)}">${esc(i.codigo)} ${esc(i.nome)}</option>`).join("");
    const unidade = () => {
      const i = indicadoresCache.find(x => x.codigo === sel.value);
      document.getElementById("form-unidade").textContent = i ? `em ${i.unidade}` : "";
    };
    sel.addEventListener("change", unidade);
    unidade();
  }
  const suspeitas = await api("/api/medicoes/suspeitas");
  document.querySelector("#tabela-suspeitas tbody").innerHTML = suspeitas.map(m => `
    <tr><td>${m.id}</td><td>${esc(m.codigo)}</td><td>${fmtMes(m.periodo)}</td>
      <td class="num">${fmtNum(m.valor, 2)}</td><td>${esc(m.motivoStatus)}</td>
      <td><button class="botao-secundario" type="button" data-confirmar="${m.id}">Confirmar valor</button></td></tr>`)
    .join("") || `<tr><td colspan="6">Nenhuma medição aguardando revisão.</td></tr>`;
}

document.getElementById("form-medicao").addEventListener("submit", async evento => {
  evento.preventDefault();
  const dados = Object.fromEntries(new FormData(evento.target));
  try {
    const m = await api("/api/medicoes", {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(dados),
    });
    const extra = m.status === "SUSPEITA"
      ? `<br>Atenção: o valor ficou <b>em revisão</b> (${esc(m.motivoStatus)})` : "";
    mostrarMensagem("msg-medicao", "ok", `Medição nº ${m.id} registrada.${extra}`);
    evento.target.reset();
    carregarCabecalho();
    carregarColeta();
  } catch (erro) {
    mostrarMensagem("msg-medicao", "erro", esc(erro.message));
  }
});

document.getElementById("form-csv").addEventListener("submit", async evento => {
  evento.preventDefault();
  const arquivo = evento.target.arquivo.files[0];
  if (!arquivo) return;
  try {
    const texto = await arquivo.text();
    const r = await api("/api/importacoes/csv?nome=" + encodeURIComponent(arquivo.name), {
      method: "POST", headers: { "Content-Type": "text/csv; charset=UTF-8" }, body: texto,
    });
    mostrarMensagem("msg-csv", r.rejeitadas ? "erro" : "ok",
      `${r.aceitas} aceita(s), ${r.suspeitas} suspeita(s), ${r.rejeitadas} rejeitada(s).` +
      (r.mensagens.length ? `<ul>${r.mensagens.map(t => `<li>${esc(t)}</li>`).join("")}</ul>` : ""));
    carregarCabecalho();
    carregarColeta();
  } catch (erro) {
    mostrarMensagem("msg-csv", "erro", esc(erro.message));
  }
});

document.getElementById("btn-sensores").addEventListener("click", async () => {
  try {
    const r = await api("/api/coletas/sensores", { method: "POST" });
    mostrarMensagem("msg-sensores", "ok", `${r.aceitas} leitura(s) registrada(s) pelos medidores.`);
    carregarCabecalho();
  } catch (erro) {
    mostrarMensagem("msg-sensores", "erro", esc(erro.message));
  }
});

document.getElementById("tabela-suspeitas").addEventListener("click", async evento => {
  const id = evento.target.dataset.confirmar;
  if (!id) return;
  const justificativa = prompt("Justificativa da confirmação (ex.: conferido com a fatura original):");
  if (!justificativa) return;
  try {
    await api(`/api/medicoes/${id}/confirmar`, {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ justificativa }),
    });
    carregarColeta();
  } catch (erro) {
    alert(erro.message);
  }
});

async function carregarRiscos() {
  const d = await api("/api/alertas");
  document.getElementById("riscos-alertas").innerHTML =
    d.alertas.map(itemAlerta).join("") || "<li>Nenhum risco identificado.</li>";
  document.querySelector("#tabela-melhorias tbody").innerHTML = d.melhorias.map((m, i) => `
    <tr><td>${i + 1}</td><td><b>${esc(m.codigo)}</b> ${esc(m.indicador)}</td><td>${selo(m.status)}</td>
      <td class="num">${fmtPct(m.progresso)}</td><td class="num">${fmtPct(m.progressoPlanejado)}</td>
      <td class="num">+${fmtNum(m.ganhoIndice, 2)}</td><td>${esc(m.acao)}</td></tr>`).join("");
}

function frase(total, c, porNivel) {
  const n = (q, um, varios) => `${q} ${q === 1 ? um : varios}`;
  const partes = [
    n(c.ATINGIDA, "atingida", "atingidas"), n(c.NO_CAMINHO, "no caminho", "no caminho"),
    n(c.ATENCAO, "em atenção", "em atenção"), n(c.EM_RISCO, "em risco", "em risco"),
    n(c.CRITICA, "em situação crítica", "em situação crítica"),
  ];
  return `Das ${total} metas públicas: ${partes.slice(0, -1).join(", ")} e ${partes[partes.length - 1]}. ` +
    `Riscos identificados: ${n(porNivel("CRITICO"), "crítico", "críticos")}, ${n(porNivel("ALTO"), "alto", "altos")} e ${n(porNivel("MEDIO"), "médio", "médios")}.`;
}

async function carregarRelatorio() {
  const d = await api("/api/relatorio");
  const c = d.contagemStatus;
  const porNivel = n => d.alertas.filter(a => a.nivel === n).length;
  document.getElementById("relatorio-conteudo").innerHTML = `
    <p class="descricao">${esc(d.info.empresa)}. Relatório gerado em ${fmtDataHora(d.geradoEm)} a partir dos dados
      registrados no MetaESG. ${d.integridade.integra ? "A cadeia de integridade das medições foi verificada sem divergências."
      : "<b>Atenção: a verificação de integridade encontrou divergências.</b>"}</p>
    <div class="resumo-relatorio">
      <div><span class="dica">Índice ESG geral</span><b>${fmtNum(d.indice.geral, 1)}</b>${esc(d.indice.classificacao)}</div>
      ${["AMBIENTAL", "SOCIAL", "GOVERNANCA"].map(p => `<div><span class="dica">${NOME_PILAR[p]}</span>
        <b>${fmtNum(d.indice.porPilar[p], 1)}</b>índice do pilar</div>`).join("")}
    </div>
    <p>${frase(d.metas.length, c, porNivel)}</p>
    <h3>Metas e desempenho</h3>
    <div class="tabela-rolagem"><table class="tabela">
      <thead><tr><th>Código</th><th>Meta</th><th>Compromisso relacionado</th><th class="num">Atual</th>
        <th class="num">Alvo</th><th class="num">Progresso</th><th>Situação</th></tr></thead>
      <tbody>${d.metas.map(r => `<tr><td>${esc(r.indicador.codigo)}</td><td>${esc(r.meta.descricao)}</td>
        <td>${esc(r.meta.alinhamento)}</td>
        <td class="num">${fmtNum(r.valorAtual)} ${esc(r.indicador.unidade)}</td>
        <td class="num">${fmtNum(r.meta.valorAlvo)} (${fmtMes(r.meta.prazo)})</td>
        <td class="num">${fmtPct(r.progresso)}</td><td>${selo(r.status)}</td></tr>`).join("")}</tbody>
    </table></div>
    <p class="nota">Metodologia: o progresso mede a fração do caminho entre o valor de base (dez/2024) e o alvo já
      percorrida; a situação considera a trajetória planejada e a projeção por regressão linear dos últimos 12 meses.
      ${d.info.dadosFicticios ? "Os valores deste relatório são fictícios e foram gerados para demonstração." : ""}</p>`;
}

function prepararSvg(id, margem) {
  const caixa = document.getElementById(id);
  caixa.innerHTML = "";
  const largura = caixa.clientWidth;
  const altura = caixa.clientHeight;
  const svg = d3.select(caixa).append("svg").attr("width", largura).attr("height", altura);
  const g = svg.append("g").attr("transform", `translate(${margem.e},${margem.t})`);

  return { svg, g, w: Math.max(10, largura - margem.e - margem.d), h: Math.max(10, altura - margem.t - margem.b) };
}

function desenharHistorico(dados) {
  if (!dados.length) return;
  const series = [
    { chave: "geral", nome: "Índice geral", cor: "var(--indice)", largura: 2.5 },
    ...["AMBIENTAL", "SOCIAL", "GOVERNANCA"].map(p => ({ chave: p, nome: NOME_PILAR[p], cor: COR_PILAR[p], largura: 2 })),
  ];
  document.getElementById("legenda-historico").innerHTML = series.map(s =>
    `<span><i class="amostra" style="background:${s.cor};height:${s.largura}px"></i>${s.nome}</span>`).join("");

  const { g, w, h } = prepararSvg("grafico-historico", { t: 10, d: 92, b: 26, e: 32 });
  const x = d3.scaleTime().domain(d3.extent(dados, d => paraData(d.periodo))).range([0, w]);
  const y = d3.scaleLinear().domain([0, 100]).range([h, 0]);

  g.append("g").attr("class", "grade-linha").call(d3.axisLeft(y).ticks(5).tickSize(-w).tickFormat(""));
  g.append("g").attr("class", "eixo").call(d3.axisLeft(y).ticks(5).tickSize(0).tickPadding(8));
  g.append("g").attr("class", "eixo").attr("transform", `translate(0,${h})`)
    .call(d3.axisBottom(x).ticks(d3.timeMonth.every(2)).tickSize(0).tickPadding(8)
      .tickFormat(d => `${MESES[d.getMonth()]}/${String(d.getFullYear()).slice(2)}`));

  const linha = chave => d3.line().x(d => x(paraData(d.periodo))).y(d => y(d[chave])).curve(d3.curveMonotoneX);
  const ultimo = dados[dados.length - 1];

  const posRotulos = series.map(s => ({ s, y: y(ultimo[s.chave]) })).sort((a, b) => a.y - b.y);
  for (let i = 1; i < posRotulos.length; i++) {
    posRotulos[i].y = Math.max(posRotulos[i].y, posRotulos[i - 1].y + 14);
  }
  for (const s of series) {
    g.append("path").datum(dados).attr("fill", "none").attr("stroke", s.cor)
      .attr("stroke-width", s.largura).attr("d", linha(s.chave));
  }
  for (const { s, y: py } of posRotulos) {
    g.append("text").attr("class", "rotulo-direto").attr("x", w + 8).attr("y", py + 4)
      .text(`${s.nome} ${fmtNum(ultimo[s.chave], 0)}`);
  }

  const cruz = g.append("line").attr("y1", 0).attr("y2", h).attr("stroke", "#9a9992")
    .attr("stroke-dasharray", "3 3").style("opacity", 0);
  const pontos = g.append("g");
  g.append("rect").attr("width", w).attr("height", h).attr("fill", "transparent")
    .on("mousemove", evento => {
      const [mx] = d3.pointer(evento);
      const data = x.invert(mx);
      const d = dados.reduce((a, b) => Math.abs(paraData(b.periodo) - data) < Math.abs(paraData(a.periodo) - data) ? b : a);
      const px = x(paraData(d.periodo));
      cruz.attr("x1", px).attr("x2", px).style("opacity", 1);
      pontos.selectAll("circle").data(series).join("circle").attr("r", 4).attr("cx", px)
        .attr("cy", s => y(d[s.chave])).attr("fill", s => s.cor).attr("stroke", "#fff").attr("stroke-width", 2);
      mostrarDica(evento, `<b>${fmtMes(d.periodo)}</b><br>` +
        series.map(s => `${s.nome}: <b>${fmtNum(d[s.chave], 1)}</b>`).join("<br>"));
    })
    .on("mouseleave", () => { cruz.style("opacity", 0); pontos.selectAll("*").remove(); esconderDica(); });
}

function progressoBruto(meta, valor) {
  if (meta.tipo === "LIMITE") {
    return valor <= meta.valorAlvo ? 100 : 100 - (valor - meta.valorAlvo) / meta.valorAlvo * 100;
  }
  return (valor - meta.valorBase) / (meta.valorAlvo - meta.valorBase) * 100;
}

function desenharTrilhas(resultados) {
  const ordemPilar = ["AMBIENTAL", "SOCIAL", "GOVERNANCA"];
  const linhas = [];
  for (const pilar of ordemPilar) {
    const doPilar = resultados.filter(r => r.indicador.pilar === pilar)
      .sort((a, b) => a.indicador.codigo.localeCompare(b.indicador.codigo));
    if (doPilar.length) linhas.push({ grupo: pilar }, ...doPilar);
  }
  const ALT_LINHA = 46, ALT_GRUPO = 34;
  const altura = linhas.reduce((s, l) => s + (l.grupo ? ALT_GRUPO : ALT_LINHA), 0);
  const caixa = document.getElementById("trilhas");
  caixa.innerHTML = "";
  const largura = caixa.clientWidth;
  const col = { nome: 0, trilho: Math.min(300, largura * 0.3), situacao: largura - 128 };
  const x = d3.scaleLinear().domain([-25, 125]).range([col.trilho + 30, col.situacao - 40]).clamp(true);
  const svg = d3.select(caixa).append("svg").attr("width", largura).attr("height", altura)
    .attr("role", "img").attr("aria-label", "Progresso de cada meta entre a linha de base e o alvo");

  let y = 0;
  for (const l of linhas) {
    if (l.grupo) {
      svg.append("rect").attr("x", 0).attr("y", y + 12).attr("width", 10).attr("height", 10).attr("rx", 2)
        .attr("fill", COR_PILAR[l.grupo]);
      svg.append("text").attr("class", "grupo-pilar").attr("x", 16).attr("y", y + 22).text(NOME_PILAR[l.grupo]);
      y += ALT_GRUPO;
      continue;
    }
    const r = l, m = r.meta, cor = COR_PILAR[r.indicador.pilar];
    const g = svg.append("g").attr("class", "linha-meta").attr("transform", `translate(0,${y})`)
      .attr("tabindex", 0).attr("role", "link")
      .attr("aria-label", `${r.indicador.codigo} ${r.indicador.nome}: ${fmtPct(r.progresso)} do caminho, ${ROTULO[r.status]}`);
    g.append("rect").attr("class", "fundo-linha").attr("x", -6).attr("y", 2).attr("width", largura + 12)
      .attr("height", ALT_LINHA - 4).attr("rx", 3).attr("fill", "transparent");
    g.append("text").attr("class", "codigo").attr("x", 0).attr("y", 20).text(r.indicador.codigo);
    g.append("text").attr("class", "nome").attr("x", 0).attr("y", 37).text(encurtar(r.indicador.nome, 38));

    const meio = 23;

    g.append("line").attr("x1", x(0)).attr("x2", x(100)).attr("y1", meio).attr("y2", meio)
      .attr("stroke", "var(--trilho)").attr("stroke-width", 6).attr("stroke-linecap", "round");
    g.append("line").attr("x1", x(0)).attr("x2", x(Math.max(0, Math.min(100, r.progresso))))
      .attr("y1", meio).attr("y2", meio).attr("stroke", cor).attr("stroke-width", 6).attr("stroke-linecap", "round");
    g.append("text").attr("class", "extremo").attr("x", x(0)).attr("y", meio + 19).attr("text-anchor", "middle")
      .text(fmtNum(m.valorBase));
    g.append("text").attr("class", "extremo").attr("x", x(100)).attr("y", meio + 19).attr("text-anchor", "middle")
      .text(`${m.tipo === "LIMITE" ? "até " : ""}${fmtNum(m.valorAlvo)}${r.indicador.unidade === "%" ? "%" : " " + r.indicador.unidade}`);

    if (r.status !== "SEM_DADOS") {
      const pAtual = progressoBruto(m, r.valorAtual);
      const pProj = progressoBruto(m, r.projecaoNoPrazo);
      g.append("line").attr("x1", x(pAtual)).attr("x2", x(pProj)).attr("y1", meio).attr("y2", meio)
        .attr("stroke", "var(--grafite)").attr("stroke-width", 1.5).attr("stroke-dasharray", "2 3");
      g.append("circle").attr("cx", x(pProj)).attr("cy", meio).attr("r", 5.5)
        .attr("fill", "var(--folha)").attr("stroke", "var(--grafite)").attr("stroke-width", 2);

      if (m.tipo !== "LIMITE") {
        g.append("line").attr("x1", x(r.progressoPlanejado)).attr("x2", x(r.progressoPlanejado))
          .attr("y1", meio - 10).attr("y2", meio + 10).attr("stroke", "var(--grafite)").attr("stroke-width", 2.5);
      }
      if (pAtual < 0) {
        g.append("text").attr("class", "extremo").attr("x", x(pAtual)).attr("y", meio - 11)
          .attr("text-anchor", "middle").text("pior que a base");
      }
      g.append("circle").attr("cx", x(pAtual)).attr("cy", meio).attr("r", 6.5)
        .attr("fill", "var(--grafite)").attr("stroke", "var(--nevoa)").attr("stroke-width", 2);
    }

    const sit = g.append("g").attr("transform", `translate(${col.situacao},${meio})`);
    sit.append("circle").attr("r", 8).attr("cx", 8).attr("fill", corSituacao(r.status));
    sit.append("text").attr("x", 8).attr("y", 3.5).attr("text-anchor", "middle").attr("font-size", 10)
      .attr("fill", r.status === "ATENCAO" ? "#3d2c00" : "#fff").text(ICONE[r.status]);
    sit.append("text").attr("class", "situacao").attr("x", 22).attr("y", 4.5).text(ROTULO[r.status]);

    const abrir = () => abrirIndicador(r.indicador.id);
    g.on("click", abrir).on("keydown", e => { if (e.key === "Enter") abrir(); })
      .on("mousemove", e => mostrarDica(e,
        `<b>${esc(r.indicador.codigo)} ${esc(r.indicador.nome)}</b><br>${esc(m.descricao)}<br>` +
        `Atual: <b>${fmtNum(r.valorAtual)} ${esc(r.indicador.unidade)}</b>, ${fmtPct(r.progresso)} do caminho<br>` +
        (m.tipo === "LIMITE" ? "" : `Planejado para hoje: ${fmtPct(r.progressoPlanejado)}<br>`) +
        `No prazo (${fmtMes(m.prazo)}), no ritmo atual: ${fmtNum(r.projecaoNoPrazo)}`))
      .on("mouseleave", esconderDica);
    y += ALT_LINHA;
  }
}

function corSituacao(s) {
  return { ATINGIDA: "var(--st-bom)", NO_CAMINHO: "var(--st-bom)", ATENCAO: "var(--st-atencao)",
    EM_RISCO: "var(--st-risco)", CRITICA: "var(--st-critico)" }[s] || "var(--st-neutro)";
}
function encurtar(t, n) { return t.length > n ? t.slice(0, n - 1) + "…" : t; }
function abrirIndicador(id) {
  location.hash = "#indicadores";
  setTimeout(() => {
    const sel = document.getElementById("sel-indicador");
    if (sel.options.length) { sel.value = id; mostrarIndicador(id); }
  }, 80);
}

function desenharSerie(d) {
  const ind = d.indicador;
  const cor = COR_PILAR[ind.pilar];
  const pontos = d.pontos.map(p => ({ ...p, data: paraData(p.periodo) }));
  const meta = d.metas[0];
  const traj = meta ? meta.trajetoria.map(p => ({ ...p, data: paraData(p.periodo) })) : [];
  const tend = meta ? meta.tendencia.map(p => ({ ...p, data: paraData(p.periodo) })) : [];
  const limite = meta && meta.resultado.meta.tipo === "LIMITE";

  document.getElementById("legenda-serie").innerHTML =
    `<span><i class="amostra" style="background:${cor}"></i>Realizado (${esc(ind.unidade)})</span>` +
    (meta ? `<span><i class="amostra amostra-tracejada"></i>${limite ? "Limite máximo" : "Trajetória planejada até a meta"}</span>
             <span><i class="amostra amostra-pontilhada"></i>Tendência projetada (regressão linear)</span>` : "") +
    (pontos.some(p => p.parcial) ? `<span><svg width="12" height="12"><circle cx="6" cy="6" r="4" fill="#fff" stroke="${cor}" stroke-width="2"/></svg>Mês em andamento (parcial)</span>` : "");

  const { g, w, h } = prepararSvg("grafico-serie", { t: 12, d: 24, b: 26, e: 56 });
  const todas = [...pontos, ...traj, ...tend];
  const x = d3.scaleTime().domain(d3.extent(todas, p => p.data)).range([0, w]);
  const ymax = d3.max(todas, p => p.valor) * 1.08;
  const y = d3.scaleLinear().domain([0, ind.unidade === "%" ? Math.min(100, Math.max(ymax, 10)) : ymax]).nice().range([h, 0]);

  g.append("g").attr("class", "grade-linha").call(d3.axisLeft(y).ticks(6).tickSize(-w).tickFormat(""));
  g.append("g").attr("class", "eixo").call(d3.axisLeft(y).ticks(6).tickSize(0).tickPadding(8).tickFormat(v => v.toLocaleString("pt-BR")));
  g.append("g").attr("class", "eixo").attr("transform", `translate(0,${h})`)
    .call(d3.axisBottom(x).ticks(8).tickSize(0).tickPadding(8)
      .tickFormat(dt => `${MESES[dt.getMonth()]}/${String(dt.getFullYear()).slice(2)}`));

  const linha = d3.line().x(p => x(p.data)).y(p => y(p.valor));
  if (traj.length) {
    const dadosTraj = limite ? [{ data: x.domain()[0], valor: traj[1].valor }, { data: x.domain()[1], valor: traj[1].valor }] : traj;
    g.append("path").datum(dadosTraj).attr("fill", "none").attr("stroke", "#52514e")
      .attr("stroke-width", 2).attr("stroke-dasharray", "7 5").attr("d", linha);
    const alvo = traj[1];
    g.append("text").attr("class", "rotulo-direto").attr("text-anchor", "end")
      .attr("x", x(limite ? x.domain()[1] : alvo.data)).attr("y", y(alvo.valor) - 8)
      .text(`${limite ? "Limite" : "Meta"}: ${fmtNum(alvo.valor)}`);
  }
  if (tend.length) {
    g.append("path").datum(tend).attr("fill", "none").attr("stroke", cor).attr("stroke-width", 2)
      .attr("stroke-dasharray", "2 4").attr("d", linha);
  }
  const fechados = pontos.filter(p => !p.parcial);
  g.append("path").datum(fechados).attr("fill", "none").attr("stroke", cor).attr("stroke-width", 2).attr("d", linha);
  g.selectAll(".pt").data(pontos).join("circle")
    .attr("cx", p => x(p.data)).attr("cy", p => y(p.valor)).attr("r", p => p.parcial ? 4.5 : 2.5)
    .attr("fill", p => p.parcial ? "#fff" : cor).attr("stroke", p => p.parcial ? cor : "none").attr("stroke-width", 2);

  const cruz = g.append("line").attr("y1", 0).attr("y2", h).attr("stroke", "#9a9992")
    .attr("stroke-dasharray", "3 3").style("opacity", 0);
  const marca = g.append("circle").attr("r", 5).attr("fill", cor).attr("stroke", "#fff").attr("stroke-width", 2).style("opacity", 0);
  g.append("rect").attr("width", w).attr("height", h).attr("fill", "transparent")
    .on("mousemove", evento => {
      if (!pontos.length) return;
      const dt = x.invert(d3.pointer(evento)[0]);
      const p = pontos.reduce((a, b) => Math.abs(b.data - dt) < Math.abs(a.data - dt) ? b : a);
      cruz.attr("x1", x(p.data)).attr("x2", x(p.data)).style("opacity", 1);
      marca.attr("cx", x(p.data)).attr("cy", y(p.valor)).style("opacity", 1);
      mostrarDica(evento, `<b>${fmtMes(p.periodo)}</b>${p.parcial ? " (parcial)" : ""}<br>` +
        `${esc(ind.nome)}: <b>${fmtNum(p.valor)} ${esc(ind.unidade)}</b>`);
    })
    .on("mouseleave", () => { cruz.style("opacity", 0); marca.style("opacity", 0); esconderDica(); });
}

window.addEventListener("hashchange", navegar);
window.addEventListener("resize", () => {
  if (paginaAtual === "painel" && ultimoPainel) { desenharHistorico(ultimoPainel.historico); desenharTrilhas(ultimoPainel.metas); }
  if (paginaAtual === "indicadores" && ultimaSerie) desenharSerie(ultimaSerie);
});
document.getElementById("btn-atualizar").addEventListener("click", () => { carregarCabecalho(); navegar(); });
carregarCabecalho();
navegar();

setInterval(() => { if (paginaAtual === "painel") { carregarCabecalho(); carregarPainel(); } }, 60000);
