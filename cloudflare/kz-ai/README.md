# Kz AI (Cloudflare Worker)

Serve a IA na nuvem para quem não tem chave. A chave do Gemini fica só no Cloudflare.

## Publicar (uma vez)
1. Crie uma conta gratuita em cloudflare.com.
2. Em **Workers & Pages** > **Create** > **Worker**, dê um nome (ex.: `kz-ai`) e cole o conteúdo de `worker.js`. Deploy.
3. Em **Settings** > **Variables and Secrets**, adicione um **Secret** chamado `GEMINI_API_KEY` com a sua chave do Google AI Studio. Não mande essa chave no chat nem no código.
4. Copie a URL do Worker (ex.: `https://kz-ai.SEU-USUARIO.workers.dev`).
5. Coloque essa URL em `KzAiClient.WORKER_URL` (ZalithLauncher/.../rpl/KzAiClient.kt) e publique uma nova versão.

## Limite de uso (recomendado)
O Worker é público. Para evitar gasto, crie uma regra de **Rate limiting** no painel do Cloudflare (por IP, ex.: 20 pedidos por minuto).

## O que ele aceita
- Só POST, corpo até 20 000 caracteres.
- Só os modelos `gemma-3-*-it` listados no código.
- Máximo de 400 tokens de resposta.
