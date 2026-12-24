// Kz Launcher: IA na nuvem sem chave no app.
// A chave do Gemini fica no Cloudflare como segredo GEMINI_API_KEY (nunca no código nem no app).
// O app manda o mesmo corpo que mandaria ao Gemini, com o campo "model" a mais.

const ALLOWED_MODELS = new Set([
  "gemma-3-1b-it",
  "gemma-3-4b-it",
  "gemma-3-12b-it",
  "gemma-3-27b-it",
]);
const MAX_BODY_CHARS = 20000;
const MAX_OUTPUT_TOKENS = 400;

export default {
  async fetch(request, env) {
    if (request.method !== "POST") {
      return new Response("Use POST.", { status: 405 });
    }
    if (!env.GEMINI_API_KEY) {
      return new Response("Servidor sem chave configurada.", { status: 500 });
    }

    const raw = await request.text();
    if (raw.length > MAX_BODY_CHARS) {
      return new Response("Pedido grande demais.", { status: 413 });
    }

    let body;
    try {
      body = JSON.parse(raw);
    } catch {
      return new Response("JSON inválido.", { status: 400 });
    }

    const model = body.model;
    delete body.model;
    if (!ALLOWED_MODELS.has(model)) {
      return new Response("Modelo não permitido.", { status: 400 });
    }

    body.generationConfig = {
      ...(body.generationConfig || {}),
      maxOutputTokens: Math.min(
        MAX_OUTPUT_TOKENS,
        body.generationConfig?.maxOutputTokens ?? MAX_OUTPUT_TOKENS
      ),
    };

    const upstream = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY,
        },
        body: JSON.stringify(body),
      }
    );

    return new Response(await upstream.text(), {
      status: upstream.status,
      headers: { "Content-Type": "application/json" },
    });
  },
};
