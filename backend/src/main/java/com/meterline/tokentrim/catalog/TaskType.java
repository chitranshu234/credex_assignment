package com.meterline.tokentrim.catalog;

public enum TaskType {
    CHAT("Conversational Chat"),
    CLASSIFICATION_EXTRACTION("Classification & Extraction"),
    SUMMARISATION("Summarisation"),
    CODE_GENERATION("Code Generation"),
    RAG_QA("RAG & Document Q&A"),
    AGENTIC_MULTI_STEP("Agentic & Multi-Step");

    private final String label;

    TaskType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
