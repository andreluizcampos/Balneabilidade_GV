import test from 'node:test';
import assert from 'node:assert/strict';
import { agoraConfiavel, chuvaAcumulada, contarSituacoes, dataBr, estaVencido, hojeEmVitoria, situacaoExibida } from './regras.js';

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

test('contagem: situação desconhecida conta como sem dado, nunca como própria', () => {
  assert.deepEqual(contarSituacoes(['PROPRIO', 'PROPRIO', 'INTERDITADO', 'NOVA']),
    { INTERDITADO: 1, IMPROPRIO: 0, SEM_DADO: 1, PROPRIO: 2 });
});

test('data em formato brasileiro', () => {
  assert.equal(dataBr('2027-01-06'), '06/01/2027');
  assert.equal(dataBr(null), 'não informada');
});
