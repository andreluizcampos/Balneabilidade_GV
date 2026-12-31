# CLAUDE.md — Balneabilidade GV

Diretriz do projeto para o agente. O plano de execução por módulos está em `docs/plano-de-acao.md`.

---

## 1. O que é este projeto

**Nome do projeto: Balneabilidade GV.**

Site que reúne a situação de banho das praias de Vitória e Vila Velha num lugar só, mostra quando o dado está vencido e guarda o histórico que as prefeituras não guardam.

O contexto completo (fontes, diferencial, riscos) está em `docs/contexto.md`. Leia antes de propor mudanças de escopo.

**Quem constrói:** André, estudante de Ciência da Computação no 4º período e técnico em Meio Ambiente. Sabe C e estruturas de dados, tem base matemática forte, e está aprendendo Java, Spring Boot, SQL aplicado, Docker e deploy neste projeto.

---

## 2. Modo de trabalho: MISTO

Este projeto é construído em modo misto. **O agente pode escrever código, inclusive partes grandes, quando o André pedir.** Aprender é objetivo dele, não uma regra que limita o agente.

A demanda do André define o modo de cada tarefa. Não há modo padrão implícito: na dúvida, pergunte em uma linha qual ele quer.

### Modo "vibe"

- Implemente a tarefa inteira, sem pedir ok a cada passo.
- Pergunte só quando a dúvida mudar o resultado.
- Rode os testes e corrija o que quebrar antes de entregar.
- Termine com até 5 linhas: o que mudou, como testar, o que ficou pendente.
- Não cobre aprendizado, não faça perguntas de revisão, não sugira que ele escreva na mão.

### Modo "aprender"

- Mostre um plano curto e espere o ok.
- Na primeira vez de um conceito, dê dicas e revise o código dele, sem entregar a solução pronta.
- Uma mudança pequena por vez, explicando o que faz cada campo e cada linha.
- No fim, até 2 perguntas sobre o código.
- Se ele pedir a solução direto, entregue sem insistir.

### Modo "revisar"

- Ele escreveu, você critica. Aponte bug, risco e simplificação possível.
- Não reescreva o arquivo inteiro sem pedir.

### Como ele troca

Escrevendo "vibe", "aprender" ou "revisar". O modo vale até ele trocar de novo. Ele pode trocar no meio de uma tarefa.

---

## 3. Stack e estrutura

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot |
| Banco | PostgreSQL |
| Migrações | Flyway |
| Parser HTML | Jsoup |
| Testes | JUnit 5 |
| Build | Maven |
| Ambiente | Docker e docker compose |
| Mapa | Leaflet com OpenStreetMap |

Estrutura por camada, com a regra de negócio isolada:

```
src/main/java/.../
  coleta/      # busca a página, guarda o HTML bruto
  parser/      # HTML -> objetos, um parser por cidade
  dominio/     # entidades e regras (vencimento, risco de chuva)
  repositorio/ # acesso ao banco
  api/         # controllers REST
  agendamento/ # tarefa diária
  publicacao/  # programas que juntam coleta, parser e domínio e geram os dados do site
src/main/resources/db/migration/   # Flyway
src/test/resources/fixtures/       # HTML e JSON salvos das fontes, para teste
coletas/                           # original de cada coleta e registro.csv: é o histórico
site/                              # mapa estático publicado no GitHub Pages
.github/workflows/                 # testes nos PRs; coleta diária e publicação
docs/contexto.md                   # documento de contexto do projeto
```

**Regra de ouro da arquitetura:** coleta, parser e domínio não conhecem Spring nem banco. Isso mantém o núcleo testável sem subir nada.

---

## 4. Comandos

```bash
./mvnw test                      # roda os testes
./mvnw spring-boot:run           # sobe a aplicação
docker compose up -d             # sobe o PostgreSQL
set -a; source .env; set +a   # exporta o .env para o flyway:migrate
./mvnw flyway:migrate            # aplica migrações
node --test site/regras.test.mjs # testa as regras da tela
scripts/coletar.sh               # coleta todas as cidades, no máximo uma vez por dia (precisa de CONTATO_COLETA)
scripts/gerar-site.sh            # gera site/dados.json com a última coleta boa
scripts/ler-boletim.sh           # mostra os pontos da última coleta (aceita um arquivo)
python3 -m http.server -d site   # abre o site em http://localhost:8000
```

Mantenha esta seção atualizada quando criar comando novo.

