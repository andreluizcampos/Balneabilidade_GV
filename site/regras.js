// Regras da tela, sem acesso à página, para poderem ser testadas com "node --test".

/** Data de hoje em Vitória, no formato AAAA-MM-DD. */
export function hojeEmVitoria(agora) {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Sao_Paulo', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(agora);
}

/** Relógio atrasado no aparelho não pode "desvencer" o boletim: vale o mais adiantado dos dois. */
export function agoraConfiavel(relogioDoAparelho, dataDoServidor) {
  const servidor = Date.parse(dataDoServidor ?? '');
  return new Date(Number.isNaN(servidor) ? relogioDoAparelho : Math.max(relogioDoAparelho, servidor));
}

const DATA = /^\d{4}-\d{2}-\d{2}$/;

/** Sem validade legível, trata como vencido. */
export function estaVencido(validoAte, hoje) {
  return !DATA.test(validoAte ?? '') || hoje > validoAte;
}

const CONHECIDAS = ['PROPRIO', 'IMPROPRIO', 'INTERDITADO'];

/** Escolhe entre as duas situações calculadas pelo Java; qualquer surpresa vira SEM_DADO. */
export function situacaoExibida(ponto, vencido) {
  const s = vencido ? ponto.vencido : ponto.emDia;
  return CONHECIDAS.includes(s) && !(vencido && s === 'PROPRIO') ? s : 'SEM_DADO';
}

/** Quantos pontos há em cada situação exibida: ['PROPRIO', 'PROPRIO', 'IMPROPRIO'] -> { PROPRIO: 2, IMPROPRIO: 1, ... }. */
export function contarSituacoes(situacoes) {
  const total = { INTERDITADO: 0, IMPROPRIO: 0, SEM_DADO: 0, PROPRIO: 0 };
  for (const s of situacoes) total[s in total ? s : 'SEM_DADO']++;
  return total;
}

/** Sem acento e em minúsculas, para "itapua" achar "Itapuã". */
const simplificar = (texto) => String(texto ?? '').normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

const GRAVIDADE = ['INTERDITADO', 'IMPROPRIO', 'SEM_DADO', 'PROPRIO'];

/**
 * Escolhe e ordena os pontos da lista e do mapa, sem alterar a lista recebida.
 * itens: [{ p: ponto, situacao: a exibida }]; situacao: '' para todas;
 * busca: palavras que precisam aparecer, todas, no nome da praia ou no bairro;
 * ordem: 'alerta' põe interditado e impróprio na frente; qualquer outra mantém a ordem oficial.
 */
export function filtrarEOrdenar(itens, { busca = '', situacao = '', ordem = 'numero' } = {}) {
  const palavras = simplificar(busca).split(/\s+/).filter(Boolean);
  const escolhidos = itens.filter((i) => {
    const alvo = simplificar(`${i.p.praia} ${i.p.bairro}`);
    return (!situacao || i.situacao === situacao) && palavras.every((palavra) => alvo.includes(palavra));
  });
  if (ordem === 'alerta') escolhidos.sort((a, b) => GRAVIDADE.indexOf(a.situacao) - GRAVIDADE.indexOf(b.situacao));
  return escolhidos;
}

/** Linhas da placa do topo: [{ situacao, n, texto }]. "Sem dado" só aparece quando existe, sempre à parte dos próprios. */
export function linhasDoResumo(total) {
  const linha = (situacao, um, varios) => ({ situacao, n: total[situacao], texto: total[situacao] === 1 ? um : varios });
  return [
    linha('PROPRIO', 'ponto próprio', 'pontos próprios'),
    linha('IMPROPRIO', 'impróprio', 'impróprios'),
    linha('INTERDITADO', 'interditado', 'interditados'),
    ...(total.SEM_DADO ? [linha('SEM_DADO', 'sem dado atual', 'sem dado atual')] : []),
  ];
}

/**
 * Soma a chuva das últimas horas, sem contar o que caiu antes do dia da coleta da água.
 * horas: ["2026-12-30T18:00", ...] em horário de Vitória; mm: mesma ordem.
 * Devolve null se faltar dado, para não afirmar que não choveu.
 */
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

/**
 * Resume a chuva de uma cidade. leitura: undefined enquanto a consulta não voltou; null se falhou;
 * senão { mm: chuva somada, desdeAColeta: a consulta alcança o dia da coleta? }.
 * Só há 'SEM_CHUVA_FORTE' com medida de verdade: falha nunca vira notícia boa.
 */
export function estadoDaChuva(leitura, limiarMm) {
  if (leitura === undefined) return 'CONSULTANDO';
  if (typeof leitura?.mm !== 'number') return 'SEM_DADO';
  return leitura.mm >= limiarMm ? 'RISCO' : 'SEM_CHUVA_FORTE';
}

/** A consulta começa antes (ou no início) do dia da coleta? Se não, só dá para falar da janela consultada. */
export function alcancaAColeta(horas, coletadoEm) {
  return DATA.test(coletadoEm ?? '') && horas?.[0] <= `${coletadoEm}T00:00`;
}

export function dataBr(iso) {
  return DATA.test(iso ?? '') ? iso.split('-').reverse().join('/') : 'não informada';
}
