# Balneabilidade GV

Situação de banho das praias de Vitória, Vila Velha e Serra (ES) num mapa só, com a data da coleta, aviso de boletim vencido e chuva recente.

**Site:** https://andreluizcampos.github.io/Balneabilidade_GV/

Cada prefeitura publica o boletim num formato e num dia diferente, e o da semana anterior some. Este projeto junta os três e guarda o histórico.

## Como funciona

Todo dia às 18h17, o GitHub Actions coleta os boletins, guarda o original em `coletas/`, gera o `dados.json` com o código Java e publica o site no GitHub Pages. Não há servidor nem banco.

| Cidade | Pontos | Fonte |
|---|---|---|
| Vitória | 27 | dados abertos da prefeitura |
| Vila Velha | 17 | painel público da prefeitura |
| Serra | 29 | mapa oficial da prefeitura |

Guarapari aparece só com o link oficial: o boletim é um PDF mensal, e o `robots.txt` da prefeitura não permite a coleta. A chuva vem do [Open-Meteo](https://open-meteo.com/).

## Regras

- Boletim vencido nunca aparece como próprio.
- Leitura duvidosa vira "sem dado", nunca um palpite.
- Vila Velha e Serra não informam a validade: o site usa 11 dias a partir da coleta e avisa que o prazo é estimado.
- O aviso de chuva acompanha a classificação oficial, não a substitui.
- No máximo uma coleta por dia em cada cidade, com o robô identificado.

## Como rodar

Requer JDK 21 e, para os testes da tela, Node 20.

```bash
./mvnw test                       # testes do Java
node --test site/regras.test.mjs  # testes da tela
scripts/gerar-site.sh             # gera site/dados.json
python3 -m http.server -d site    # abre em http://localhost:8000
```

Para coletar do seu computador, copie `.env.example` para `.env`, preencha o contato e rode `scripts/coletar.sh`.

## Estrutura

```
coletas/                   originais e registro de cada coleta
scripts/                   atalhos para coletar e gerar o site
site/                      página publicada
src/main/java/.../coleta      baixa e arquiva
src/main/java/.../parser      lê o formato de cada cidade
src/main/java/.../dominio     regras de vencimento
src/main/java/.../publicacao  coleta do dia e geração do dados.json
```

## Aviso

Projeto independente, sem vínculo com as prefeituras. A informação oficial é a dos municípios.

## Autor

Criado e mantido por **André Luiz Silveira Campos**, estudante de Ciência da Computação e técnico em Meio Ambiente. [GitHub](https://github.com/andreluizcampos)
