# Balneabilidade GV

Documento de contexto do projeto.

## 1. Resumo

Site que reúne, num lugar só, a situação de banho das praias de Vitória e Vila Velha, mostra quando o dado está vencido e guarda o histórico que as prefeituras não guardam.

- **Problema:** cada prefeitura publica seu próprio boletim, em formato e dia diferentes, e o histórico some a cada semana.
- **Prova de demanda:** jornais locais refazem esse agrupamento na mão toda semana.
- **Situação em 29/12/2026:** ideia definida, fonte de Vitória verificada, nenhum código escrito.

## 2. Sobre quem está construindo

- André, estudante de Ciência da Computação (4º período) e técnico em Meio Ambiente pelo IFES.
- Base: C até estruturas de dados e boa matemática. Pouca prática em construir aplicações.
- A formação em Meio Ambiente ajuda a ler os laudos e entender o critério da CONAMA.

## 3. Como o Claude deve trabalhar neste projeto

Vibecoding é plenamente permitido. Quem escolhe o modo é o André, a cada tarefa.

- **Modo aprender (padrão):** plano antes do código, dicas na primeira vez de um conceito, mudanças pequenas e explicadas.
- **Modo vibe:** o Claude implementa a tarefa inteira, testa e entrega funcionando, com um resumo curto.
- **Como trocar:** o André escreve "vibe" ou "aprender". O modo vale até ele trocar de novo.
- No modo vibe, não cobrar aprendizado nem fazer perguntas de revisão.

Nos dois modos: responder em português, curto e direto; indicar o que faz cada campo do código mostrado; avisar quando um pedido fugir do escopo; apontar erros com franqueza.

## 4. As fontes

### Vitória — verificada em 29/12/2026

- Página: `vitoria.es.gov.br/balneabilidade.php`
- **Formato: HTML em texto puro.** Dá para fazer parser sem OCR.
- 24 pontos listados, cada um com código (01A, 02, 02A...), situação, praia, bairro e descrição do local.
- Cada ponto tem link para o mapa, no formato `/mapa.php?tipo=3&geo=NNN&layer=6`. O `geo` é um identificador estável por ponto — bom candidato a chave.
- Traz a data de validade no topo, no formato "Resultados válidos até 30/12/2026".
- Situações observadas: Próprio, Impróprio e Interditado.
- Publica também os laudos laboratoriais e uma série histórica, em `sistemas.vitoria.es.gov.br/docOficial/?atalho=DocsSemmam` (ainda não explorado).
- Divulgação semanal, às quintas-feiras.

### Vila Velha — a verificar

- O site não respondeu em 29/12/2026, nem a home. Pode ser instabilidade momentânea.
- 17 pontos monitorados, entre Ponta da Fruta e o Morro do Moreno.
- Coleta às segundas, laboratório, resultado divulgado às sextas no portal.
- **Pendente:** confirmar se o boletim sai como texto ou como imagem. Isso decide se o projeto cobre as duas cidades ou só Vitória na versão 1.

### Depois

Serra (29 pontos, divulgação às quintas) e Guarapari.

### Clima

Open-Meteo, gratuita e sem chave, para chuva recente e previsão.

## 5. O diferencial

1. **Histórico.** As prefeituras publicam só o boletim da semana. Guardando desde o início, em alguns meses existe uma série que responde "esse ponto fica impróprio quantas vezes por ano?". Hoje isso não existe em lugar nenhum de fácil acesso.
2. **Alerta de dado vencido.** O boletim é velho por construção: em Vila Velha a coleta é de segunda e sai na sexta. Se choveu forte depois da coleta, o resultado não vale mais.
3. **Cruzamento com chuva.** Juntando o boletim com a chuva das últimas 24 ou 48 horas, o site dá uma resposta melhor que a oficial: "classificado como próprio, mas choveu 40 mm ontem".

## 6. Escopo da versão 1

### Entra

1. Coleta automática dos boletins, uma vez por dia
2. Normalização das cidades num modelo só
3. Histórico de cada ponto, com data de coleta e validade
4. Mapa com os pontos coloridos por situação
5. Marca visual para dado vencido
6. Aviso de chuva recente

