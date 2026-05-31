const MAX_MESSAGE_LENGTH = 500;
const MAX_RESPONSE_TOKENS = 220;

function json(res, status, body) {
  res.statusCode = status;
  res.setHeader("Content-Type", "application/json");
  res.end(JSON.stringify(body));
}

function clampText(value, maxLength) {
  return String(value || "").trim().slice(0, maxLength);
}

function buildPrompt(body) {
  const message = clampText(body.message, MAX_MESSAGE_LENGTH);
  const persona = clampText(body.persona, 80) || "Professional";
  const location = body.location || {};
  const units = body.units || {};
  const weather = body.weather || {};

  return [
    `User question: ${message}`,
    `Persona: ${persona}`,
    `Location: ${location.name || "Unknown"} (${location.latitude}, ${location.longitude})`,
    `Units: temperature ${units.temperature || "C"}, wind ${units.wind || "km/h"}`,
    `Weather JSON: ${JSON.stringify(weather).slice(0, 6000)}`,
    "",
    "Give practical weather-aware advice in 2-5 concise sentences.",
    "Allowed topics: clothing, activities, travel timing, running/exercise, hydration, sunscreen, and outdoor safety.",
    "Do not claim medical certainty. If severe weather, lightning, extreme heat/cold, smoke, or poor air quality is possible, recommend checking official local alerts."
  ].join("\n");
}

function extractGeminiText(data) {
  const parts = data?.candidates?.[0]?.content?.parts || [];
  return parts.map((part) => part.text || "").join("").trim();
}

module.exports = async function handler(req, res) {
  if (req.method !== "POST") {
    return json(res, 405, { error: "Method not allowed" });
  }

  const expectedToken = process.env.CLIMACAST_CLIENT_TOKEN;
  const providedToken = req.headers["x-climacast-token"];
  if (!expectedToken || providedToken !== expectedToken) {
    return json(res, 401, { error: "Unauthorized" });
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return json(res, 500, { error: "GEMINI_API_KEY is not configured" });
  }

  let requestBody;
  try {
    requestBody = typeof req.body === "string" ? JSON.parse(req.body || "{}") : (req.body || {});
  } catch {
    return json(res, 400, { error: "Invalid JSON body" });
  }
  const message = clampText(requestBody.message, MAX_MESSAGE_LENGTH);
  if (!message) {
    return json(res, 400, { error: "message is required" });
  }

  const model = process.env.GEMINI_MODEL || "gemini-2.5-flash-lite";
  const prompt = buildPrompt({ ...requestBody, message });
  const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;

  try {
    const geminiResponse = await fetch(geminiUrl, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": apiKey
      },
      body: JSON.stringify({
        systemInstruction: {
          parts: [
            {
              text: "You are ClimaCast AI, a careful weather assistant. Be useful, concise, and transparent when data is missing."
            }
          ]
        },
        contents: [
          {
            role: "user",
            parts: [{ text: prompt }]
          }
        ],
        generationConfig: {
          temperature: 0.7,
          maxOutputTokens: MAX_RESPONSE_TOKENS
        }
      })
    });

    const data = await geminiResponse.json();
    if (!geminiResponse.ok) {
      return json(res, 502, {
        error: "Gemini request failed",
        detail: data?.error?.message || "Unknown Gemini error"
      });
    }

    const answer = extractGeminiText(data);
    if (!answer) {
      return json(res, 502, { error: "Gemini returned an empty answer" });
    }

    return json(res, 200, {
      answer,
      model,
      fallback: false
    });
  } catch (error) {
    return json(res, 502, {
      error: "AI backend failed",
      detail: error instanceof Error ? error.message : "Unknown error"
    });
  }
};
