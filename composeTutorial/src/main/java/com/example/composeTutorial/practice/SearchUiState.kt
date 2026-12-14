package com.example.composeTutorial.practice

data class SearchUiState(
    val isLoading: Boolean = false,
    val items: List<String> = emptyList(),
    val error: String? = null
)
