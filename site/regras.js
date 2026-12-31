export function hojeEmVitoria(agora) {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Sao_Paulo', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(agora);
}

/** Relógio atrasado no aparelho não pode desvencer o boletim. */
export function agoraConfiavel(relogioDoAparelho, dataDoServidor) {
  const servidor = Date.parse(dataDoServidor ?? '');
  return new Date(Number.isNaN(servidor) ? relogioDoAparelho : Math.max(relogioDoAparelho, servidor));
}

const DATA = /^\d{4}-\d{2}-\d{2}$/;

export function estaVencido(validoAte, hoje) {
  return !DATA.test(validoAte ?? '') || hoje > validoAte;
}

const CONHECIDAS = ['PROPRIO', 'IMPROPRIO', 'INTERDITADO'];

/** Valor desconhecido vira SEM_DADO. */
export function situacaoExibida(ponto, vencido) {
  const s = vencido ? ponto.vencido : ponto.emDia;
  return CONHECIDAS.includes(s) && !(vencido && s === 'PROPRIO') ? s : 'SEM_DADO';
}

export function contarSituacoes(situacoes) {
  const total = { INTERDITADO: 0, IMPROPRIO: 0, SEM_DADO: 0, PROPRIO: 0 };
  for (const s of situacoes) total[s in total ? s : 'SEM_DADO']++;
  return total;
}

const simplificar = (texto) => String(texto ?? '').normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

const GRAVIDADE = ['INTERDITADO', 'IMPROPRIO', 'SEM_DADO', 'PROPRIO'];

export function filtrarEOrdenar(itens, { busca = '', situacao = '', ordem = 'numero' } = {}) {
  const palavras = simplificar(busca).split(/\s+/).filter(Boolean);
  const escolhidos = itens.filter((i) => {
    const alvo = simplificar(`${i.p.praia} ${i.p.bairro}`);
    return (!situacao || i.situacao === situacao) && palavras.every((palavra) => alvo.includes(palavra));
  });
  if (ordem === 'alerta') escolhidos.sort((a, b) => GRAVIDADE.indexOf(a.situacao) - GRAVIDADE.indexOf(b.situacao));
  return escolhidos;
}

export function linhasDoResumo(total) {
  const linha = (situacao, um, varios) => ({ situacao, n: total[situacao], texto: total[situacao] === 1 ? um : varios });
  return [
    linha('PROPRIO', 'ponto próprio', 'pontos próprios'),
    linha('IMPROPRIO', 'impróprio', 'impróprios'),
    linha('INTERDITADO', 'interditado', 'interditados'),
    ...(total.SEM_DADO ? [linha('SEM_DADO', 'sem dado atual', 'sem dado atual')] : []),
  ];
}

/** Ignora a chuva anterior à coleta. Devolve null se faltar dado. */
export function chuvaAcumulada(horas, mm, coletadoEm) {
  if (!Array.isArray(horas) || !Array.isArray(mm) || horas.length === 0 || horas.length !== mm.length) return null;
  let total = 0;
  for (let i = 0; i < horas.length; i++) {
    if (coletadoEm && horas[i] < coletadoEm) continue;
    if (typeof mm[i] !== 'number') return null;
    total += mm[i];
  }
  return total;
}

export function estadoDaChuva(leitura, limiarMm) {
  if (leitura === undefined) return 'CONSULTANDO';
  if (typeof leitura?.mm !== 'number') return 'SEM_DADO';
  return leitura.mm >= limiarMm ? 'RISCO' : 'SEM_CHUVA_FORTE';
}

/** A janela consultada cobre desde o dia da coleta? */
export function alcancaAColeta(horas, coletadoEm) {
  return DATA.test(coletadoEm ?? '') && horas?.[0] <= `${coletadoEm}T00:00`;
}

export function dataBr(iso) {
  return DATA.test(iso ?? '') ? iso.split('-').reverse().join('/') : 'não informada';
}
