# Controle LG (infravermelho)

App Android que usa o emissor IR do celular (RedMagic 11 Pro) para controlar TVs LG não-smart.
Protocolo NEC, 38 kHz, endereço LG 0x04 (códigos 0x20DF....).

## Gerar o APK sem instalar nada (GitHub Actions)
1. Crie um repositório no GitHub e envie o conteúdo desta pasta (inclusive `.github/`).
2. Aba **Actions** → workflow **Gerar APK** roda sozinho a cada push (ou clique em *Run workflow*).
3. Ao terminar, baixe o artefato **ControleLG-apk** (zip com `app-debug.apk`).
4. No celular, abra o APK e permita "instalar apps desconhecidos" para o navegador/gerenciador de arquivos.

## Ou pelo Android Studio
Abra a pasta → aguarde o Gradle sincronizar → Build › Build APK(s).

## Uso
Aponte o topo do celular (onde fica o emissor IR) para a TV, a até ~5 m.
Volume, canal e setas repetem enquanto o botão fica pressionado.

## Ajustes
Os códigos ficam em `app/src/main/java/com/arthur/lgcontrole/IrCodes.java`.
