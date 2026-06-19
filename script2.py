import os

dir_provider = "/data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/data/llm/provider"

providers_to_rewrite = [
    ("GroqProvider", "Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile", "true"),
    ("OpenRouterProvider", "OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "anthropic/claude-3-haiku", "true"),
    ("HuggingFaceProvider", "HuggingFace", "https://api-inference.huggingface.co/models/mistralai/Mixtral-8x7B-Instruct-v0.1/v1/chat/completions", "mistralai/Mixtral-8x7B-Instruct-v0.1", "true"),
    ("LLM7Provider", "LLM7.io", "https://api.llm7.io/v1/chat/completions", "gpt-oss", "false"),
    ("PollinationsTextProvider", "Pollinations Text", "https://text.pollinations.ai/openai/chat/completions", "pollinations", "false"),
]

for class_name, name, url, model, needs_key in providers_to_rewrite:
    content = f"""package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class {class_name}(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = {{ null }}
) : OpenAICompatProvider(
    engine = engine,
    providerName = "{name}",
    providerBaseUrl = "{url}",
    defaultModel = "{model}",
    requiresKey = {needs_key},
    apiKeyProvider = apiKeyProvider
)
"""
    with open(os.path.join(dir_provider, f"{class_name}.kt"), "w") as f:
        f.write(content)

gemini_path = os.path.join(dir_provider, "GeminiProvider.kt")
with open(gemini_path, "r") as f:
    gemini_content = f.read()

gemini_content = gemini_content.replace(
    "import io.ktor.client.HttpClient\n",
    "import io.ktor.client.HttpClient\nimport io.ktor.client.engine.HttpClientEngine\nimport io.ktor.client.plugins.contentnegotiation.ContentNegotiation\nimport io.ktor.serialization.kotlinx.json.json\nimport kotlinx.serialization.json.Json\n"
)
gemini_content = gemini_content.replace(
    "class GeminiProvider(\n    private val httpClient: HttpClient,",
    "class GeminiProvider(\n    engine: HttpClientEngine,"
)
gemini_content = gemini_content.replace(
    "override val config: ProviderConfig =",
    """private val httpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    override val config: ProviderConfig ="""
)

with open(gemini_path, "w") as f:
    f.write(gemini_content)

