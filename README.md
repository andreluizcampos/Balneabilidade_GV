# Balneabilidade GV

Agregador de balneabilidade das praias de Vitória, Vila Velha e Serra (ES). Coleta os boletins semanais das prefeituras, normaliza num modelo único, guarda o histórico e expõe num mapa.

**Site:** https://andreluizcampos.github.io/Balneabilidade_GV/

**Status:** no ar com Vitória (27 pontos), Vila Velha (17) e Serra (29). Guarapari aparece só com o link oficial: o boletim é um PDF mensal que o `robots.txt` da prefeitura não deixa coletar.

## Por que existe

Cada prefeitura publica seu boletim num formato e num dia diferente, e só o da semana fica no ar — o histórico se perde. Além disso, a coleta da água acontece dias antes da divulgação, então o resultado publicado pode já estar desatualizado quando chove no meio do caminho.

## Funcionalidades da v1

- [x] Coleta diária dos boletins, com o original arquivado
- [x] Parser de Vitória
- [x] Parser de Vila Velha
- [x] Parser da Serra
- [x] Histórico imutável por ponto
- [ ] API de leitura
- [x] Mapa com os pontos, marcando dado vencido
- [x] Aviso de chuva recente após a data de coleta

Fora da v1: autenticação e notificações.

## Stack

Java 21 · Spring Boot · PostgreSQL · Flyway · Jsoup · JUnit 5 · Maven · Docker · Leaflet

## Como funciona

Todo dia, o GitHub Actions coleta o boletim, guarda o original em `coletas/`, gera o `dados.json` com o código Java e publica o mapa no GitHub Pages. Não há servidor nem banco em produção; o Spring Boot e o PostgreSQL do projeto são a base para a API, que ainda não existe.

## Como rodar

Requer JDK 21 ou mais novo e, para os testes da tela, Node 20 ou mais novo.

```bash
./mvnw test                       # testes do Java
node --test site/regras.test.mjs  # testes da tela
scripts/gerar-site.sh             # gera site/dados.json
python3 -m http.server -d site    # abre em http://localhost:8000
```

## Estrutura

```
coleta/        busca a página e arquiva o HTML bruto
parser/        HTML -> objetos, um parser por cidade
dominio/       entidades e regras (vencimento, risco de chuva)
repositorio/   acesso ao banco
api/           controllers REST
agendamento/   tarefa diária
publicacao/    coleta do dia e geração dos dados do site
```

`coleta`, `parser` e `dominio` não dependem de Spring nem de banco.

## Fontes

| Cidade | Divulgação | Formato |
|---|---|---|
| Vitória | semanal | JSON (dados abertos) |
| Vila Velha | semanal, sextas | JSON (painel público em Power BI) |
| Serra | semanal, sextas | JSON (mapa oficial) |
| Open-Meteo | contínua | JSON |

Dados de balneabilidade são públicos e pertencem às prefeituras. Classificação conforme a Resolução CONAMA 274/2000.

## Decisões

- **Original arquivado a cada coleta.** A fonte pode mudar de formato sem avisar; com o bruto guardado, dá para reprocessar.
- **Testes de parser leem fixtures em `src/test/resources/fixtures/`**, nunca a rede.
- **Histórico imutável.** Boletim novo gera registros novos; nada é sobrescrito.
- **Os dados de Vila Velha e da Serra não trazem validade.** O site considera o boletim por 11 dias a partir da coleta e avisa que o prazo é estimado.
- **Na dúvida, `SEM_DADO`.** Nunca inferir classificação.
- **Aviso de chuva acompanha a classificação oficial, nunca a substitui.**
- **Uma coleta por dia por cidade**, sem paralelismo, com User-Agent identificado.

## Aviso

Projeto independente, sem vínculo com as prefeituras. A informação oficial é a dos municípios. Cada ponto exibe fonte, data da coleta e validade.

## Autor

Criado e mantido por **André Luiz Silveira Campos**, estudante de Ciência da Computação e técnico em Meio Ambiente — [GitHub](https://github.com/andreluizcampos)
