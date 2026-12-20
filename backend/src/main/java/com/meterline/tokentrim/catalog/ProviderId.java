package com.meterline.tokentrim.catalog;

public enum ProviderId {
    OPENAI("OpenAI"),
    ANTHROPIC("Anthropic"),
    GOOGLE("Google Gemini"),
    MISTRAL("Mistral"),
    DEEPSEEK("DeepSeek"),
    TOGETHER("Together AI (Open-Weight)");

    private final String displayName;

    ProviderId(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
