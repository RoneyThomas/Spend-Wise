package me.roneythomas.spendwise.ai

/**
 * Represents the information extracted from a receipt
 * by the Gemini AI service.
 *
 * Null values indicate information that could not be
 * identified from the receipt.
 */
data class ReceiptData(
    val merchant: String? = null,
    val amount: Double? = null,
    val category: String? = null,
    val date: String? = null,
    val notes: String? = null
)