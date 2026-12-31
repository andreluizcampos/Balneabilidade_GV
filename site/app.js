import { chuva } from './config.js';
import { agoraConfiavel, alcancaAColeta, chuvaAcumulada, contarSituacoes, dataBr, estadoDaChuva, estaVencido, filtrarEOrdenar, hojeEmVitoria, linhasDoResumo, situacaoExibida } from './regras.js';

// traco: desenho do símbolo num quadro de 24 por 24 (visto, xis, barra e interrogação).
const SITUACOES = {
  PROPRIO: { traco: 'M4 13l5 5L20 6', nome: 'Próprio para banho' },
  IMPROPRIO: { traco: 'M5 5l14 14M19 5L5 19', nome: 'Impróprio' },
  INTERDITADO: { traco: 'M3 12h18', nome: 'Interditado' },
  SEM_DADO: { traco: 'M7 8a5 5 0 1 1 7 4.6c-1.4.7-2 1.4-2 2.9M12 18v4', nome: 'Sem dado atual' },
};
// Igual ao GerarSite.FORMATO. Aumente os dois quando a estrutura do dados.json mudar.
const FORMATO = 2;
const $ = (id) => document.getElementById(id);

// Sempre textContent: nada que venha da fonte é interpretado como HTML.
function el(tag, { texto, classe, ...resto } = {}, ...filhos) {
  const e = document.createElement(tag);
  if (texto !== undefined) e.textContent = texto;
  if (classe) e.className = classe;
  Object.assign(e, resto);
  e.append(...filhos);
  return e;
}

// Símbolo em SVG: igual em todo aparelho, o que os caracteres ✓ e ⛔ não garantem.
function simbolo(situacao) {
  const NS = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(NS, 'svg'), traco = document.createElementNS(NS, 'path');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('class', 'simbolo'); // o CSS dá tamanho, cor e grossura do traço
  traco.setAttribute('d', SITUACOES[situacao].traco);
  svg.append(traco);
  return svg;
}

const classeVencida = (situacao, vencido) => (vencido && situacao !== 'SEM_DADO' ? ' vencida' : '');

// Bandeira no mastro. É decorativa para o leitor de tela: sempre há o texto da situação ao lado.
const bandeira = (situacao, vencido) => el('span', { classe: 'bandeira', ariaHidden: 'true' },
  el('span', { classe: `pano ${situacao}${classeVencida(situacao, vencido)}` }, simbolo(situacao)));

let cidades, deslocamentoDoRelogio = 0, mapa, camada, ultimoEstado;
let escolhida = 'todas';
const leituras = {}; // id da cidade -> { mm, desdeAColeta }; null se a consulta falhou; ausente enquanto carrega

function nomeDaSituacao(situacao, vencido) {
  return SITUACOES[situacao].nome + (vencido && situacao !== 'SEM_DADO' ? ' (boletim vencido)' : '');
}

// Bandeira com o nome da situação ao lado.
const selo = (situacao, vencido) => el('span', { classe: 'selo' },
  bandeira(situacao, vencido), nomeDaSituacao(situacao, vencido));

// Título do ponto, igual no card e no balão do mapa.
const tituloDoPonto = (p) => `${p.praia}, ponto ${p.codigo}`;

const link = (url, texto) => el('a', { href: url, texto });

function textoDaValidade(c) {
  return c.validadeEstimada
    ? `Os dados da prefeitura não trazem a validade; este site considera o boletim até ${dataBr(c.validoAte)}.`
    : `Boletim válido até ${dataBr(c.validoAte)}.`;
}

const visiveis = () => cidades.filter((c) => escolhida === 'todas' || c.id === escolhida);

function avisosDaCidade(c, vencido) {
  const avisos = [];
  if (vencido) {
    avisos.push(el('p', { classe: 'aviso perigo' },
      `${c.nome}: boletim ${c.validadeEstimada ? 'antigo, com prazo encerrado' : 'vencido'} em ${dataBr(c.validoAte)}. `
      + 'Nenhum ponto pode ser dado como próprio agora. ', link(c.fonte.url, 'Veja o boletim oficial.')));
  }
  if (choveuForte(c)) {
    avisos.push(el('p', { classe: 'aviso atencao', texto:
      `${c.nome}: choveu cerca de ${Math.round(leituras[c.id].mm)} mm ${periodoDaChuva(c)}. `
      + 'A chuva leva esgoto e sujeira para o mar: a água pode estar pior do que o boletim diz.' }));
  }
  return avisos;
}

const choveuForte = (c) => estadoDaChuva(leituras[c.id], chuva.limiarMm) === 'RISCO';

