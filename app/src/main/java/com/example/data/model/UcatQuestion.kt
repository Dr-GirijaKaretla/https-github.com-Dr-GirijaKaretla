package com.example.data.model

enum class UcatSection(val displayName: String, val description: String) {
    VERBAL_REASONING(
        "Verbal Reasoning",
        "Assesses the ability to critically evaluate information presented in a written format."
    ),
    DECISION_MAKING(
        "Decision Making",
        "Assesses the ability to apply logic to make decisions, analyze data and evaluate arguments."
    ),
    QUANTITATIVE_REASONING(
        "Quantitative Reasoning",
        "Assesses the ability to critically evaluate information presented in a numerical format."
    ),
    ABSTRACT_REASONING(
        "Abstract Reasoning",
        "Assesses the ability to identify patterns amongst abstract shapes and relationships."
    ),
    SITUATIONAL_JUDGEMENT(
        "Situational Judgement",
        "Assesses responses to real-world situations, clinical scenarios, and medical integrity."
    )
}

data class UcatQuestion(
    val id: String,
    val section: UcatSection,
    val passage: String? = null,          // Reading passage or clinical context scenario
    val questionText: String,             // The actual question
    val options: List<String>,             // List of possible answers (A, B, C, D)
    val correctOptionIndex: Int,          // 0-based index of correct option
    val explanation: String,              // Explanations for answers
    val infoTable: List<List<String>>? = null, // Numerical tables or grid representations for Quantitative Reasoning
    val abstractPatternId: String? = null // For AR drawing: e.g. "set_a_even_sides", "set_b_odd_circles", etc.
)
