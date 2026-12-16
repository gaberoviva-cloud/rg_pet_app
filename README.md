# RG do Pet — app Android (Capacitor)

Mesmo app web (pasta `www/`, v1.7.0) dentro de uma casca nativa
Android via Capacitor. O APK é compilado na nuvem pelo GitHub Actions —
não precisa de PC.

## Como gerar o APK pelo celular

1. Crie um repositório novo no GitHub (ex.: `rg_pet_app`) e suba **todo o
   conteúdo desta pasta** (incluindo a pasta oculta `.github`).
2. Ao subir na branch `main`, o workflow **Build APK** roda sozinho
   (aba **Actions** do repositório). Também dá pra rodar na mão em
   Actions → Build APK → Run workflow.
3. Quando terminar (ícone verde), baixe o `rg-do-pet.apk` da release
   **apk-latest** (ou o artefato **rg-do-pet-apk** da execução).
4. Instale o APK no celular (o Android vai pedir permissão para instalar
   de fontes desconhecidas na primeira vez).

## Atualizar o app depois

Edite os arquivos em `www/` (o `index.html` é o app), suba a alteração e
o Actions gera um APK novo. Para o Android aceitar como atualização (e não
app separado), mantenha o mesmo `appId` em `capacitor.config.json`.

## Observações

- Este APK é de **debug**: instala e funciona normalmente, mas não serve
  para publicar na Play Store. Para a loja, o passo seguinte é gerar um
  AAB assinado com uma chave própria (guardar a chave como senha).
- Os dados do pet ficam no aparelho (IndexedDB da WebView). Antes de
  trocar de versão, exporte o backup JSON dentro do próprio app.
- O service worker do PWA não roda dentro do APK (guard no `index.html`),
  para nunca prender o app numa versão velha.
- A v1.7.0 adiciona foto da carteirinha/etiqueta em cada dose (catálogo
  e personalizada, comprimida para ~900px, miniatura tocável na lista e
  no histórico de doses, com editar/excluir dose), peso com evolução por
  ano (pesagens por pet em Meus Pets, gráfico SVG com seletor de ano,
  lista editável, peso do cadastro sincronizado com a pesagem mais
  recente; peso antigo vira a primeira pesagem na migração) e popup
  interno de acompanhamento a cada 30 dias sem pesagem ("agora não"
  adia 7 dias, um pet por abertura, o mais atrasado). Backup passa ao
  formato v4 (foto das doses e pesagens); backups v1–v3 continuam
  importando. O PDF de uma folha indica doses com foto e a evolução
  do peso.
- A v1.6.5 corrige a foto do pet deslocada na captura do cartão
  (PNG/PDF): posição explícita em px, sem `translate(-50%,-50%)`,
  que o html2canvas ignorava. A v1.6.4 trouxe as molduras aprovadas pelo Gabriel (arte em PNG
  transparente gerada no GPT, embutida em base64 no app): gato com
  orelhas rosa e bigode curvado, cachorro com orelhas marrons dobradas,
  coleira vermelha e plaquinha dourada, foto centrada no elo sem pular
  ao trocar de espécie, também no mini-RG do onboarding. O ícone é a
  imagem original do primeiro ícone do projeto recolorida em dourado
  sobre verde-petróleo, igual no lançador (vetor traçado da máscara
  original) e no cabeçalho.
- A v1.6.3 corrige a moldura seguindo a referência do Gemini: anel dourado
  fino, orelhas do gato inteiras fora/acima do elo com a base escondida
  atrás dele (ponta arredondada, interna rosa, tufo e bigode fino),
  orelhas do cachorro compridas em gota caindo dos lados do topo com
  dobra, faixinha rosada e guizo pendurado por argolinha. O ícone volta
  à composição do primeiro ícone do projeto (círculo aberto, cachorro e
  gato em linha fina elegante), em dourado sobre verde-petróleo escuro,
  igual no lançador e no cabeçalho.
- A v1.6.2 ajusta a moldura: orelhas do cachorro nascendo acima do elo
  dourado e caindo para fora dos lados (guizo mantido), orelhas do gato
  com a ponta mais arredondada. O ícone oficial vira o coração em linha
  dourada com gato e cachorro se olhando e patinha embaixo, sobre fundo
  verde-petróleo escuro, igual no lançador e no cabeçalho do app.
- A v1.6.1 refaz a moldura da foto do RG como peça única no estilo da
  referência do Gabriel: anel dourado, orelhas por fora do topo do anel
  (cachorro com orelhas marrons caídas e guizo dourado na base, gato com
  orelhas pontudas douradas/rosa e bigode fino de 3 fios, outro animal com
  orelhinhas redondas e patinha na base), simétricas e sem tampar a foto.
  O ícone vira cachorro e gato minimalistas só de linha, brancos sobre o
  roxo do app, igual no lançador e no cabeçalho.
- A v1.6.0 corrige as orelhas para trás do círculo da foto (simétricas,
  sem tampar a foto), troca o ícone do lançador pela identidade do app
  (quadrado roxo com patinha branca), adiciona a espécie "Outro" com
  campo livre (coelho, calopsita, tartaruga…) e vacina personalizada
  fora da lista, com data de aplicação e validade informadas pelo tutor
  (entra no widget, nas notificações, no verso do RG e no PDF).
  Backup passa ao formato v3; backups v1 e v2 continuam importando.
- A v1.5.0 trouxe multi-pet completo, várias notas por pet, corte de foto de
  perfil, PNG direto na galeria, PDF e backup direto em Downloads, PDF em
  formato de currículo do animal. Lembretes de vacina todos os
  dias às 12:30 e às 19:30 quando houver vacina vencendo em até 45 dias,
  atrasada ou sem registro, considerando todos os pets.

