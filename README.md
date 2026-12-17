# Sem Shorts

App Android que bloqueia YouTube Shorts, Instagram Reels, TikTok e Kwai.
Cada vez que você tenta abrir um vídeo curto, o celular fica travado por uma tela de bloqueio:
10 s na 1ª tentativa, 11 s na 2ª, 12 s na 3ª... até no máximo 5 min.

## Gerar o APK (pelo GitHub, sem instalar nada)
1. Crie um repositório novo no GitHub (pode ser privado) e envie esta pasta inteira
   (incluindo a pasta oculta `.github`).
2. Vá na aba **Actions**. O workflow "Gerar APK" roda sozinho (~3 min).
3. Abra a execução concluída, baixe o artefato **SemShorts-apk** (zip) e extraia o `app-debug.apk`.
4. Passe o APK pro celular e instale (permita "instalar apps desconhecidos").

Ou abra a pasta no Android Studio e use Run / Build APK.

## Ativar
1. Abra o app "Sem Shorts" e toque em "Ativar em Acessibilidade". Ligue o "Sem Shorts".
2. Android 13+: se estiver cinza, Configurações > Apps > Sem Shorts > menu ⋮ > "Permitir configurações restritas".
3. Desative a otimização de bateria do app (Xiaomi/Samsung/Motorola costumam matar serviços).
