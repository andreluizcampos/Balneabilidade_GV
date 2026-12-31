# Plano de ação — Balneabilidade GV

## Mensagem para abrir o Claude Code

```
Projeto: Balneabilidade GV.
Leia CLAUDE.md e docs/contexto.md antes de qualquer coisa.
Vou tocar por módulos, na ordem do plano em docs/plano-de-acao.md.
Para cada módulo eu digo o modo: vibe, aprender ou revisar.
Começando pelo M0 em modo vibe: monte o esqueleto do projeto.
Não avance para o módulo seguinte sem eu pedir.
```

## Situação em 30/12/2026

Para lançar logo, a versão 1 saiu sem servidor: GitHub Actions para a coleta e GitHub Pages para o mapa. M0, M1, M2, M4, M5, M7, M8 e M9 foram atendidos por essa rota. Faltam o banco (M3), a API (M6) e Vila Velha (M10). O histórico em `coletas/` pode ser importado quando o banco existir.

## Módulos

| # | Módulo | O que entrega | Pronto quando | Modo sugerido |
|---|---|---|---|---|
| M0 | Esqueleto | Maven, Spring Boot, docker compose com PostgreSQL, Flyway, JUnit | `./mvnw test` passa e a aplicação sobe | vibe |
| M1 | Coleta | Busca a página, arquiva o HTML bruto, calcula hash, retry com espera | Roda duas vezes seguidas e não duplica boletim | misto |
| M2 | Parser Vitória | Jsoup lendo fixture; extrai os 24 pontos, o código `geo`, a situação e a validade | Teste offline passa com a fixture salva | **aprender** |
| M3 | Persistência | Entidades, migrações Flyway, repositórios | Boletim e medições gravados, histórico imutável | misto |
| M4 | Agendamento | Tarefa diária, uma coleta por cidade por dia | Roda dias seguidos e gera um boletim por semana, não um por dia | vibe |
| M5 | Domínio | Regra de vencimento, `SEM_DADO`, tratamento de falha de coleta | Testes cobrindo os três casos ruins | **aprender** |
| M6 | API | Endpoints de leitura | Retorna cada ponto com fonte, data de coleta e validade | vibe |
| M7 | Chuva | Open-Meteo e regra de aviso, com limiar configurável | Aviso aparece sem alterar a classificação oficial | misto |
| M8 | Tela | Mapa Leaflet, pontos coloridos, marca de vencido | Abre no celular e se entende em cinco segundos | vibe |
| M9 | Deploy | Aplicação no ar com a tarefa rodando | URL pública funcionando | vibe |
| M10 | Vila Velha | Segundo parser | Duas cidades no mesmo mapa | depende do formato |

**M2 e M5 são os módulos para fazer na mão.** Parser é onde se aprende a sujeira do dado real; domínio é onde mora a regra que importa.

## Antes do M0

1. Abrir o boletim de Vila Velha e responder: o resultado é texto ou imagem? Isso decide se o M10 existe.
2. Salvar o HTML da página de Vitória em `src/test/resources/fixtures/vitoria-AAAA-MM-DD.html`.
3. Criar o repositório `balneabilidade-gv` com `README.md`, `CLAUDE.md` e `docs/`.

**Descrição do repositório:**

```
Agregador dos boletins de balneabilidade das praias de Vitória e Vila Velha (ES), com histórico e aviso de dado vencido
```

**Topics:** `java`, `spring-boot`, `postgresql`, `web-scraping`, `dados-abertos`, `espirito-santo`, `balneabilidade`

## Cronograma

| Semana | Módulos | Resultado visível |
|---|---|---|
| 1 | M0, M1, M2 | Um comando baixa a página e imprime os 24 pontos |
| 2 | M3, M4 | O banco enche sozinho |
| 3 | M5, M6 | API responde certo, inclusive quando a fonte falha |
| 4 | M7, M8, M9 | No ar |
| depois | M10, histórico | Duas cidades e série histórica |

## Regra de corte

Se o M10 travar porque o boletim de Vila Velha é imagem, lance só com Vitória e registre a limitação no README. Site no ar com uma cidade vale mais que projeto parado com duas.

Qualquer ideia nova que aparecer no caminho vai para o fim da lista, não para o meio.
