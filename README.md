# IBGE Data Insights

Aplicativo Android desenvolvido em Kotlin para consultar os nomes e sobrenomes mais frequentes em estados e municípios brasileiros, utilizando dados do Censo Demográfico 2022 do IBGE.

## Integrantes

- Bruna Maria Marques
- Giovanne Maia Bartelega

## Objetivo

Apresentar os nomes mais comuns de homens e mulheres e os sobrenomes mais frequentes em uma localidade selecionada. O aplicativo consulta as APIs do IBGE dinamicamente, sem precisar armazenar uma base estática de localidades ou nomes.

## Funcionalidades

- Seleção entre estado e município.
- Pesquisa de municípios por nome ou sigla do estado, sem diferenciar acentos, com sugestões para seleção direta.
- Carregamento das localidades pela API do IBGE.
- Consulta automática ao selecionar uma localidade.
- Exibição de até dez nomes masculinos, dez nomes femininos e dez sobrenomes, com posição e frequência.
- Indicador de carregamento, mensagens de erro e opção para repetir a consulta que falhou.
- Cache em memória das localidades e dos rankings já consultados durante a execução.

## Como funciona

1. O aplicativo consulta a API de Localidades e apresenta os estados ou municípios no seletor.
2. Ao selecionar uma localidade, seu código IBGE é utilizado na consulta à API de Nomes.
3. Os resultados são apresentados em seções separadas para homens, mulheres e sobrenomes.

As requisições são realizadas em uma thread de trabalho para manter a interface responsiva.

## APIs utilizadas

| Consulta | Endpoint |
| --- | --- |
| Estados | `https://servicodados.ibge.gov.br/api/v1/localidades/estados` |
| Municípios | `https://servicodados.ibge.gov.br/api/v1/localidades/municipios` |
| Nomes masculinos | `https://servicodados.ibge.gov.br/api/v3/nomes/2022/localidade/{id}/ranking/nome?sexo=M` |
| Nomes femininos | `https://servicodados.ibge.gov.br/api/v3/nomes/2022/localidade/{id}/ranking/nome?sexo=F` |
| Sobrenomes | `https://servicodados.ibge.gov.br/api/v3/nomes/2022/localidade/{id}/ranking/sobrenome` |

O campo `{id}` é substituído pelo código da localidade escolhida. Os subrecursos e filtros de ranking devem ser conferidos contra a resposta atual do IBGE durante o teste em dispositivo.

## Arquitetura do projeto

O código está organizado em camadas:

```text
app/src/main/java/br/com/ibgedatainsights/
├── model/    Modelos de localidade, nome, frequência e rankings
├── service/  Requisições HTTP, leitura de JSON e cache em memória
└── ui/       Tela Android, seletores e apresentação dos resultados
```

O fluxo é: **interface → serviço → APIs do IBGE → modelos → interface**.

## Tecnologias e requisitos

- Kotlin e Android nativo
- Android Studio, Android SDK 35 e JDK 17
- Gradle Wrapper incluído no projeto
- Emulador ou dispositivo Android com acesso à internet

## Como executar

1. Descompacte o projeto e abra a pasta `IBGEDataInsightsKotlin` no Android Studio.
2. Configure o JDK 17 e instale o Android SDK 35, se necessário.
3. Sincronize o projeto com o Gradle usando o wrapper incluído.
4. Inicie um emulador ou conecte um dispositivo Android com internet.
5. Execute o aplicativo pelo botão **Run** do Android Studio.
6. Escolha **Estado** ou **Município**. Para municípios, digite o nome e toque em uma sugestão; para estados, selecione a localidade no menu.

## Fonte dos dados

Instituto Brasileiro de Geografia e Estatística (IBGE), Censo Demográfico 2022. Consulte a [documentação das APIs do IBGE](https://servicodados.ibge.gov.br/api/docs) e o portal [Nomes no Brasil](https://censo2022.ibge.gov.br/nomes/).

