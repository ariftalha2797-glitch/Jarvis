const XML_ESCAPE = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&apos;" };
function escapeXml(value) {
  return String(value).replace(/[&<>"']/g, (character) => XML_ESCAPE[character]);
}
function jsonError(message, status = 400) {
  return new Response(JSON.stringify({ error: message }), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" }
  });
}
export default {
  async fetch(request, env) {
    if (request.method !== "POST") return jsonError("POST required", 405);
    if (!env.AZURE_SPEECH_KEY || !env.AZURE_SPEECH_REGION) {
      return jsonError("Speech service is not configured", 503);
    }
    let body;
    try { body = await request.json(); } catch { return jsonError("Invalid JSON body"); }
    const text = typeof body.text === "string" ? body.text.trim() : "";
    if (!text || text.length > 4000) return jsonError("Text must contain 1-4000 characters");

    const character = body.character === "jarvis" ? "jarvis" : "ultron";
    const voice = character === "jarvis" ? "tr-TR-Aydin:MAI-Voice-2.1" : "tr-TR-AhmetNeural";
    const escaped = escapeXml(text);
    const voiceBody = character === "jarvis"
      ? `<mstts:express-as style="serious"><prosody rate="-2%" pitch="-1%">${escaped}</prosody></mstts:express-as>`
      : `<prosody rate="-9%" pitch="-7%">${escaped}</prosody>`;
    const ssml = `<?xml version="1.0" encoding="UTF-8"?>
<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis"
  xmlns:mstts="http://www.w3.org/2001/mstts" xml:lang="tr-TR">
  <voice name="${voice}">${voiceBody}</voice>
</speak>`;

    const endpoint = `https://${env.AZURE_SPEECH_REGION}.tts.speech.microsoft.com/cognitiveservices/v1`;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Ocp-Apim-Subscription-Key": env.AZURE_SPEECH_KEY,
        "Content-Type": "application/ssml+xml",
        "X-Microsoft-OutputFormat": "audio-24khz-48kbitrate-mono-mp3",
        "User-Agent": "JarvisAndroid"
      },
      body: ssml
    });
    if (!response.ok) {
      const detail = (await response.text()).slice(0, 500);
      return jsonError(`Azure Speech error ${response.status}: ${detail}`, 502);
    }
    return new Response(response.body, {
      status: 200,
      headers: { "content-type": "audio/mpeg", "cache-control": "no-store", "x-content-type-options": "nosniff" }
    });
  }
};
