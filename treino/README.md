# App de treino (Android e Wear OS)

- `shared/`: ficha, regras (rodízio A-D, escala 24x72) e junção de dados. Tem testes.
- `comum/`: dados, descanso e sincronização, usados pelos dois.
- `mobile/`: app do celular.
- `wear/`: app do relógio.

O GitHub Actions compila a cada envio e só publica o APK em `treino-latest` quando a mensagem do commit tem `[publicar]`.
Segredos necessários: `TREINO_KEYSTORE_BASE64` e `TREINO_KEYSTORE_PASSWORD`.
A chave nunca entra no código.
- `mobile/src/main/assets/desenhos/`: figuras CC BY-SA 4.0 (ver CREDITOS.md).

## Instalar

- Celular: baixe `treino-celular.apk` no release `treino-latest`.
- Relógio: `treino-relogio.apk`, instalado por depuração sem fio. Use a mesma versão nos dois.
- Visual do descanso: escolha em Perfil → Descanso no relógio (ou nas opções do relógio). São 11 estilos, com tamanho, cor, negrito e formato da série à escolha.
- Estilos: Original, Compacto, Colorido, Destaque branco, Só a série, Anel das séries, Botões nas laterais, Limpo, Mostrador, Com a figura e Meia-lua.

## Para qualquer pessoa
- Instalação nova começa sem treino: o app faz 6 perguntas e sugere um programa (regras fixas, sem internet), ou a pessoa monta o seu.
- Biblioteca com cerca de 290 exercícios, com busca por nome, músculo ou aparelho.
- No relógio: cardio (corrida leve, caminhada ou bicicleta) com GPS, rota, zonas de batimento, pausa e início automático opcional.
- Ao terminar: foto ou arte para deslizar, texto, local, compartilhar, baixar imagem e salvar. Tudo aparece em Progresso → Histórico. Os números e gráficos ficam em Progresso → Evolução.
- Conta opcional (e-mail ou Google) pelo Firebase, plano gratuito: os dados voltam em outro celular. Fotos ficam só no celular; o arquivo de backup inclui as fotos.
- Ficha compacta (tocar edita, segurar arrasta) e bi-set: dois exercícios alternados, com descanso só no fim da volta.
- Histórico: corrigir uma série digitada errada e ver o caminho, o ritmo e cada km do cardio.
- Cardio fácil: ao abrir o relógio aparecem Musculação, Corrida, Caminhada e Bicicleta; no celular, os botões ficam na tela inicial e a gravação usa o GPS do aparelho.
- Antes de começar, o app mostra "Conectando GPS" e avisa quando o sinal está bom. O ritmo aparece depois de 100 m.
- Cor do app: prontas (inclui azul forte) ou qualquer outra, em Perfil.
- No celular: imagens do treino para postar, em vários modelos e três formatos.
- Um editor só para todos os estilos: a imagem ocupa a tela; dados e frase se arrastam nela, a foto é cortada, girada, clareada ou escurecida.
- Mapa das ruas (OpenStreetMap, gratuito) no histórico e nas imagens, em três estilos. Ao baixar o mapa, o servidor dele vê a região do percurso.
- Vídeo curto do percurso, gerado no próprio celular, para compartilhar ou baixar. Antes de gerar, dá para escolher os dados, arrastar os blocos, trocar o visual e a frase.
- Cada exercício tem passo a passo completo ou resumido, erros comuns e leitura em voz alta, com voz escolhida: Feminina, Masculina, Treinador (gravadas no ElevenLabs, funcionam sem internet) ou a do próprio celular. No treino, cada exercício pode ser falado sozinho ao chegar nele (🔊 no alto, ou Perfil → Treino). A ficha inicial de pernas agrupa quadríceps e depois posterior. Os textos não foram revisados por um profissional de educação física.
- Corrida pelo celular: voz a cada quilômetro, pausa automática opcional e calorias estimadas pelo peso. No relógio, vibra a cada quilômetro.
- Trocar treinos com o Claude: na ficha, "⋮ → Copiar treinos para o Claude" e depois "Colar treino do Claude".
- Primeira abertura: criar conta, entrar com Google ou usar sem conta.
- Celular e relógio juntos no cardio: começar em um mostra no outro; pausar e concluir também. Só um grava (o relógio, quando conectado).