### Não entra

- Conta de usuário
- Notificação por e-mail ou push
- Serra e Guarapari
- Estatística histórica elaborada (só guardar, por enquanto)

## 7. Modelo de dados inicial

| Entidade | Campos principais |
|---|---|
| Cidade | id, nome, dia de divulgação, url da fonte |
| Ponto | id, cidade, código oficial, nome, praia, bairro, descrição, latitude, longitude |
| Boletim | id, cidade, data de coleta, data de divulgação, válido até, url, hash do conteúdo |
| Medicao | id, boletim, ponto, situação (PROPRIO, IMPROPRIO, INTERDITADO) |
| ColetaBruta | id, boletim, html original, data da captura |

`ColetaBruta` guarda o arquivo como veio. Quando o parser quebrar ou melhorar, dá para reprocessar sem perder dado.

O hash do conteúdo serve para não gravar boletim repetido quando nada mudou.

## 8. Stack

- **Backend:** Java e Spring Boot
- **Banco:** PostgreSQL
- **Parser de HTML:** Jsoup
- **Testes:** JUnit
- **Agendamento:** tarefa agendada do próprio Spring
- **Ambiente:** Docker
- **Tela:** página simples com mapa (Leaflet e OpenStreetMap), pensada para o celular

## 9. Etapas

### Etapa 1

- Repositório e README
- Programa Java que baixa a página de Vitória e imprime os 24 pontos com a situação
- Testes do parser usando um HTML salvo em arquivo, não a internet

**Pronto quando:** roda e lista os pontos certos, com os testes passando offline.

### Etapa 2

- PostgreSQL, tabelas e migrações
- Gravar boletim e medições, sem duplicar quando nada mudou
- Tarefa agendada diária

**Pronto quando:** roda por vários dias seguidos e o banco tem um boletim por semana, não um por dia.

### Etapa 3

- Parser de Vila Velha, se o formato permitir
- Chuva da Open-Meteo e regra do aviso
- Mapa, tela e deploy

**Pronto quando:** alguém abre no celular e entende em cinco segundos se pode entrar no mar.

### Etapa 4

- Série histórica por ponto
- Serra e Guarapari
- Notificação

## 10. Cuidados

**Este é o ponto mais sério do projeto: alguém pode entrar no mar por causa deste site.**

- Todo ponto mostra a fonte, a data da coleta e a validade.
- Dado vencido aparece como vencido, nunca como próprio.
- Deixar explícito, em lugar visível, que é um agregador independente, sem vínculo com as prefeituras, e que a informação oficial é a do município.
- Em caso de dúvida ou falha de leitura, mostrar "sem dado" em vez de adivinhar.
- Não republicar o boletim como se fosse próprio: sempre com crédito e link para a origem.

## 11. Cuidados técnicos

- Bater nos sites no máximo uma vez por dia, sem paralelismo. É servidor público.
- Identificar o robô com um User-Agent honesto e um e-mail de contato.
- Guardar sempre o HTML original.
- O site de Vila Velha caiu na primeira tentativa, então a coleta precisa de retry com espera e não pode quebrar quando a fonte sai do ar.
- Nunca apagar o último dado bom por causa de uma coleta falha.

## 12. Riscos

| Risco | Resposta |
|---|---|
| Boletim de Vila Velha ser imagem | Lançar só com Vitória e avaliar depois |
| Mudança de layout quebrar o parser | HTML original guardado + alerta quando a coleta vier vazia |
| Fonte fora do ar | Retry, e mostrar o último dado com a data que ele tem |
| Dado errado levar alguém a nadar em água contaminada | Regras da seção 10, sem exceção |

## 13. Decisões em aberto

- Hospedagem
- Coordenadas dos pontos (a página de Vitória tem um mapa por ponto, falta ver se dá para extrair latitude e longitude)
- Se o arquivo de laudos de Vitória permite reconstruir o histórico passado

## 14. Próximo passo

1. Abrir o boletim de Vila Velha e responder: texto ou imagem?
2. Salvar o HTML da página de Vitória num arquivo, para usar nos testes.
3. Escrever o parser do primeiro ponto.