const periodoDaChuva = (c) => leituras[c.id].desdeAColeta ? 'desde a coleta' : `nas últimas ${chuva.janelaHoras} horas`;

// Uma linha de coleta e chuva por cidade, sempre presente. Fala só da chuva: não muda a situação de nenhum ponto.
function linhaDaChuva(c) {
  const mm = Math.round(leituras[c.id]?.mm);
  const texto = {
    CONSULTANDO: () => 'consultando a chuva recente…',
    SEM_DADO: () => 'não consegui consultar a chuva recente. Se choveu forte, evite o mar.',
    SEM_CHUVA_FORTE: () => `sem chuva forte ${periodoDaChuva(c)} (cerca de ${mm}\u00a0mm).`,
    RISCO: () => `choveu forte ${periodoDaChuva(c)} (cerca de ${mm}\u00a0mm).`,
  }[estadoDaChuva(leituras[c.id], chuva.limiarMm)]();
  return el('li', { classe: choveuForte(c) ? 'risco' : '' }, el('strong', { texto: c.nome }),
    `: água coletada em ${dataBr(c.coletadoEm)}; ${texto}`); // a data fica junto da contagem de "hoje"
}

// Texto que só o leitor de tela lê (a classe esconde da vista sem tirar da página).
const soLeitor = (texto) => el('span', { classe: 'so-leitor', texto });

// Pontos colados viram um grupo que mostra quantos há de cada situação, com o alerta primeiro:
// um grupo com ponto impróprio nunca aparece como se fosse todo próprio.
function iconeDoGrupo(grupo) {
  const opcoes = grupo.getAllChildMarkers().map((m) => m.options);
  const total = Object.entries(contarSituacoes(opcoes.map((o) => o.situacao))).filter(([, n]) => n > 0);
  return L.divIcon({
    className: '', // sem o quadrado branco padrão do Leaflet
    iconSize: [0, 0], // o tamanho vem do conteúdo; o CSS centraliza no ponto
    html: el('span', { classe: 'grupo' },
      soLeitor(`Grupo de ${opcoes.length} pontos: ${total.map(([s, n]) => `${n} ${SITUACOES[s].nome}`).join(', ')}. Ampliar.`),
      ...total.map(([s, n]) => el('span', {
        classe: s + classeVencida(s, opcoes.some((o) => o.situacao === s && o.vencido)), ariaHidden: 'true',
      }, simbolo(s), String(n)))),
  });
}

function criarMarcador(p, c, situacao, vencido) {
  if (!mapa || typeof p.latitude !== 'number' || typeof p.longitude !== 'number') return undefined;
  return L.marker([p.latitude, p.longitude], {
    icon: L.divIcon({
      className: '', iconSize: [36, 44], // área de toque: a bandeira com o mastro
      iconAnchor: [2, 44], // o pé do mastro fica no lugar exato da coleta
      popupAnchor: [16, -42], // o balão sai de cima da bandeira
      html: el('span', {}, bandeira(situacao, vencido), soLeitor(`${tituloDoPonto(p)}, ${c.nome}: ${nomeDaSituacao(situacao, vencido)}`)),
    }),
    situacao, vencido, // guardados no marcador para o ícone do grupo contar
    // Onde os pontos se sobrepõem, o alerta fica por cima do verde.
    zIndexOffset: { INTERDITADO: 3000, IMPROPRIO: 3000, SEM_DADO: 1500 }[situacao] ?? 0,
  }).bindPopup(el('div', { classe: 'popup' },
    el('strong', { texto: tituloDoPonto(p) }),
    el('p', {}, selo(situacao, vencido)),
    el('p', { texto: [p.bairro, c.nome].filter(Boolean).join(', ') }),
    ...(p.descricao ? [el('p', { texto: p.descricao })] : []),
    ...(choveuForte(c) ? [el('p', { texto: '⚠ Choveu nos últimos dias: a água pode estar pior.' })] : []),
    el('p', {}, `Água coletada em ${dataBr(c.coletadoEm)}. ${textoDaValidade(c)} Fonte: `,
      link(c.fonte.url, c.fonte.nome), '.')), { maxWidth: 230 }); // cabe no mapa de um celular de 375 px
}

// Lê os campos direto da página: se o navegador lembrar a escolha ao recarregar, tela e lista concordam.
const opcoes = () => ({ busca: $('busca').value.trim(), situacao: $('situacao').value, ordem: $('ordem').value });

// Pontos da cidade já com a situação exibida; o filtro usa a mesma situação que a pessoa vê.
const itensDaCidade = (c, vencido) => filtrarEOrdenar(
  c.pontos.map((p) => ({ p, situacao: situacaoExibida(p, vencido) })), opcoes());

