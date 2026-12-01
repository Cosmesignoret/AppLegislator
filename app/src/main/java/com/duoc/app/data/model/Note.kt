package com.duoc.app.data.model

/**
 * Nota tal como existe en el servidor. El id lo asigna el servidor (no hay id local).
 */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val legalReference: String,
    val dateText: String,
    val imageBase64: String? = null
)
