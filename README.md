# Listou

Lista de compras para usar **dentro do mercado**: organiza os itens por corredor, mostra quanto já foi gasto enquanto você enche o carrinho e funciona com uma mão só.

App Android nativo em Kotlin, com `RecyclerView`, SQLite (`SQLiteOpenHelper`) e padrão DAO, sem bibliotecas de arquitetura. O projeto também serve de material de estudo: ele segue a estrutura da apostila *Construindo o Acervo do zero* (veja [Relação com a apostila](#relação-com-a-apostila-acervo)).

| Lista (claro) | Lista (escuro) | Edição de item |
|:---:|:---:|:---:|
| ![Lista de compras no tema claro](docs/screenshots/lista-claro.png) | ![Lista de compras no tema escuro](docs/screenshots/lista-escuro.png) | ![Formulário de edição de item](docs/screenshots/formulario.png) |

## Sumário

- [Funcionalidades](#funcionalidades)
- [Começando](#começando)
- [Arquitetura](#arquitetura)
- [Dados e migrações](#dados-e-migrações)
- [Decisões técnicas](#decisões-técnicas)
- [Design system](#design-system)
- [Acessibilidade](#acessibilidade)
- [Testes e qualidade](#testes-e-qualidade)
- [Convenções do código](#convenções-do-código)
- [Limitações conhecidas e próximos passos](#limitações-conhecidas-e-próximos-passos)
- [Relação com a apostila Acervo](#relação-com-a-apostila-acervo)

## Funcionalidades

**Montar a lista**
- **Adição rápida:** digite o nome na barra inferior e toque em **+** (ou Enter). O teclado continua aberto para o próximo item.
- **Adição com detalhes:** o ícone dentro do campo abre o formulário completo, com o nome já preenchido.
- Quantidade com botões **− / +** (passo de 0,5 para kg e L; 1 para as demais unidades).
- Unidades `un`, `kg`, `L`, `pct`, `cx` e `dz`. O rótulo do preço acompanha a unidade ("Preço por kg").
- Categoria livre, com sugestões (Hortifrúti, Padaria, Açougue…).

**No mercado**
- Itens agrupados por **categoria (corredor)**; "Sem categoria" vem primeiro.
- Marcar um item o risca na hora. Ele só desce para **No carrinho** ~0,6 s depois, com animação.
- A seção **No carrinho** pode ser recolhida.
- Painel com **gasto até agora**, **total previsto** e progresso ("2 de 6 itens no carrinho").
- Ao marcar um item sem preço, o aviso oferece **Informar preço** em um diálogo rápido.
- **Deslizar para excluir**, com **Desfazer** (o item volta para o mesmo lugar).

**Fechar a compra**
- **Finalizar** remove da lista o que está no carrinho e mantém o que faltou para a próxima compra.

**Geral**
- Dados salvos no aparelho (SQLite); funciona offline.
- Tema claro e escuro, edge-to-edge, valores em R$ no formato brasileiro (`R$ 1.234,50`).

## Começando

### Requisitos

| Ferramenta | Versão |
|---|---|
| Android Studio | compatível com AGP 9.4 |
| JDK do Gradle | 25 (toolchain em `gradle/gradle-daemon-jvm.properties`; o JBR do Android Studio atende) |
| Gradle | 9.6.0 (wrapper incluso) |
| Android Gradle Plugin | 9.4.1, com Kotlin embutido (sem o plugin `kotlin-android`) |
| `compileSdk` / `targetSdk` | 37 |
| `minSdk` | 26 (Android 8.0) |

### Android Studio

1. **File > Open** e selecione a pasta do projeto.
2. Aguarde o *Gradle Sync*.
3. Escolha um emulador ou aparelho e rode com **Shift+F10**.

Na primeira execução, o banco é criado com seis itens de exemplo.

### Linha de comando

```bash
# Windows (Git Bash): aponte o JAVA_HOME para o JBR do Android Studio
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"

./gradlew assembleDebug          # gera app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # instala no aparelho/emulador conectado
./gradlew testDebugUnitTest      # testes unitários (JVM)
./gradlew lintDebug              # análise estática (relatório em app/build/reports/)
```

No PowerShell ou CMD, use `gradlew.bat` com os mesmos argumentos.

## Arquitetura

Três camadas com dependências em uma só direção: **tela → contrato → implementação**. As Activities não conhecem SQL, e o adapter não conhece o banco.

```mermaid
flowchart TD
    subgraph Telas["Telas (br.com.listou)"]
        MA[MainActivity]
        FA[FormItemActivity]
    end

    subgraph UI["ui"]
        ML["montarLinhas()<br/>função pura"]
        AD["ItemAdapter<br/>ListAdapter + DiffUtil"]
        LI[[ItemListener]]
        SW[DeslizarParaExcluir]
    end

    subgraph Dados["data"]
        DAO[[ItemDao]]
        IMPL[ItemDaoSQLite]
        BH[BancoHelper]
    end

    DB[(listou.db)]

    MA --> ML --> AD
    AD -- "eventos de clique" --> LI
    LI -. "implementada por" .-> MA
    SW -- "posição deslizada" --> MA
    MA --> DAO
    FA --> DAO
    DAO -. "implementada por" .-> IMPL
    IMPL --> BH --> DB
```

- **`model`**: `ItemCompra`, uma data class imutável. Alterações usam `copy()`.
- **`data`**: `ItemDao` é o contrato (CRUD + `excluirComprados`); `ItemDaoSQLite` é a única classe com SQL; `BancoHelper` cria o banco e faz as migrações.
- **`ui`**: o adapter, a interface de eventos, a montagem das seções e os formatadores (moeda, quantidade, conversão de texto em número).
- **Activities**: orquestram. Pedem dados ao DAO, entregam linhas ao adapter e tratam os eventos.

As telas declaram o DAO pelo tipo da interface (`private lateinit var dao: ItemDao`). Trocar SQLite por Room ou por uma API exige alterar só a linha `dao = ItemDaoSQLite(this)`.

### Estrutura de pastas

```text
app/src/main/java/br/com/listou/
├── MainActivity.kt            Lista, resumo, adição rápida, desfazer, finalizar
├── FormItemActivity.kt        Cadastro e edição (mesma tela; EXTRA_ID decide o modo)
├── model/
│   └── ItemCompra.kt          Data class + cálculo do subtotal em centavos
├── data/
│   ├── BancoHelper.kt         SQLiteOpenHelper: schema, dados de exemplo, migrações
│   ├── ItemDao.kt             Contrato de acesso a dados
│   └── ItemDaoSQLite.kt       Implementação com SQLite (único lugar com SQL)
└── ui/
    ├── LinhaLista.kt          sealed interface (Secao | Item) + montarLinhas()
    ├── ItemAdapter.kt         ListAdapter com dois tipos de linha
    ├── ItemListener.kt        Eventos do adapter para a tela
    ├── DeslizarParaExcluir.kt ItemTouchHelper com fundo e ícone durante o gesto
    ├── ItemSimplesAdapter.kt  Adapter comum (didático, não usado nas telas)
    └── Formatacao.kt          R$, quantidade, texto → número, nome da unidade

app/src/main/res/
├── layout/   activity_main, activity_form_item, item_compra, item_secao, dialogo_preco
├── values/   colors (tokens M3), themes, dimens, strings (com plurals)
├── values-night/colors.xml    Tokens do tema escuro
└── menu/menu_form_item.xml    Ação "Excluir" na edição
```

### Fluxo: marcar um item como "no carrinho"

```mermaid
sequenceDiagram
    actor U as Usuário
    participant VH as ItemViewHolder
    participant MA as MainActivity
    participant DAO as ItemDao

    U->>VH: toca na caixa
    VH->>VH: risca o nome (resposta imediata)
    VH->>MA: aoMarcarComprado(item, true)
    MA->>DAO: atualizar(item.copy(comprado = true))
    MA->>MA: atualizarResumo() (o total muda na hora)
    Note over MA: aguarda 600 ms
    MA->>MA: carregarItens() → montarLinhas()
    MA->>VH: submitList: o DiffUtil anima o item até "No carrinho"
```

## Dados e migrações

Arquivo `listou.db`, tabela `itens`, **versão 2**.

| Coluna | Tipo | Regra |
|---|---|---|
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | gerado pelo banco |
| `nome` | `TEXT NOT NULL` | |
| `quantidade` | `REAL NOT NULL DEFAULT 1` | aceita fração (1,5 kg) |
| `unidade` | `TEXT NOT NULL DEFAULT 'un'` | texto do chip: `un`, `kg`, `L`, `pct`, `cx`, `dz` |
| `preco` | `REAL NOT NULL DEFAULT 0` | preço **por unidade**; `0` = não informado |
| `categoria` | `TEXT NOT NULL` | `''` = sem categoria (o rótulo "Sem categoria" é só da tela) |
| `comprado` | `INTEGER NOT NULL DEFAULT 0` | booleano: 0/1 |

**Subtotal:** `quantidade × preco`, arredondado para centavos com `HALF_UP` em `ItemCompra.calcularSubtotal`. Os totais somam subtotais já arredondados, então a soma das linhas sempre bate com o total exibido.

### Como evoluir o schema

As migrações são **incrementais e não destrutivas**: cada versão aplica só o que mudou desde a anterior. Exemplo para adicionar uma coluna `marca`:

```kotlin
// BancoHelper.kt
const val VERSAO_BANCO = 3
const val COL_MARCA = "marca"

override fun onCreate(db: SQLiteDatabase) {
    // 1) inclua a coluna no CREATE TABLE (instalações novas)
}

override fun onUpgrade(db: SQLiteDatabase, versaoAntiga: Int, versaoNova: Int) {
    if (versaoAntiga < 2) { /* migração existente */ }
    if (versaoAntiga < 3) {
        // 2) altere a tabela de quem já tem o app instalado
        db.execSQL("ALTER TABLE $TABELA_ITENS ADD COLUMN $COL_MARCA TEXT NOT NULL DEFAULT ''")
    }
}
```

Depois, atualize `ItemCompra`, `paraContentValues` e `cursorParaItem` no DAO. Mudar o `CREATE TABLE` sem aumentar a versão causa `no such column` em quem já tem o banco criado.

## Decisões técnicas

| Decisão | Motivo |
|---|---|
| `ListAdapter` + `DiffUtil` em vez de `notifyDataSetChanged()` | Anima só o que mudou: o usuário vê o item ir para "No carrinho" em vez de a lista inteira piscar. |
| Reorganização da lista **600 ms depois** de marcar | Sem o atraso, o item marcado some e o seguinte sobe para baixo do dedo; um segundo toque rápido marcava o item errado. |
| Estado do `LayoutManager` salvo e restaurado a cada atualização | Quando o primeiro item visível muda de seção, o `RecyclerView` "segue" o item e a tela pula. |
| Seções montadas em `montarLinhas()`, uma função pura | Regra de negócio fora do adapter e da Activity, testável na JVM sem emulador. |
| Ordenação com `Collator` pt-BR (força `PRIMARY`) | O `COLLATE NOCASE` do SQLite só entende ASCII: "Óleo" e "Água" iam para depois do "Z". |
| `''` em vez de "Sem categoria" no banco | Dado não guarda texto de interface; a ordenação põe os itens sem categoria primeiro, sem caso especial. |
| `inserir()` preserva o `id` quando ele vem preenchido | O **Desfazer** devolve o item com o mesmo id, e o DiffUtil o anima de volta ao mesmo lugar. |
| Excluir **sem confirmação**, com Desfazer por 6 s | Menos atrito no uso diário; o Desfazer cobre o engano. O padrão de 2,75 s é curto para quem está com uma mão ocupada. |
| Finalizar **com** confirmação | Ação em lote, que encerra a compra. |
| Uma única `FormItemActivity` para criar e editar | `EXTRA_ID` decide o modo; menos código duplicado. |
| Campos não são repreenchidos quando `savedInstanceState != null` | Ao girar a tela, as views restauram o que foi digitado; repreencher apagaria as edições. |
| Insets aplicados à mão (`systemBars() or ime()`) | Com edge-to-edge, `adjustResize` sozinho não sobe a barra inferior quando o teclado abre. |

## Design system

Tudo que é visual vem de tokens, nunca de valores soltos nos layouts.

- **Cores:** `values/colors.xml` e `values-night/colors.xml` definem os tokens `md_theme_*` no formato do [Material Theme Builder](https://material-foundation.github.io/material-theme-builder/). `themes.xml` só liga cada papel (`colorPrimary`, `colorSurfaceContainer`…) ao token. Para trocar a paleta, gere um esquema novo na ferramenta e substitua os valores; nenhum layout precisa mudar.
- **Tipografia:** escala do Material 3 (`?attr/textAppearanceTitleMedium`, `BodyMedium`…). Não há `textSize` fixo nas telas.
- **Espaços e formas:** `dimens.xml` (`margem_pequena` 8, `margem_media` 12, `margem_padrao` 16, `margem_grande` 24; `raio_item`, `raio_destaque`, `raio_pilula`; `alvo_toque_grande` 56dp).
- **Componentes:** Material Components 1.14 (cards, chips de filtro, campos `TextInputLayout`, `MaterialSwitch`, `LinearProgressIndicator`, Snackbar).
- **Números:** valores usam algarismos tabulares (`fontFeatureSettings="tnum"`), para que os preços fiquem alinhados na coluna.

## Acessibilidade

- Caixa de cada linha com descrição própria ("Banana no carrinho"), em vez de várias caixas sem nome.
- Cabeçalhos de seção marcados como *heading*, com contagem falada ("Hortifrúti, 2 itens", com plural correto) e estado "Recolhido/Expandido" na seção do carrinho.
- **Excluir** disponível como ação de acessibilidade em cada linha, porque quem usa leitor de tela não consegue deslizar.
- Total do carrinho como *live region*: o TalkBack anuncia quando ele muda.
- Alvos de toque de no mínimo 48dp; 56dp nos controles mais usados (+, −, Salvar).
- Elementos decorativos com `importantForAccessibility="no"`.
- Contraste de texto de pelo menos **4,5:1** (WCAG AA) nos pares de cor usados para texto, nos dois temas. O verde primário sobre `surfaceContainer` (4,4:1 no claro) aparece só em ícones e na caixa marcada, que exigem 3:1. Ao alterar tokens de cor, refaça essa verificação.

## Testes e qualidade

```bash
./gradlew testDebugUnitTest lintDebug
```

| Suíte | O que cobre |
|---|---|
| `FormatacaoTest` | R$ no formato brasileiro, quantidade sem zeros inúteis, `paraNumero()` com vírgula e ponto, arredondamento do subtotal, total igual à soma das linhas |
| `MontarLinhasTest` | ordem das seções, "Sem categoria" primeiro, ordem alfabética com acentos, categorias com caixa diferente na mesma seção, carrinho recolhido, lista vazia |

O Lint roda sem avisos. Antes de entregar uma mudança, rode os testes e o Lint e confira o app nos temas claro e escuro.

## Convenções do código

- **Português** em nomes de classes, funções, variáveis, ids e recursos (`aoMarcarComprado`, `txtTotalCarrinho`), como na apostila.
- Comentários explicam o **porquê**, não o quê. Alguns são didáticos de propósito (por exemplo, a armadilha do `CheckBox` reciclado em `ItemAdapter`).
- Todo texto visível fica em `strings.xml`. Contagens usam `<plurals>`, com `one`, `many` e `other` para o português.
- Prefixos de id: `txt` (TextView), `edt` (EditText), `til` (TextInputLayout), `btn`, `chk`, `chip`, `grp`, `swt`, `rv`, `act` (AutoComplete).
- Nada de cor, tamanho de texto ou espaçamento soltos nos layouts: use os tokens.
- SQL só dentro de `ItemDaoSQLite`, sempre com argumentos `?` (nunca concatene texto digitado pelo usuário).

## Limitações conhecidas e próximos passos

| Limitação | Impacto | Caminho sugerido |
|---|---|---|
| Acesso ao SQLite na thread principal | Imperceptível com dezenas de itens; o `StrictMode` acusaria | Coroutines com `Dispatchers.IO`, ou Room com `Flow` implementando `ItemDao` |
| Um `BancoHelper` por instância de DAO (uma por Activity) | Conexões extras; sem efeito prático aqui | Instância única (`applicationContext`) ou injeção de dependência |
| Dinheiro em `Double` (`REAL`) | Arredondamento controlado no subtotal; somas muito longas podem acumular erro | Centavos em `Long` (`INTEGER`) com uma migração |
| Fechar o formulário descarta as alterações sem perguntar | Edição perdida por toque acidental no X | Confirmar quando houver mudanças |
| `ORDER BY` do DAO é redundante para a tela principal | Nenhum (a ordem final vem de `montarLinhas`) | Manter para outros consumidores do DAO ou remover |
| Sem testes instrumentados de UI | Fluxos (marcar, desfazer, finalizar) validados só manualmente | Espresso para os fluxos principais |
| Sem histórico de compras nem sincronização | A compra finalizada não fica registrada | Tabela de compras finalizadas; backup/sync |

## Relação com a apostila Acervo

O Listou aplica cada parte da apostila em outro domínio e depois evolui a UX. Mapa para quem está estudando:

| Parte da apostila | Onde está no Listou |
|---|---|
| 1. Projeto, recursos, dependência do RecyclerView | `gradle/libs.versions.toml`, `res/values/*` |
| 2. Data class | `model/ItemCompra.kt` (`copy()` em `aoMarcarComprado`) |
| 3. RecyclerView com adapter comum | `ui/ItemSimplesAdapter.kt` |
| 4. Layout personalizado do item | `res/layout/item_compra.xml`, `item_secao.xml` |
| 5. Interface e adapter personalizado | `ui/ItemListener.kt`, `ui/ItemAdapter.kt` |
| 6. SQLiteOpenHelper | `data/BancoHelper.kt` |
| 7. Padrão DAO | `data/ItemDao.kt`, `data/ItemDaoSQLite.kt` |
| 8. Tela de cadastro e edição | `FormItemActivity.kt`, `res/layout/activity_form_item.xml` |
| 9. Desafio *ListAdapter + DiffUtil* | `ui/ItemAdapter.kt` (já implementado) |

Diferenças intencionais em relação ao Acervo: o `onUpgrade` migra sem apagar dados, o adapter tem dois tipos de linha (seção e item), e o botão flutuante deu lugar à barra de adição rápida.
