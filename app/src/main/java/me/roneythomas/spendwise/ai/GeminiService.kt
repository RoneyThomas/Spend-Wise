package me.roneythomas.spendwise.ai

import android.util.Base64
import me.roneythomas.spendwise.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlin.random.Random

class GeminiService {
    // Read the API key from the local build configuration
    private val apiKey = BuildConfig.GEMINI_API_KEY

    // Configure the Gemini AI model
    private val modelName = "gemini-3.5-flash-lite"

    //Define the Gemini REST API endpoint
    private val apiUrl =
        "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"

    /**
     * Represents an unsuccessful Gemini API response.
     *
     * @param statusCode The HTTP response status code.
     */
    private class GeminiHttpException(
        val statusCode: Int
    ) : IllegalStateException(
        "Gemini API request failed (HTTP $statusCode)."
    )

    /**
     * Converts receipt image bytes into a Base64 string
     * for transmission to the Gemini API.
     *
     * @param imageBytes The original receipt image bytes.
     * @return The Base64-encoded image string.
     */
    private fun encodeImage(imageBytes: ByteArray): String {
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
    }

    /**
     * Builds a JSON request containing the receipt image
     * and the prompt for the Gemini API.
     *
     * @param imageBytes The original receipt image bytes.
     * @param mimeType The MIME type of the receipt image.
     * @param prompt Instructions for the AI model.
     * @return The JSON request body.
     */
    private fun buildRequestBody(
        imageBytes: ByteArray,
        mimeType: String,
        prompt: String
    ): JSONObject {

        // Convert the receipt image into Base64.
        val encodedImage = encodeImage(imageBytes)

        // Create the text part.
        val textPart = JSONObject()
            .put("text", prompt)

        // Create the image part.
        val imagePart = JSONObject()
            .put(
                "inlineData", JSONObject()
                    .put("mimeType", mimeType)
                    .put("data", encodedImage)
            )

        // Combine the text and image parts.
        val parts = JSONArray()
            .put(textPart)
            .put(imagePart)

        // Create the content object.
        val contents = JSONArray()
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )

        // Request a JSON-formatted response.
        val generationConfig = JSONObject()
            .put("responseMimeType", "application/json")

        // Return the complete JSON request.
        return JSONObject()
            .put("contents", contents)
            .put("generationConfig", generationConfig)
    }

    /**
     * Sends a receipt image and prompt to the Gemini API.
     * The network request runs on a background thread.
     *
     * @param imageBytes The original receipt image bytes.
     * @param mimeType The MIME type of the receipt image.
     * @param prompt Instructions for the AI model.
     * @return The raw JSON response from the Gemini API.
     */
    private suspend fun sendRequest(
        imageBytes: ByteArray,
        mimeType: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {

        // Validate the API key and image input.
        require(apiKey.isNotBlank()) {
            "Gemini API key is missing."
        }

        require(imageBytes.isNotEmpty()) {
            "Receipt image is empty."
        }

        require(mimeType in listOf("image/jpeg", "image/png")) {
            "Unsupported image format."
        }

        // Build the JSON request body.
        val requestBody = buildRequestBody(
            imageBytes,
            mimeType,
            prompt
        )

        // Establish the HTTP connection.
        val connection = URL(apiUrl)
            .openConnection() as HttpURLConnection

        try {
            // Configure the HTTP POST request.
            connection.requestMethod = "POST"
            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )
            connection.setRequestProperty(
                "x-goog-api-key",
                apiKey
            )

            connection.connectTimeout = 30000
            connection.readTimeout = 120000
            connection.doOutput = true

            // Send the JSON request to Gemini.
            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            // Check the HTTP response status.
            val responseCode = connection.responseCode

            if (responseCode in 200..299) {

                // Return the successful API response.
                connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }

            } else {

                // Report an unsuccessful API request.
                throw GeminiHttpException(responseCode)
            }

        } finally {

            // Release the network connection.
            connection.disconnect()
        }
    }

    /**
     * Extracts the generated text from the Gemini API response.
     *
     * @param response The raw JSON response from Gemini.
     * @return The generated receipt information as JSON text.
     */
    fun extractResponseText(response: String): String {

        // Convert the raw response into a JSON object.
        val responseJson = JSONObject(response)

        // Retrieve the candidates array.
        val candidates = responseJson.optJSONArray("candidates")
            ?: throw IllegalStateException(
                "No candidates returned by Gemini."
            )

        // Retrieve the first response candidate.
        val candidate = candidates.optJSONObject(0)
            ?: throw IllegalStateException(
                "No valid response candidate found."
            )

        // Check whether the model completed its response.
        val finishReason = candidate.optString("finishReason")

        if (finishReason.isNotEmpty() && finishReason != "STOP") {
            throw IllegalStateException(
                "Gemini response incomplete: $finishReason"
            )
        }

        // Retrieve the content object.
        val content = candidate.optJSONObject("content")
            ?: throw IllegalStateException(
                "No content returned by Gemini."
            )

        // Retrieve the parts array.
        val parts = content.optJSONArray("parts")
            ?: throw IllegalStateException(
                "No response parts found."
            )

        // Combine the generated text parts.
        val result = buildString {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue

                if (!part.optBoolean("thought", false)) {
                    append(part.optString("text", ""))
                }
            }
        }

        // Validate the extracted response.
        if (result.isBlank()) {
            throw IllegalStateException(
                "Gemini returned an empty response."
            )
        }

        return result.trim()
    }

    /**
     * Sends a request to Gemini with automatic retries
     * for temporary server errors.
     *
     * @param imageBytes The original receipt image bytes.
     * @param mimeType The MIME type of the receipt image.
     * @param prompt Instructions for the AI model.
     * @return The raw JSON response from the Gemini API.
     */
    suspend fun generateContent(
        imageBytes: ByteArray,
        mimeType: String,
        prompt: String
    ): String {

        val maxAttempts = 3
        var delayMillis = 2000L

        for (attempt in 1..maxAttempts) {

            try {
                // Send a single HTTP request.
                return sendRequest(
                    imageBytes = imageBytes,
                    mimeType = mimeType,
                    prompt = prompt
                )

            } catch (e: GeminiHttpException) {

                // Check whether the HTTP error is retryable.
                val isRetryable = e.statusCode in listOf(
                    502, 503, 504
                )

                // Stop retrying for permanent errors
                // or when the maximum attempts are reached.
                if (!isRetryable || attempt == maxAttempts) {
                    throw e
                }

                // Add random jitter to the retry delay.
                val jitter = Random.nextLong(0L, 1000L)
                val waitTime = delayMillis + jitter

                // Log the retry information.
                android.util.Log.w(
                    "GeminiService",
                    "Attempt $attempt failed (HTTP ${e.statusCode}). " +
                            "Retrying in $waitTime ms."
                )

                // Wait before sending the next request.
                delay(waitTime)

                // Increase the delay for the next retry.
                delayMillis *= 2
            }
        }

        throw IllegalStateException(
            "Gemini API request failed after all attempts."
        )
    }
}