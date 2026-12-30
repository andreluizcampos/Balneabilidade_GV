# Balneabilidade GV

Agregador de balneabilidade das praias de Vitória e Vila Velha (ES). Coleta os boletins semanais das prefeituras, normaliza num modelo único, guarda o histórico e expõe num mapa.

**Status:** em construção. Só o esqueleto (M0) está pronto; nenhuma coleta ainda.

## Por que existe

Cada prefeitura publica seu boletim num formato e num dia diferente, e só o da semana fica no ar — o histórico se perde. Além disso, a coleta da água acontece dias antes da divulgação, então o resultado publicado pode já estar desatualizado quando chove no meio do caminho.

## Funcionalidades da v1

- [ ] Coleta diária dos boletins, com o HTML original arquivado
- [ ] Parser por cidade, normalizando num modelo único
- [ ] Histórico imutável por ponto
- [ ] API de leitura
- [ ] Mapa com os pontos, marcando dado vencido
- [ ] Aviso de chuva recente após a data de coleta

Fora da v1: autenticação, notificações, Serra e Guarapari.

## Stack

Java 21 · Spring Boot · PostgreSQL · Flyway · Jsoup · JUnit 5 · Maven · Docker · Leaflet

## Como rodar

```bash
cp .env.example .env        # e troque a senha
docker compose up -d        # PostgreSQL
set -a; source .env; set +a   # exporta o .env para o flyway:migrate
./mvnw flyway:migrate       # migrações
./mvnw spring-boot:run      # aplicação
./mvnw test                 # testes
```

Requer JDK 21 ou mais novo e Docker. A aplicação sobe em `http://localhost:8081` (`SERVER_PORT`). As migrações também rodam sozinhas quando ela sobe.

## Estrutura

```
coleta/        busca a página e arquiva o HTML bruto
parser/        HTML -> objetos, um parser por cidade
dominio/       entidades e regras (vencimento, risco de chuva)
repositorio/   acesso ao banco
api/           controllers REST
agendamento/   tarefa diária
```

`coleta`, `parser` e `dominio` não dependem de Spring nem de banco.

## Fontes

| Cidade | Divulgação | Formato |
|---|---|---|
| Vitória | semanal, quintas | HTML |
| Vila Velha | semanal, sextas | a confirmar |
| Open-Meteo | contínua | JSON |

Dados de balneabilidade são públicos e pertencem às prefeituras. Classificação conforme a Resolução CONAMA 274/2000.

## Decisões

- **HTML original arquivado a cada coleta.** Site de prefeitura muda de layout sem avisar; com o bruto guardado, dá para reprocessar.
- **Testes de parser leem fixtures em `src/test/resources/fixtures/`**, nunca a rede.
- **Histórico imutável.** Boletim novo gera registros novos; nada é sobrescrito.
- **Hash do conteúdo** evita gravar boletim repetido.
- **Na dúvida, `SEM_DADO`.** Nunca inferir classificação.
- **Aviso de chuva acompanha a classificação oficial, nunca a substitui.**
- **Uma coleta por dia por cidade**, sem paralelismo, com User-Agent identificado.

## Aviso

Projeto independente, sem vínculo com as prefeituras. A informação oficial é a dos municípios. Cada ponto exibe fonte, data da coleta e validade.

## Autor

André Luiz Silveira Campos — [GitHub](https://github.com/andreluizcampos)
