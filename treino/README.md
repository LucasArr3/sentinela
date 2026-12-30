# App de treino (Android e Wear OS)

- `shared/`: ficha, regras (rodízio A-D, escala 24x72) e junção de dados. Tem testes.
- `comum/`: dados, descanso e sincronização, usados pelos dois.
- `mobile/`: app do celular.
- `wear/`: app do relógio.

O GitHub Actions compila e publica o APK na versão `treino-latest`.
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
- No celular: imagens do treino para postar, em oito modelos e três formatos.
