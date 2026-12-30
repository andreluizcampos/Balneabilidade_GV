import { chuva } from './config.js';
import { agoraConfiavel, chuvaAcumulada, dataBr, estaVencido, hojeEmVitoria, situacaoExibida } from './regras.js';

const SITUACOES = {
  PROPRIO: { simbolo: '✓', nome: 'Próprio para banho' },
  IMPROPRIO: { simbolo: '✕', nome: 'Impróprio' },
  INTERDITADO: { simbolo: '⛔\uFE0E', nome: 'Interditado' },
  SEM_DADO: { simbolo: '?', nome: 'Sem dado atual' },
};
const BOLETIM_OFICIAL = 'https://www.vitoria.es.gov.br/balneabilidade.php';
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

const marca = (situacao, vencido) => el('span', {
  classe: `marca ${situacao}${vencido && situacao !== 'SEM_DADO' ? ' vencida' : ''}`,
  texto: SITUACOES[situacao].simbolo, ariaHidden: 'true',
});

let dados, deslocamentoDoRelogio = 0, milimetros, mapa, camada, ultimoEstado;

function nomeDaSituacao(situacao, vencido) {
  return SITUACOES[situacao].nome + (vencido && situacao !== 'SEM_DADO' ? ' (boletim vencido)' : '');
}

function mostrar() {
  const agora = new Date(Date.now() + deslocamentoDoRelogio);
  const vencido = estaVencido(dados.validoAte, hojeEmVitoria(agora));
  const choveu = typeof milimetros === 'number' && milimetros >= chuva.limiarMm;
  const estado = JSON.stringify([vencido, milimetros]);
  if (estado === ultimoEstado) return; // não fecha o balão aberto à toa
  ultimoEstado = estado;

  const avisos = [];
  if (vencido) {
    avisos.push(el('p', { classe: 'aviso perigo' },
      `Boletim vencido em ${dataBr(dados.validoAte)}. Nenhum ponto pode ser dado como próprio agora. `,
      el('a', { href: BOLETIM_OFICIAL, texto: 'Veja o boletim oficial.' })));
  }
  if (choveu) {
    avisos.push(el('p', { classe: 'aviso atencao', texto:
      `Choveu cerca de ${Math.round(milimetros)} mm nas últimas ${chuva.janelaHoras} horas. `
      + 'A chuva leva esgoto e sujeira para o mar: a água pode estar pior do que o boletim diz.' }));
  } else if (milimetros === null) {
    avisos.push(el('p', { classe: 'aviso', texto: 'Não consegui consultar a chuva recente. Se choveu forte, evite o mar.' }));
  }
  $('avisos').replaceChildren(...avisos);

  $('boletim').replaceChildren(
    `Água coletada em ${dataBr(dados.coletadoEm)}. Boletim válido até ${dataBr(dados.validoAte)}. Fonte: `,
    el('a', { href: dados.fonte.url, texto: dados.fonte.nome }), '.');

  $('legenda').replaceChildren(...Object.keys(SITUACOES).map((s) => el('li', {}, marca(s, false), SITUACOES[s].nome)));

  camada?.clearLayers();
  $('lista').replaceChildren(...dados.pontos.map((p) => {
    const situacao = situacaoExibida(p, vencido);
    let marcador;
    if (mapa && typeof p.latitude === 'number' && typeof p.longitude === 'number') {
      marcador = L.marker([p.latitude, p.longitude], {
        icon: L.divIcon({ className: '', html: marca(situacao, vencido), iconSize: [28, 28] }),
        // Onde os pontos se sobrepõem, o alerta fica por cima do verde.
        zIndexOffset: { INTERDITADO: 3000, IMPROPRIO: 3000, SEM_DADO: 1500 }[situacao] ?? 0,
        alt: `Ponto ${p.codigo}, ${p.praia}: ${nomeDaSituacao(situacao, vencido)}`,
      }).bindPopup(el('div', { classe: 'popup' },
        el('strong', { texto: nomeDaSituacao(situacao, vencido) }),
        el('p', { texto: `${p.praia}, ${p.bairro} (ponto ${p.codigo})` }),
        el('p', { texto: p.descricao }),
        ...(choveu ? [el('p', { texto: '⚠ Choveu nos últimos dias: a água pode estar pior.' })] : []),
        el('p', {}, `Coleta: ${dataBr(dados.coletadoEm)}. Válido até ${dataBr(dados.validoAte)}. Fonte: `,
          el('a', { href: dados.fonte.url, texto: dados.fonte.nome }), '.'))).addTo(camada);
    }
    return el('li', {}, el('button', {
      type: 'button',
      onclick: () => {
        if (!marcador) return;
        $('mapa').scrollIntoView({ block: 'center' });
        mapa.setView(marcador.getLatLng(), 16);
        marcador.openPopup();
      },
    }, marca(situacao, vencido), el('span', {},
      el('strong', { texto: nomeDaSituacao(situacao, vencido) }),
      el('small', { texto: `${p.praia}, ${p.bairro} · ${p.codigo}` }),
      el('small', { texto: p.descricao }))));
  }));
}

function criarMapa() {
  const comPosicao = dados.pontos.filter((p) => typeof p.latitude === 'number');
  mapa = L.map('mapa').fitBounds(comPosicao.map((p) => [p.latitude, p.longitude]), { padding: [24, 24] });
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(mapa);
  camada = L.layerGroup().addTo(mapa);
}

async function carregarChuva() {
  try {
    const url = new URL('https://api.open-meteo.com/v1/forecast');
    url.search = new URLSearchParams({
      latitude: chuva.latitude, longitude: chuva.longitude, hourly: 'precipitation',
      past_hours: chuva.janelaHoras, forecast_hours: 0, timezone: 'America/Sao_Paulo',
    });
    const r = await fetch(url, { signal: AbortSignal.timeout(10000) });
    if (!r.ok) throw new Error(`HTTP ${r.status}`);
    const { hourly } = await r.json();
    milimetros = chuvaAcumulada(hourly?.time, hourly?.precipitation, dados.coletadoEm);
  } catch {
    milimetros = null;
  }
  mostrar();
}

try {
  const r = await fetch('dados.json', { cache: 'no-store' });
  if (!r.ok) throw new Error(`HTTP ${r.status}`);
  dados = await r.json();
  deslocamentoDoRelogio = agoraConfiavel(Date.now(), r.headers.get('Date')).getTime() - Date.now();
  if (!dados.pontos?.length) throw new Error('sem pontos');
  try { criarMapa(); } catch (e) { mapa = undefined; console.error(e); } // a lista funciona sem o mapa
  mostrar();
  carregarChuva();
  // Página esquecida aberta também precisa perceber que o boletim venceu.
  setInterval(mostrar, 60000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) mostrar(); });
} catch (e) {
  console.error(e);
  $('avisos').replaceChildren(el('p', { classe: 'aviso perigo' },
    'Não consegui carregar os dados. Não use esta página para decidir. ',
    el('a', { href: BOLETIM_OFICIAL, texto: 'Veja o boletim oficial.' })));
}