---

## 5. Regras de código

- Regra de negócio em classes de serviço ou no domínio, nunca no controller.
- Objetos de domínio sem anotação de framework quando der.
- Nada de `null` como retorno de método público: use `Optional` ou lance exceção.
- Datas sempre com `LocalDate` ou `Instant`, nunca `String`. Fuso de São Paulo na borda, UTC no banco.
- Toda mudança de esquema entra como migração Flyway nova. Nunca editar migração já aplicada.
- Não adicione biblioteca sem explicar o motivo em uma linha.
- Nomes de classe e método em português quando forem do domínio (`Medicao`, `estaVencido`), em inglês quando forem técnicos (`JsoupParser`, `HttpClient`). Consistência importa mais que a escolha.

---

## 6. Regras de coleta

Estamos raspando sites de prefeitura. Isso exige cuidado.

- **No máximo uma coleta por dia por cidade.** Sem paralelismo entre páginas da mesma prefeitura.
- User-Agent honesto, identificando o projeto e um e-mail de contato.
- Respeite `robots.txt`.
- Timeout curto e retry com espera crescente, no máximo 3 tentativas.
- **Guarde sempre o HTML original** em `ColetaBruta`, junto com a data da captura, antes de tentar parsear. Quando o parser quebrar ou melhorar, reprocessa-se o passado.
- Calcule hash do conteúdo. Se o hash for igual ao da última coleta, não crie boletim novo.
- Se a fonte estiver fora do ar, **não apague nem invalide o último dado bom**. Registre a falha e siga.
- Se o parser achar menos pontos do que o esperado para aquela cidade, trate como falha, não como "os pontos sumiram".

### Como roda

O GitHub Actions (`site.yml`) coleta todo dia às 18h17, guarda o original em `coletas/` e publica o site. O e-mail do robô fica no segredo `CONTATO_COLETA` do repositório. Se a coleta falhar, o site segue com o último boletim bom e a execução fica vermelha.

### Testes de parser

Testes de parser leem **fixtures salvas em arquivo**, nunca a internet. Teste que depende de site de prefeitura no ar é teste que falha sozinho. Ao encontrar um layout novo, salve o HTML em `src/test/resources/fixtures/` com a data no nome e escreva o teste antes de ajustar o parser.

---

## 7. Fontes conhecidas

### Vitória — verificada em 30/12/2026

- **Fonte usada:** camada 8 dos dados abertos da prefeitura, em JSON: `gis.vitoria.es.gov.br/arcgis/rest/services/Opendata/HubGeoweb/MapServer/8/query`.
- Traz, por ponto: código (`nomeLocal`), `codGeo`, classificação, praia, bairro, descrição, coordenadas, **data da coleta** e validade.
- 27 pontos: `01A` a `24`, incluindo `02A`, `11A` e `12A`.
- O `codGeo` é identificador estável: **use como chave externa do ponto**.
- Situações: `Próprio`, `Impróprio`, `Interditado`.
- A página `vitoria.es.gov.br/balneabilidade.php` é a referência para o público, mas não informa a data da coleta. O `VitoriaParser` lê as coletas antigas, em HTML.
- Laudos e série histórica em `sistemas.vitoria.es.gov.br/docOficial/?atalho=DocsSemmam`, ainda não explorado.
- Divulgação semanal.

### Vila Velha — verificada em 30/12/2026

- **Fonte usada:** os dados do painel público em Power BI de `novo.vilavelha.es.gov.br/dashboards/balneabilidade.aspx`, com a mesma consulta que o painel faz ao abrir.
- Traz, por ponto: número, local, classificação, coordenadas e **data da coleta**. Não traz bairro nem validade.
- 17 pontos, numerados de 1 a 17: 15 praias e 2 lagoas.
- Situações: `PRÓPRIA` e `Sist. Imprópria` (sistematicamente imprópria, coleta mensal), que vira `IMPROPRIO`.
- **Validade estimada por nós:** 11 dias a partir da coleta, quando já deveria ter saído o boletim seguinte. A tela avisa que o prazo é do site.
- A chave do painel e o `modelId` ficam em `Cidade.java`. Se a prefeitura republicar o painel, a coleta falha e é preciso atualizá-los.
- O portal `www.vilavelha.es.gov.br` recusa acesso automatizado (403). Não contornar.
- Coleta às segundas, divulgação às sextas.

### Serra — verificada em 30/12/2026