// marcadores: lista que recebe o marcador do ponto, para o mapa incluir todos de uma vez no fim.
function itemDaLista({ p, situacao }, c, vencido, marcadores) {
  const marcador = criarMarcador(p, c, situacao, vencido);
  if (marcador) marcadores.push(marcador);
  return el('li', {}, el('button', {
    type: 'button',
    onclick: () => {
      if (!marcador) return;
      $('mapa').scrollIntoView({ block: 'center' });
      // Abre o grupo onde o ponto estiver escondido e só então mostra o balão.
      camada.zoomToShowLayer(marcador, () => marcador.openPopup());
    },
  },
  bandeira(situacao, vencido),
  el('strong', { texto: tituloDoPonto(p) }),
  // A cor do texto repete a da bandeira.
  el('span', { classe: `situacao texto-${situacao}`, texto: nomeDaSituacao(situacao, vencido) }),
  // Vila Velha não informa bairro nem descrição: nesse caso a linha secundária não existe.
  ...(p.bairro || p.descricao ? [el('small', { texto: [p.bairro, p.descricao].filter(Boolean).join(' · ') })] : [])));
}

// Troca o texto só se mudou: repetir o mesmo texto faria o leitor de tela anunciar de novo.
function anunciar(id, texto) {
  if ($(id).textContent !== texto) $(id).textContent = texto;
}

// A placa do topo: uma bandeira por situação, com a quantidade de pontos das cidades escolhidas.
function mostrarPlaca(total) {
  const cidade = cidades.find((c) => c.id === escolhida)?.nome ?? 'todas as cidades';
  const nova = [el('h2', { texto: `Hoje: ${cidade}` }), el('ul', {}, ...linhasDoResumo(total).map((l) =>
    el('li', {}, bandeira(l.situacao, false), el('strong', { texto: String(l.n) }), ` ${l.texto}`)))];
  // Só troca se mudou, para o leitor de tela não repetir.
  if ($('resumo').textContent !== nova.map((e) => e.textContent).join('')) $('resumo').replaceChildren(...nova);
}

function mostrar() {
  const hoje = hojeEmVitoria(new Date(Date.now() + deslocamentoDoRelogio));
  const estado = JSON.stringify([hoje, leituras, escolhida, opcoes()]);
  if (estado === ultimoEstado) return; // não fecha o balão aberto à toa
  ultimoEstado = estado;

  camada?.clearLayers();
  const avisos = [], marcadores = [];
  let mostrados = 0;
  const comResultado = [], semResultado = []; // quem tem resultado vem antes, para a busca não começar vazia
  visiveis().forEach((c) => {
    const vencido = estaVencido(c.validoAte, hoje);
    const itens = itensDaCidade(c, vencido);
    mostrados += itens.length;
    avisos.push(...avisosDaCidade(c, vencido));
    (itens.length ? comResultado : semResultado).push(el('section', {},
      el('h2', { texto: c.nome }),
      el('p', { classe: 'boletim' }, `Água coletada em ${dataBr(c.coletadoEm)}. ${textoDaValidade(c)} Fonte: `,
        link(c.fonte.url, c.fonte.nome), '.'),
      // Fonte e datas da cidade ficam mesmo sem resultado.
      itens.length
        ? el('ul', { classe: 'lista' }, ...itens.map((i) => itemDaLista(i, c, vencido, marcadores)))
        : el('p', { texto: 'Nenhum ponto com essa busca ou filtro.' })));
  });
  camada?.addLayers(marcadores);
  const total = visiveis().reduce((soma, c) => soma + c.pontos.length, 0);
  anunciar('contagem', mostrados === total ? '' : `Mostrando ${mostrados} de ${total} pontos.`);
  // Conta a situação exibida (já com o vencimento aplicado) de todos os pontos das cidades escolhidas.
  mostrarPlaca(contarSituacoes(visiveis()
    .flatMap((c) => c.pontos.map((p) => situacaoExibida(p, estaVencido(c.validoAte, hoje))))));
  if ($('avisos').textContent !== avisos.map((a) => a.textContent).join('')) $('avisos').replaceChildren(...avisos);
  $('chuva').replaceChildren(...visiveis().map(linhaDaChuva));
  $('cidades').replaceChildren(...comResultado, ...semResultado);
}

function enquadrar() {
  // Os limites vêm dos marcadores no mapa, que já respeitam cidade e filtros.
  const limites = camada?.getBounds();
  // maxZoom: um ponto só não vai ao zoom máximo. animate: o Leaflet ignora pedidos feitos durante outra animação.
  if (limites?.isValid()) mapa.fitBounds(limites, { padding: [24, 24], maxZoom: 16, animate: false });
}

