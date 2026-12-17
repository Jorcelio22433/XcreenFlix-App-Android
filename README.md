# XcreenFlix — Android

App Android nativo em **Kotlin + Jetpack Compose** com a tela inicial do XcreenFlix. Os dados e imagens vêm da API do **TMDB**.

> Estado atual: **somente a tela de início**. Os botões de detalhes, pesquisa, notificações e as outras abas do menu inferior ainda são placeholders.

## O que já está pronto

- Banner de destaque no topo, em tela cheia, com:
  - carrossel automático com transição suave;
  - imagem de fundo com gradiente que se dissolve no fundo do app;
  - tipo, ano, nota, título, sinopse e botões de ação;
  - indicadores animados.
- Listas horizontais com:
  - **shimmer** no carregamento de cada lista e no carregamento de cada pôster;
  - animação de entrada escalonada por card;
  - efeito de escala ao tocar;
  - Top 10 com numeração grande.
- Cabeçalho flutuante com marca, pesquisa e notificações.
- Menu inferior em pílula, com “Início” ativo.
- Tema escuro com dourado, inspirado no visual do site.
- Carregamento progressivo: o banner e cada lista aparecem assim que a sua chamada ao TMDB termina.
- Estado de erro com opção de tentar novamente.

## Seções da home

- Top 10 Hoje
- Filmes Populares
- Séries Imperdíveis
- Acabou de Chegar
- Animes em Destaque
- Doramas para Maratonar
- Novelas em Destaque
- Aclamados
- Romances Turcos

## Configurar a chave do TMDB

1. Cria uma chave de API v3 em <https://www.themoviedb.org/settings/api>.
2. Copia o ficheiro de exemplo:

```bash
cp local.properties.example local.properties
```

3. Preenche a chave:

```properties
TMDB_API_KEY=a_tua_chave_v3
```

O `local.properties` está no `.gitignore`; a chave **não** é enviada para o GitHub. Também é possível usar a variável de ambiente `TMDB_API_KEY`.

## Compilar

Requisitos:

- JDK 17 ou superior;
- Android Studio (recomendado) ou Android SDK com API 35 e Build Tools 35.

Com Android Studio: abre a pasta do projeto e corre a configuração `app`.

Pela linha de comando:

```bash
./gradlew assembleDebug
```

O APK de debug fica em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Para gerar uma versão de release **sem assinatura**:

```bash
./gradlew assembleRelease
```

A assinatura do APK/AAB pode ser configurada depois no Android Studio ou com um keystore próprio.

## Estrutura

```text
app/src/main/java/com/xcreenflix/app/
├── MainActivity.kt
├── data/
│   ├── HomeRepository.kt
│   ├── MediaModels.kt
│   └── TmdbApi.kt
└── ui/
    ├── components/   # shimmer, chips, botões, topo e menu inferior
    ├── home/         # home, banner, listas e ViewModel
    └── theme/        # cores, tipografia e tema
```

## Tecnologias

- Kotlin 2.0
- Jetpack Compose + Material 3
- ViewModel + StateFlow + Coroutines
- Retrofit + Gson
- Coil (imagens com crossfade e shimmer)
- Gradle 8.9 / AGP 8.7.3

## Créditos

Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB.

Dados e imagens: <https://www.themoviedb.org/>
