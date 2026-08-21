# Infinity Nexus Farm

> Mod de **farms automatizadas** para **NeoForge / Minecraft 1.21.1** com
> progressão por eras, tecnologias desbloqueáveis e configuração via datapack.

---

## 📖 Sumário

- [Visão Geral](#-visão-geral)
- [Máquinas Disponíveis](#-máquinas-disponíveis)
- [Sistema de Eras e Moedas](#-sistema-de-eras-e-moedas)
- [Como Jogar](#-como-jogar)
- [Configuração](#-configuração)
- [Dependências](#-dependências)
- [Guia Técnico — Addons e Criação de Máquinas](#-guia-técnico--addons-e-criação-de-máquinas)
  - [Arquitetura do Mod](#arquitetura-do-mod)
  - [Customização por Datapack (sem código)](#customização-por-datapack-sem-código)
  - [API Java — Criando uma Nova Farm](#api-java--criando-uma-nova-farm)
  - [Referência de Implementação](#referência-de-implementação)
- [Compilação](#-compilação)
- [Licença](#-licença)

---

## 🌍 Visão Geral

O **Infinity Nexus Farm** gira em torno de um bloco central — o **Farm Manager**
— que escaneia todas as farms em um raio configurável (padrão: 16 blocos no mesmo
plano) e as processa automaticamente. A progressão é vertical: o jogador avança
por **8 eras**, desbloqueia **tecnologias** (que liberam novas máquinas) e
compra/desbloqueia **receitas** usando recursos produzidos pelas próprias farms.

### Destaques

| Recurso | Descrição |
|---|---|
| **Farm Manager** | Máquina central que gerencia todas as farms ao redor. Fornece energia, armazena produção em 50 slots, permite ativar/desativar, coletar, subir e descer o tier de cada farm. |
| **13 tipos de farm** | Copper Golem Press, Quarry, Crusher, Gravel Washer, Greenhouse, Furnace, Melter, Lava Generator, Energy Generator, Water Condenser, Warehouse, Fluid Warehouse e Energy Warehouse. |
| **8 eras de progressão** | Era I → Era VIII. Cada era requer moedas específicas e desbloqueia novas tecnologias e receitas. |
| **Storage virtual** | Cada farm armazena até **10 tipos** de item/fluido internamente. A capacidade escala com o tier da farm. |
| **Catch-up offline** | Farms em chunks descarregados acumulam produção e a processam em lotes quando o chunk volta a carregar. |
| **Overlay HUD** | Ao mirar em uma farm, um overlay mostra a receita atual, produção e requisitos. |
| **Integração JEI** | Categorias automáticas para todas as farms — sem configuração extra. |
| **100% Data-driven** | Definições de farm, receitas, eras e tecnologias são configuráveis via datapack. |
| **API de addons** | Outros mods podem registrar novos tipos de farm via `RegisterFarmTypeEvent`. |
| **Livro in-game** | Guia completo via GuideME, acessível pelo item Guide. |

---

## ⚙️ Máquinas Disponíveis

| Máquina | Função |
|---|---|
| **Farm Manager** | Controlador central. Escaneia farms, distribui energia, processa produção e dá acesso à árvore de tecnologias. |
| **Copper Golem Press** | Farm de referência. Consome `Copper Piece` + energia para produzir `Copper Coin`. |
| **Quarry** | Extrai `Rich Cobblestone` consumindo apenas energia. |
| **Crusher** | Quebra materiais brutos (cobblestone → gravel, gravel → sand). |
| **Gravel Washer** | Lava gravel com água para produzir agregados (cobre, ferro, ouro, cinábrio). |
| **Greenhouse** | Cultiva madeira e materiais orgânicos usando saplings + água + energia. |
| **Furnace** | Queima materiais (Wood Log → Charcoal, etc.). |
| **Melter** | Derrete materiais sólidos em fluidos. |
| **Lava Generator** | Gera lava consumindo cobblestone + energia. |
| **Energy Generator** | Converte combustíveis em energia (FE) para o manager. |
| **Water Condenser** | Gera água consumindo apenas energia. |
| **Warehouse** | Armazenamento extra de itens para o pool virtual do manager. |
| **Fluid Warehouse** | Armazenamento extra de fluidos para o pool virtual do manager. |
| **Energy Warehouse** | Armazenamento extra de energia para o pool virtual do manager. |

---

## 🪙 Sistema de Eras e Moedas

A progressão é dividida em **8 eras**, cada uma com uma **moeda** que funciona
como recurso de desbloqueio para tecnologias, receitas e compras dentro do
Farm Manager:

| Era | Moeda | Raridade |
|---|---|---|
| Era I | `Copper Coin` | Common |
| Era II | `Shine Silver` | Common |
| Era III | `Sun Coin` | Uncommon |
| Era IV | `Dew Pearl` | Uncommon |
| Era V | `Gold Bar` | Rare |
| Era VI | `Astral Diamond` | Rare |
| Era VII | `Eternal Platinum` | Epic |
| Era VIII | `Eden Fragment` | Epic |

As moedas são usadas nos custos de `unlockCost`, `buyCost`, `unlockResources` e
`buyResources` das tecnologias definidas nos datapacks.

---

## 🎮 Como Jogar

1. **Coloque um Farm Manager** — ele começará a escanear a área ao redor.
2. **Abra a GUI do Manager** — a primeira aba mostra a **Era I** com as tecnologias
   disponíveis.
3. **Desbloqueie sua primeira tecnologia** — pague o custo de unlock com itens do
   inventário para liberar a máquina.
4. **Compre a máquina** — após desbloquear, pague o custo de compra para receber
   o bloco.
5. **Posicione a farm** dentro do raio do manager (mesmo plano Y).
6. **Forneça energia ao manager** — ele distribui automaticamente para as farms.
7. **Colete a produção** — os recursos ficam no storage virtual da farm até serem
   coletados para o inventário do manager.
8. **Acumule recursos e avance de era** — use os recursos produzidos para
   desbloquear tecnologias mais avançadas e subir o tier do manager.

> 💡 O **tier do manager** aumenta conforme ele processa farms (thresholds
> configuráveis). Farms mais avançadas exigem tiers mais altos.

> 💡 O progresso de tecnologias, receitas e recursos fica salvo nos **dados
> persistentes do jogador** (não no bloco do manager). Quebrar o manager não
> perde o progresso.

O livro in-game (**GuideME**) explica tudo em detalhes — basta craftar o item
`Guide`.

---

## 🔧 Configuração

Dois arquivos TOML são gerados em `config/infinity_nexus_farm/`:

### `Config.toml` (COMMON)

| Opção | Padrão | Descrição |
|---|---|---|
| `manager_energy_capacity` | `150000` | Capacidade de energia (FE) do Farm Manager. |
| `manager_energy_transfer` | `100000` | Taxa de transferência de energia (FE/t) do Manager. |
| `farm_item_render_distance` | `16` | Distância máxima (blocos) para renderizar itens flutuantes sobre as farms. |

### `ManagerConfig.toml` (SERVER)

| Opção | Padrão | Descrição |
|---|---|---|
| `manager_tier_X_threshold` | `25` → `250000` | Processos necessários para o Manager alcançar cada tier (2–8). |
| `scan_radius` | `16` | Raio de scan em blocos (X/Z) ao redor do manager. |
| `scan_interval` | `40` | Intervalo em ticks entre cada scan por farms. |
| `drop_item_threshold` | `50` | Quantidade de itens a partir da qual a farm exige shift-break para dropar. |
| `catch_up_max_cycles` | `20000` | Máximo de ciclos acumulados offline. `0` desabilita. |
| `catch_up_per_cycle` | `5` | Processos de catch-up executados por tick do manager. |

> As farms em si são configuradas via **datapacks**, não por TOML.

---

## 📦 Dependências

| Dependência | Tipo |
|---|---|
| **NeoForge 21.1.235** | Obrigatória |
| **Minecraft 1.21.1** | Obrigatória |
| **Infinity Nexus Core** | Obrigatória (jar em `libs/`) |
| **GuideME** | Obrigatória (livro in-game) |
| **JEI** | Opcional (exibição de receitas) |

---

# 🛠 Guia Técnico — Addons e Criação de Máquinas

Esta seção é voltada para **desenvolvedores de addons** e **autores de modpacks**
que querem criar novas máquinas, alterar receitas ou estender o sistema de farms.

---

## Arquitetura do Mod

```
com.Infinity.Nexus.Farm
├── InfinityNexusFarm.java     ← Classe principal (registros, configs, setup)
├── ModFarmTypes.java          ← Registro das 13 farms nativas
├── api/                       ← API pública para addons
│   ├── FarmType               ← Record que identifica um tipo de farm
│   ├── FarmTypeRegistry       ← Registry de farm types (lookup por ID ou bloco)
│   ├── RegisterFarmTypeEvent  ← Evento do mod bus para registrar farms
│   ├── FarmDefinition         ← Capacidades, thresholds e render config (Codec)
│   └── ItemRenderConfig       ← Configuração do render 3D sobre a farm
├── block/entity/
│   ├── BaseFarmBlockEntity    ← Template method: process() → produceItems/Fluids
│   ├── FarmManagerBlockEntity ← Lógica do manager (scan, pool, tier, compra)
│   └── *BlockEntity           ← Um por máquina
├── recipe/
│   ├── IFarmRecipe            ← Interface comum (tier, energy, inputs, outputs)
│   ├── FarmIngredient         ← Input de item (com chance)
│   ├── FarmOutput             ← Output de item (com chance)
│   ├── FluidInput / FluidOutput ← Input/Output de fluido
│   └── RecipeUnlock*          ← Sistema de desbloqueio de receitas por datapack
├── technology/
│   ├── Era / EraRegistry      ← Definição e registro de eras
│   └── Technology / TechnologyRegistry ← Definição e registro de tecnologias
├── client/
│   ├── PlayerFarmData         ← Dados persistentes do jogador (techs, receitas, recursos)
│   ├── FarmHudOverlay         ← Overlay HUD
│   └── FarmLookOverlay        ← Overlay ao mirar numa farm
└── compat/
    └── JEIModPlugin           ← Integração automática com JEI
```

### Conceitos-chave

- **`process()` é um template method**: valida tudo antes de consumir (simula
  energia, pré-valida capacidade, depois consome).
- **Storage virtual**: cada farm guarda até 10 tipos de item/fluido internamente;
  capacidade escala com o tier (`itemCapacity × tier`).
- **Progresso do jogador**: tecnologias, receitas e recursos ficam nos dados
  persistentes do player (`PlayerFarmData`), **não** no NBT do manager.
- **Pool virtual de recursos**: o manager não tem tanque de fluido próprio —
  fluidos ficam nas farms/warehouses e são "emprestados" via `SourceFluidHandler`.
- **Desbloqueio de receitas**: receitas com entrada em `recipe_unlock/` só são
  processadas se o dono do manager já as desbloqueou.

---

## Customização por Datapack (sem código)

Tudo que uma farm precisa é data-driven. Autores de modpack podem adicionar,
alterar ou remover conteúdo com datapacks sem escrever uma linha de Java.

### Definições de Farm

Caminho: `data/<namespace>/farm_type/<id>.json`

```json
{
  "itemCapacity": 1000,
  "fluidCapacity": 10000,
  "tierThresholds": [100, 1000, 25000, 300000, 1000000],
  "render": {
    "enabled": true,
    "scale": 0.5,
    "position": [0.5, 1.2, 0.5],
    "rotation": { "x": 0, "y": 0, "z": 0, "speed": 0.5 }
  }
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `itemCapacity` | int | Capacidade máxima de itens da farm. |
| `fluidCapacity` | int | Capacidade máxima de fluidos (mB). |
| `tierThresholds` | int[] | Processos para alcançar tiers 2, 3, 4... |
| `render.enabled` | bool | Exibir o item flutuante sobre a farm. |
| `render.scale` | float | Tamanho do item renderizado (0.01–10). |
| `render.position` | float[3] | Offset em blocos (centro = 0.5, 0.5, 0.5). |
| `render.rotation.speed` | float | Velocidade de rotação em graus/tick (0 = sem giro). |

> A definição do datapack **sobrescreve** a registrada em código. Use isso para
> rebalancear farms nativas.

### Receitas

Caminho: `data/<namespace>/recipe/<farm>/<id>.json`

```json
{
  "type": "infinity_nexus_farm:copper_golem_press",
  "tier": 1,
  "energy": 90,
  "count": 1.2,
  "outputs": [
    { "ingredient": "infinity_nexus_farm:copper_coin", "count": 1, "chance": 0.9 }
  ],
  "inputs": [
    { "ingredient": "infinity_nexus_farm:copper_piece", "count": 1, "chance": 0.1 }
  ]
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `type` | string | Tipo da receita (registrado no `RecipeType` da farm). |
| `tier` | int | Tier mínimo da farm para usar esta receita. |
| `energy` | int | Custo de energia (FE) por operação. |
| `count` | double | Multiplicador de produção (1.2 = 120%). |
| `outputs` | lista | Itens produzidos: `ingredient`, `count`, `chance`. |
| `inputs` | lista | Itens consumidos (opcional): `ingredient`, `count`, `chance`. |

### Eras

Caminho: `data/<namespace>/era/<id>.json`

```json
{
  "index": 0,
  "name": "Era I",
  "goalItem": "infinity_nexus_farm:copper_coin",
  "goalCount": 64
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `index` | int | Posição da era (0 = primeira). |
| `name` | string | Nome exibido no botão da era na GUI. |
| `goalItem` | string | Item objetivo da era (moeda). |
| `goalCount` | int | Quantidade necessária para completar a era. |

> Addons podem renomear, reordenar ou adicionar novas eras (`index: 8` = Era IX).

### Tecnologias

Caminho: `data/<namespace>/technology/<id>.json`

```json
{
  "id": "copper_golem_press",
  "era": "era_i",
  "name": "Copper Golem Press",
  "icon": "infinity_nexus_farm:copper_golem_press",
  "unlockCost": [
    { "item": "infinity_nexus_farm:copper_piece", "count": 32 }
  ],
  "buyCost": [
    { "item": "minecraft:copper_ingot", "count": 8 }
  ],
  "unlockResources": [],
  "buyResources": [],
  "requires": ["gravel_washer", "lava_generator"],
  "requiredTier": 1,
  "position": "2:7"
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | string | ID único da tecnologia. |
| `era` | string | ID da era onde aparece (nome do arquivo JSON). |
| `icon` | string | Item exibido como ícone na GUI. |
| `unlockCost` | lista | Itens do inventário pagos para **desbloquear**. |
| `buyCost` | lista | Itens do inventário pagos para **comprar** a máquina. |
| `unlockResources` | lista | Recursos de farm pagos para desbloquear. |
| `buyResources` | lista | Recursos de farm pagos para comprar. |
| `rewardItem` | lista/objeto | Opcional. Itens concedidos ao comprar/concluir (ex: `[{"item": "...", "count": 2}]`). Se omitido, concede o item do `icon`. |
| `requires` | string[] | Tecnologias que devem estar desbloqueadas antes. |
| `requiredTier` | int | Tier mínimo do manager para desbloquear. |
| `position` | string | Posição na grid da GUI (`"linha:coluna"`, 1-based, 4×9). |
| `repurchaseAble` | boolean/int | Opcional (padrão: 1). Número máximo de compras da máquina/incursão. `0`/`false` = compra única; `-1`/`true` = ilimitado (ex.: `10000` na prática). |

### Desbloqueio de Receitas

Caminho: `data/<namespace>/recipe_unlock/<nome>.json`

```json
{
  "recipe": "infinity_nexus_farm:copper_golem_press/tier2",
  "era": "era_i",
  "name": "Copper Press Tier 2",
  "requires": ["copper_golem_press"],
  "requiredTier": 1,
  "unlockCost": [{ "item": "minecraft:coal", "count": 8 }],
  "unlockResources": [],
  "position": "2:1"
}
```

> Uma vez que uma receita tenha um `recipe_unlock`, o manager só a processa se
> o **dono** do manager já a desbloqueou.

### Prioridade de Packs

Packs seguem a ordem padrão do Minecraft: **packs mais recentes vencem**. Um
arquivo com o mesmo caminho em um pack de maior prioridade sobrescreve o do mod
para `farm_type/`, `technology/`, `recipe/` e `recipe_unlock/`.

---

## API Java — Criando uma Nova Farm

A API pública está em `com.Infinity.Nexus.Farm.api`. É estável e é exatamente
a mesma que as farms nativas utilizam.

### Passo 1 — Registrar o `FarmType`

Ouça o `RegisterFarmTypeEvent` no **mod event bus**:

```java
@Mod("meumod")
public class MeuMod {
    public MeuMod(IEventBus modEventBus) {
        modEventBus.addListener((RegisterFarmTypeEvent event) ->
            event.register(new FarmType(
                ResourceLocation.fromNamespaceAndPath("meumod", "minha_farm"),
                "farm_type.meumod.minha_farm",          // chave de tradução
                ModBlocks.MINHA_FARM,                    // Supplier<? extends Block>
                ModBlockEntities.MINHA_FARM_BE,          // Supplier<? extends BlockEntityType<?>>
                ModRecipes.MINHA_FARM_RECIPE_TYPE,       // Supplier<? extends RecipeType<?>>
                ModRecipes.MINHA_FARM_RECIPE_SERIALIZER, // Supplier<? extends RecipeSerializer<?>>
                FarmDefinition.DEFAULT                   // definição base
            ))
        );
    }
}
```

O evento é disparado durante o `FMLCommonSetupEvent`, após todos os mods serem
construídos — os `Supplier`s já estão resolvidos.

### Passo 2 — Criar o Block Entity

Estenda `BaseFarmBlockEntity` e implemente os hooks abstratos:

```java
public class MinhaFarmBlockEntity extends BaseFarmBlockEntity {

    public MinhaFarmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MINHA_FARM_BE.get(), pos, state);
        this.farmType = "Minha Farm";
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        // Itens obrigatórios além de energia (ex.: água, comida)
        return List.of(new ItemStack(Items.WATER_BUCKET, 1));
    }

    @Override
    public FarmInfo getFarmInfo() {
        return new FarmInfo(farmType, tier, totalProcesses, isWorking);
    }

    @Override
    public boolean canProcess(IItemHandler inv, IEnergyStorage energy, IFluidHandler fluids) {
        return energy.getEnergyStored() >= getEnergyPerOperation()
            && hasRequiredInputs(inv);
    }

    @Override
    protected List<ItemStack> produceItems(IItemHandler inv, IEnergyStorage energy) {
        // Sua lógica de produção aqui
        return List.of(new ItemStack(ModItems.MEU_RECURSO.get(), 1));
    }

    @Override
    public int getEnergyPerOperation() {
        return 100; // FE por operação
    }
}
```

### Passo 3 — Implementar a Receita

Implemente `IFarmRecipe`:

```java
public interface IFarmRecipe {
    int tier();                    // Tier mínimo da farm
    double energy();               // FE por operação
    double count();                // Multiplicador de produção
    List<FarmIngredient> inputs(); // Itens consumidos (com chance)
    List<FarmOutput> outputs();    // Itens produzidos (com chance)
    List<FluidInput> fluidInputs();   // default: vazio
    List<FluidOutput> fluidOutputs(); // default: vazio
}
```

Registre o `RecipeType` e `RecipeSerializer` no seu `DeferredRegister` e
referencie-os no `FarmType`.

### Passo 4 — Datapack

Crie os JSONs de farm_type, receita e tecnologia:

```
data/meumod/
├── farm_type/minha_farm.json
├── recipe/minha_farm/tier1.json
└── technology/minha_farm.json (opcional)
```

### Pronto!

O manager, o overlay HUD e o JEI detectam sua farm **automaticamente** — sem
configuração extra.

### Documentação no Guidebook

Para adicionar sua máquina ao livro in-game (GuideME), crie um arquivo Markdown:

```markdown
---
navigation:
  title: Minha Farm
  icon: meumod:minha_farm
  parent: machines/index.md
  position: 2
item_ids:
  - meumod:minha_farm
---

# Minha Farm

<BlockImage id="meumod:minha_farm" scale="4" />

Descrição da sua máquina...
```

Coloque em `assets/<seu namespace>/guides/infinity_nexus_farm/guide/machines/`.

---

## Referência de Implementação

A melhor referência é a farm nativa **Copper Golem Press**:

| Arquivo | O que mostra |
|---|---|
| `ModFarmTypes.java` | Como registrar um `FarmType` |
| `CopperGolemPressBlockEntity.java` | Implementação do block entity |
| `OreMineRecipe.java` | Implementação de `IFarmRecipe` |
| `recipe/copper_golem_press/*.json` | Receitas por tier via datapack |
| `farm_type/copper_golem_press.json` | Definição da farm via datapack |
| `technology/copper_golem_press.json` | Tecnologia via datapack |

---

## 🔨 Compilação

**Requisitos:** JDK 21, NeoForge 21.1.235, Minecraft 1.21.1.

```sh
gradlew build          # Compilar o mod
gradlew runClient      # Rodar o cliente (desenvolvimento)
gradlew runServer      # Rodar o servidor dedicado
gradlew runData        # Executar o datagen
```

---

## 📄 Licença

Consulte o arquivo de licença incluído no repositório.