function criarFiltro() {
  const opcoes = [['todas', 'Todas'], ...cidades.map((c) => [c.id, c.nome])];
  $('filtro').replaceChildren(...opcoes.map(([id, nome]) => el('button', {
    type: 'button', texto: nome, ariaPressed: String(id === escolhida),
    onclick: (e) => {
      escolhida = id;
      for (const b of $('filtro').children) b.ariaPressed = String(b === e.currentTarget);
      mostrar();
      enquadrar();
    },
  })));
}

function ligarControles() {
  for (const id of ['busca', 'situacao', 'ordem']) $(id).addEventListener('input', () => { mostrar(); enquadrar(); });
  $('controles').hidden = false;
}

function criarMapa() {
  // Quem pediu menos movimento no aparelho não recebe animação de zoom nem de transição.
  const animar = !matchMedia('(prefers-reduced-motion: reduce)').matches;
  mapa = L.map('mapa', { zoomAnimation: animar, fadeAnimation: animar, markerZoomAnimation: animar }).setView([-20.38, -40.31], 11);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(mapa);
  camada = L.markerClusterGroup({
    maxClusterRadius: 65, // distância em pixels para juntar pontos: cerca de meia largura do ícone do grupo
    iconCreateFunction: iconeDoGrupo, // desenho do grupo (o padrão mostraria só o total)
    animate: false, // trocar o filtro no meio da animação deixava marcador solto no mapa
    showCoverageOnHover: false, // não desenha a área do grupo ao passar o mouse
  }).addTo(mapa);
}

async function carregarChuva() {
  const ids = cidades.map((c) => c.id);
  try {
    const locais = ids.map((id) => chuva.locais[id]);
    const url = new URL('https://api.open-meteo.com/v1/forecast');
    url.search = new URLSearchParams({
      latitude: locais.map((l) => l.latitude).join(), longitude: locais.map((l) => l.longitude).join(),
      hourly: 'precipitation', past_hours: chuva.janelaHoras, forecast_hours: 0, timezone: 'America/Sao_Paulo',
    });
    const r = await fetch(url, { signal: AbortSignal.timeout(10000) });
    if (!r.ok) throw new Error(`HTTP ${r.status}`);
    const respostas = [await r.json()].flat(); // um local: objeto; vários: lista na mesma ordem
    cidades.forEach((c, i) => {
      const { time: horas, precipitation } = respostas[i]?.hourly ?? {};
      const mm = chuvaAcumulada(horas, precipitation, c.coletadoEm);
      leituras[c.id] = mm === null ? null : { mm, desdeAColeta: alcancaAColeta(horas, c.coletadoEm) };
    });
  } catch {
    ids.forEach((id) => { leituras[id] = null; });
  }
  mostrar();
}

try {
  const r = await fetch('dados.json', { cache: 'no-store' });
  if (!r.ok) throw new Error(`HTTP ${r.status}`);
  const dados = await r.json();
  if (dados.formato !== FORMATO && !new URLSearchParams(location.search).has('atualizar')) {
    // Página guardada pelo navegador com dados mais novos: busca a página atual, uma vez só.
    location.replace(`?atualizar=${Date.now()}`);
    await new Promise(() => {}); // espera a troca de página
  }
  if (dados.formato !== FORMATO) throw new Error(`formato ${dados.formato}, esperava ${FORMATO}`);
  ({ cidades } = dados);
  deslocamentoDoRelogio = agoraConfiavel(Date.now(), r.headers.get('Date')).getTime() - Date.now();
  if (!cidades?.length || cidades.some((c) => !c.pontos?.length)) throw new Error('sem pontos');
  criarFiltro();
  ligarControles();
  try { criarMapa(); } catch (e) { mapa = undefined; console.error(e); } // a lista funciona sem o mapa
  $('carregando').remove();
  mostrar();
  enquadrar();
  carregarChuva();
  // Página esquecida aberta também precisa perceber que o boletim venceu.
  setInterval(mostrar, 60000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) mostrar(); });
} catch (e) {
  console.error(e);
  $('carregando')?.remove();
  $('controles').hidden = true;
  $('mapa').hidden = true;
  $('avisos').replaceChildren(el('p', { classe: 'aviso perigo' },
    'Não consegui carregar os dados. Não use esta página para decidir. Veja os boletins oficiais de ',
    link('https://www.vitoria.es.gov.br/balneabilidade.php', 'Vitória'), ', ',
    link('https://novo.vilavelha.es.gov.br/dashboards/balneabilidade.aspx', 'Vila Velha'), ' e ',
    link('https://www.serra.es.gov.br/pagina/balneabilidade-das-praias', 'Serra'), '.'));
}