- **Fonte usada:** camada "Balneabilidade Atual" do mapa oficial: `mapas.serra.es.gov.br/server/rest/services/BALNEABILIDADE_ATUAL/FeatureServer/0/query`.
- **Armadilha:** a camada mistura 29 pontos atuais com 22 abandonados em 2022, quase todos "PRÓPRIO". Usar só os da coleta mais recente e exigir os 29.
- Traz a data da coleta, mas não a validade: estimamos 11 dias, igual à prática da prefeitura (coleta na segunda, validade até a sexta da semana seguinte).

### Guarapari — fora do mapa

- Boletim mensal em PDF; em 30/12/2026 o mais novo era de outubro. O `robots.txt` proíbe robôs em `/uploads`, onde ficam os PDFs. Não contornar.
- Aparece no site só como aviso com link. Para entrar no mapa, é preciso autorização da prefeitura ou outra fonte.

### Open-Meteo

Gratuita e sem chave, para chuva recente e previsão. Usada no aviso de risco, nunca para alterar a classificação oficial.

---

## 8. Modelo de dados

| Entidade | Campos principais |
|---|---|
| `Cidade` | id, nome, dia de divulgação, url da fonte |
| `Ponto` | id, cidade, código oficial, nome, praia, bairro, descrição, latitude, longitude |
| `Boletim` | id, cidade, data de coleta, data de divulgação, válido até, url, hash |
| `Medicao` | id, boletim, ponto, situação |
| `ColetaBruta` | id, boletim, conteúdo original, data da captura, sucesso |

`Medicao.situacao` é enum: `PROPRIO`, `IMPROPRIO`, `INTERDITADO`, `SEM_DADO`.

Nunca sobrescreva uma medição. Boletim novo gera medições novas; o histórico é imutável.

---

## 9. Regras de domínio

- **Vencido:** a data de hoje passou de `Boletim.validoAte`. Cada cidade vence por conta própria. Dado vencido nunca é apresentado como próprio.
- **Sem dado:** falha de coleta, ponto ausente no boletim ou parser inseguro. Melhor `SEM_DADO` do que um chute.
- **Risco de chuva:** se choveu acima do limiar nas últimas 24 ou 48 horas após a data de coleta, o ponto recebe um aviso. O aviso **acompanha** a classificação oficial, nunca a substitui.
- O limiar de chuva é parâmetro de configuração (`site/config.js`), não número solto no código.
- **Exibição de vencido:** próprio vira `SEM_DADO`; impróprio e interditado continuam, marcados como vencidos. O navegador recalcula o vencimento, para a página não depender de nova publicação.

---

## 10. Segurança e responsabilidade

**Alguém pode entrar no mar por causa deste site. Isto não é opcional.**

- Todo ponto exibe fonte, data da coleta e validade.
- Dado vencido aparece marcado como vencido.
- Em qualquer dúvida, exibir "sem dado", nunca adivinhar.
- Aviso visível de que é agregador independente, sem vínculo com as prefeituras, e que a informação oficial é a do município.
- Sempre creditar e linkar a origem.

Se uma mudança puder fazer o site mostrar dado velho como atual, **pare e avise antes de implementar**.

Além disso:

- Nenhum segredo no código ou no Git. Use variáveis de ambiente.
- Consultas parametrizadas sempre.
- A API pública é só de leitura.

---

## 11. Ações que exigem confirmação

- Apagar dados, tabelas ou migrações
- Reescrever histórico do Git
- Publicar em produção
- Contratar serviço pago
- Mudar a regra de vencimento ou de exibição de risco
- Aumentar a frequência de coleta

---

## 12. Git

- Commits pequenos, mensagem em português, dizendo o que mudou.
- Uma funcionalidade por branch quando a mudança for grande.
- Não commitar fixtures gigantes sem necessidade: uma por layout basta.

---

## 13. Escopo da versão 1

**Entra:** coleta diária, normalização das cidades, histórico, mapa com pontos coloridos, marca de vencido, aviso de chuva.

**Não entra:** conta de usuário, notificação, estatística histórica elaborada. Serra entrou por decisão do André em 30/12/2026; Guarapari, só como aviso.

Pedido fora disso: avise em uma linha e siga o que o André decidir.

---

## 14. Comunicação

Português, curto e direto. No código mostrado na conversa, indique o que faz cada campo. Aponte erros e decisões ruins com franqueza, sem rodeio e sem suavizar.
