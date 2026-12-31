import test from 'node:test';
import assert from 'node:assert/strict';
import { agoraConfiavel, alcancaAColeta, chuvaAcumulada, contarSituacoes, dataBr, estadoDaChuva, estaVencido, filtrarEOrdenar, hojeEmVitoria, linhasDoResumo, situacaoExibida } from './regras.js';

test('o dia vira à meia-noite de Vitória, não de Londres', () => {
  assert.equal(hojeEmVitoria(new Date('2027-01-07T02:59:59Z')), '2027-01-06');
  assert.equal(hojeEmVitoria(new Date('2027-01-07T03:00:00Z')), '2027-01-07');
});

test('no último dia ainda vale; no seguinte venceu; sem data conta como vencido', () => {
  assert.equal(estaVencido('2027-01-06', '2027-01-06'), false);
  assert.equal(estaVencido('2027-01-06', '2027-01-07'), true);
  for (const ruim of [undefined, null, '', '06/01/2027']) assert.equal(estaVencido(ruim, '2027-01-01'), true);
});

test('relógio atrasado no aparelho não desvence o boletim', () => {
  const aparelho = Date.parse('2026-12-31T12:00:00Z');
  assert.equal(agoraConfiavel(aparelho, 'Fri, 08 Jan 2027 12:00:00 GMT').toISOString(), '2027-01-08T12:00:00.000Z');
  assert.equal(agoraConfiavel(aparelho, null).getTime(), aparelho);
});

test('vencido nunca aparece como próprio, nem se o dado vier errado', () => {
  assert.equal(situacaoExibida({ emDia: 'PROPRIO', vencido: 'SEM_DADO' }, false), 'PROPRIO');
  assert.equal(situacaoExibida({ emDia: 'PROPRIO', vencido: 'SEM_DADO' }, true), 'SEM_DADO');
  assert.equal(situacaoExibida({ emDia: 'PROPRIO', vencido: 'PROPRIO' }, true), 'SEM_DADO');
  assert.equal(situacaoExibida({ emDia: 'IMPROPRIO', vencido: 'IMPROPRIO' }, true), 'IMPROPRIO');
  assert.equal(situacaoExibida({}, false), 'SEM_DADO');
});

test('chuva: ignora o que caiu antes da coleta e não chuta quando falta dado', () => {
  const horas = ['2026-12-27T23:00', '2026-12-28T00:00', '2026-12-28T01:00'];
  assert.equal(chuvaAcumulada(horas, [50, 4, 6], '2026-12-28'), 10);
  assert.equal(chuvaAcumulada(horas, [50, 4, 6], null), 60);
  assert.equal(chuvaAcumulada(horas, [50, null, 6], '2026-12-28'), null);
  assert.equal(chuvaAcumulada([], [], null), null);
  assert.equal(chuvaAcumulada(undefined, undefined, null), null);
});

test('chuva: só dá notícia boa com medida de verdade', () => {
  assert.equal(estadoDaChuva(undefined, 10), 'CONSULTANDO');
  assert.equal(estadoDaChuva(null, 10), 'SEM_DADO');
  assert.equal(estadoDaChuva({ mm: null }, 10), 'SEM_DADO');
  assert.equal(estadoDaChuva({ mm: 9.9 }, 10), 'SEM_CHUVA_FORTE');
  assert.equal(estadoDaChuva({ mm: 10 }, 10), 'RISCO');
});

test('chuva: só fala "desde a coleta" se a consulta alcança o dia da coleta', () => {
  assert.equal(alcancaAColeta(['2026-12-28T00:00'], '2026-12-28'), true);
  assert.equal(alcancaAColeta(['2026-12-28T22:00'], '2026-12-28'), false);
  assert.equal(alcancaAColeta(undefined, '2026-12-28'), false);
  assert.equal(alcancaAColeta(['2026-12-28T00:00'], null), false);
});

test('contagem: situação desconhecida conta como sem dado, nunca como própria', () => {
  assert.deepEqual(contarSituacoes(['PROPRIO', 'PROPRIO', 'INTERDITADO', 'NOVA']),
    { INTERDITADO: 1, IMPROPRIO: 0, SEM_DADO: 1, PROPRIO: 2 });
});

const ITENS = [
  { p: { codigo: '1', praia: 'Praia de Itapuã', bairro: '' }, situacao: 'PROPRIO' },
  { p: { codigo: '2', praia: 'Praia do Suá', bairro: 'Enseada do Suá' }, situacao: 'IMPROPRIO' },
  { p: { codigo: '3', praia: 'Praia de Camburi', bairro: 'Mata da Praia' }, situacao: 'PROPRIO' },
  { p: { codigo: '4', praia: 'Praia de Camburi', bairro: 'Jardim da Penha' }, situacao: 'INTERDITADO' },
];
const codigos = (opcoes) => filtrarEOrdenar(ITENS, opcoes).map((i) => i.p.codigo).join('');

test('ordem: alerta primeiro, empate mantém a ordem oficial; filtro por situação', () => {
  assert.equal(codigos(), '1234');
  assert.equal(codigos({ ordem: 'alerta' }), '4213');
  assert.equal(codigos({ situacao: 'PROPRIO' }), '13');
  assert.equal(codigos({ situacao: 'SEM_DADO' }), '');
});

test('busca: ignora acento e maiúscula, olha praia e bairro, combina com os filtros', () => {
  assert.equal(codigos({ busca: 'ITAPUA' }), '1');
  assert.equal(codigos({ busca: '  camburi  penha ' }), '4');
  assert.equal(codigos({ busca: 'camburi', situacao: 'PROPRIO' }), '3');
  assert.equal(codigos({ busca: 'copacabana' }), '');
});

test('resumo: singular, plural e sem dado à parte', () => {
  const frase = (total) => linhasDoResumo(total).map((l) => `${l.n} ${l.texto}`).join(', ');
  assert.equal(frase({ PROPRIO: 1, IMPROPRIO: 2, INTERDITADO: 0, SEM_DADO: 0 }),
    '1 ponto próprio, 2 impróprios, 0 interditados');
  assert.equal(frase({ PROPRIO: 0, IMPROPRIO: 1, INTERDITADO: 1, SEM_DADO: 20 }),
    '0 pontos próprios, 1 impróprio, 1 interditado, 20 sem dado atual');
});

test('data em formato brasileiro', () => {
  assert.equal(dataBr('2027-01-06'), '06/01/2027');
  assert.equal(dataBr(null), 'não informada');
});
