# MetaESG — Sistema de Monitoramento de Metas ESG

APS de Linguagem de Programação Orientada a Objetos (LPOO) — Ciência da Computação — UNIP.
Autor: Juan Pablo Mendes Caetano (G806492).

O MetaESG coleta indicadores ambientais, sociais e de governança, valida e protege os dados,
analisa o andamento de cada meta (progresso, tendência por regressão linear, projeção no prazo)
e apresenta tudo em um painel web com gráficos D3.js.

> Os dados carregados na inicialização são **fictícios** (empresa "Alimentos Serra Azul S.A.").

## Requisitos

* JDK 17 ou superior (testado com JDK 21). Nenhuma biblioteca externa é necessária.
* Navegador atualizado (Chrome, Edge ou Firefox).
* Opcional: PostgreSQL 14+ e o driver JDBC (`postgresql-*.jar`) na pasta `lib/`.

## Como executar

Windows:

```
executar.bat
```

Linux/macOS:

```
./executar.sh
```

Depois abra **http://localhost:8080**. Para encerrar, pressione `Ctrl+C`.

O sistema roda localmente; não há uma versão publicada na internet. Novos indicadores e metas são cadastrados na aba **Cadastros**.

Testes automatizados (29 testes): `testar.bat` ou `./testar.sh`.

## Usando o PostgreSQL

1. Crie o banco: `CREATE DATABASE metaesg;`
2. Copie o driver `postgresql-<versão>.jar` para `lib/`.
3. Em `metaesg.properties`, altere `metaesg.persistencia=postgres` e ajuste URL, usuário e senha.
4. Execute normalmente. As tabelas são criadas pelo script `banco/schema.sql`.

## Estrutura

```
src/br/unip/aps/metaesg/
  modelo/        entidades: Indicador, Meta (abstrata) e subclasses, Medicao, enums
  coleta/        CAMADA DE COLETA: fontes (CSV, sensores), validação, cadeia de hashes
  analise/       CAMADA DE ANÁLISE: série, regressão, avaliação de metas, índice, alertas
  web/           CAMADA DE VISUALIZAÇÃO (servidor): HTTP, rotas REST
  repositorio/   persistência: interfaces, memória e PostgreSQL (JDBC)
  config/        configuração e dados de exemplo
web/             CAMADA DE VISUALIZAÇÃO (navegador): HTML, CSS, JavaScript, D3.js
test/            testes automatizados
banco/           script SQL do PostgreSQL
```

## Rotas da API (prefixo `/api`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/painel` | Índice ESG, histórico, metas, alertas e melhorias |
| GET | `/indicadores` e `/indicadores/{id}` | Indicadores e série detalhada |
| POST | `/indicadores` | Novo indicador (`codigo`, `nome`, `pilar`, `unidade`, `agregacao`) |
| GET / POST | `/metas` | Diagnóstico das metas / nova meta |
| POST | `/medicoes` | Registra medição (`codigo`, `periodo`, `valor`, `observacao`) |
| GET | `/medicoes/suspeitas` | Medições aguardando revisão |
| POST | `/medicoes/{id}/confirmar` | Confirma medição suspeita (`justificativa`) |
| POST | `/importacoes/csv?nome=` | Importa CSV `codigo;periodo;valor;observacao` |
| POST | `/coletas/sensores` | Força uma leitura dos medidores simulados |
| GET | `/alertas` | Riscos e áreas de melhoria |
| GET | `/integridade` | Verifica a cadeia de hashes SHA-256 |
| GET | `/relatorio` | Relatório de transparência |
| GET | `/exportacao/medicoes.csv` | Exporta todas as medições |

Códigos de resposta: 200, 201, 400 (formato inválido), 404, 405, 413, 422 (regra de negócio) e 500.
