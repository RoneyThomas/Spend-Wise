package me.roneythomas.spendwise.ai

import org.junit.Assume.assumeTrue
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Performs dynamic receipt recognition tests using
 * user-provided images without predefined expected values.
 *
 * Supports JPEG and PNG images stored in the dynamic
 * test assets directory.
 */
@RunWith(AndroidJUnit4::class)
class DynamicReceiptTest {

    private val tag = "DynamicReceiptTest"
    private val assetFolder = "dynamic"

    /**
     * Determines the MIME type based on the image
     * file extension.
     *
     * @param fileName The name of the image file.
     * @return A supported MIME type or null.
     */
    private fun getMimeType(fileName: String): String? {

        return when (
            fileName.substringAfterLast(".", "").lowercase()
        ) {
            "jpg", "jpeg", "jfif" -> "image/jpeg"
            "png" -> "image/png"
            else -> null
        }
    }

    /**
     * Discovers all supported image files in the
     * dynamic test assets directory.
     *
     * @return A sorted list of supported image file names.
     */
    private fun discoverReceiptImages(): List<String> {

        // Retrieve the instrumentation test context.
        val context = InstrumentationRegistry
            .getInstrumentation().context

        // Retrieve all entries in the dynamic assets folder.
        val files = context.assets.list(assetFolder)
            ?: emptyArray()

        // Keep supported image files and sort by file name.
        return files
            .filter { getMimeType(it) != null }
            .sorted()
    }

    /**
     * Analyzes a single receipt image and displays
     * the extracted information without predefined
     * expected values.
     *
     * @param fileName The receipt image file name.
     * @return The total analysis time in milliseconds.
     */
    private suspend fun analyzeSingleReceipt(
        fileName: String
    ): Long {

        // Retrieve the instrumentation test context.
        val context = InstrumentationRegistry
            .getInstrumentation().context

        // Determine the image MIME type.
        val mimeType = getMimeType(fileName)
            ?: throw IllegalArgumentException(
                "Unsupported image format: $fileName"
            )

        // Read the image from the dynamic assets folder.
        val imageBytes = context.assets
            .open("$assetFolder/$fileName")
            .use { it.readBytes() }

        // Create the receipt analyzer.
        val analyzer = ReceiptAnalyzer()

        // Record the starting time.
        val startTime = SystemClock.elapsedRealtime()

        // Analyze the receipt using Gemini AI.
        val result = analyzer.analyzeReceipt(
            imageBytes = imageBytes,
            mimeType = mimeType
        )

        // Calculate the analysis duration.
        val elapsedTime =
            SystemClock.elapsedRealtime() - startTime

        // Display the extracted receipt information.
        Log.i(tag, "====================")
        Log.i(tag, "File: $fileName")
        Log.i(tag, "MIME Type: $mimeType")
        Log.i(tag, "Image Size: ${imageBytes.size} bytes")
        Log.i(tag, "Merchant: ${result.merchant}")
        Log.i(tag, "Amount: ${result.amount}")
        Log.i(tag, "Category: ${result.category}")
        Log.i(tag, "Date: ${result.date}")
        Log.i(tag, "Notes: ${result.notes}")
        Log.i(tag, "Analysis time: $elapsedTime ms")

        // Check whether any receipt information was extracted.
        val hasReceiptData =
            result.merchant != null ||
                    result.amount != null ||
                    result.category != null ||
                    result.date != null ||
                    result.notes != null

        if (hasReceiptData) {
            Log.i(tag, "Status: DATA EXTRACTED")
        } else {
            Log.w(tag, "Status: NO RECEIPT DATA DETECTED")
        }

        return elapsedTime
    }

    /**
     * Automatically discovers and analyzes all supported
     * images in the dynamic test assets directory.
     *
     * Continues processing remaining images when an
     * individual image fails and generates a batch summary.
     */
    @Test
    fun testDynamicReceipts() = runBlocking<Unit> {

        // Discover all supported receipt images.
        val files = discoverReceiptImages()

        // Skip the test when no local test images are available.
        assumeTrue(
            "No supported images found in assets/dynamic.",
            files.isNotEmpty()
        )

        // Initialize batch testing counters.
        var processedCount = 0
        var failedCount = 0
        var totalAnalysisTime = 0L

        val failedFiles = mutableListOf<String>()

        Log.i(tag, "===== DYNAMIC RECEIPT TEST STARTED =====")
        Log.i(tag, "Total images: ${files.size}")

        // Analyze each image independently.
        for (fileName in files) {

            try {

                val elapsedTime = analyzeSingleReceipt(fileName)

                processedCount++
                totalAnalysisTime += elapsedTime

            } catch (e: CancellationException) {

                // Preserve coroutine cancellation.
                throw e

            } catch (e: Exception) {

                // Record the failure and continue testing.
                failedCount++
                failedFiles.add(fileName)

                Log.e(
                    tag,
                    "Failed to process $fileName: ${e.message}"
                )
            }
        }

        // Calculate the average successful analysis time.
        val averageTime = if (processedCount > 0) {
            totalAnalysisTime.toDouble() / processedCount
        } else {
            0.0
        }

        // Display the batch testing summary.
        Log.i(tag, "===== BATCH TEST SUMMARY =====")
        Log.i(tag, "Total images: ${files.size}")
        Log.i(tag, "Processed images: $processedCount")
        Log.i(tag, "Failed images: $failedCount")
        Log.i(tag, "Total analysis time: $totalAnalysisTime ms")
        Log.i(tag, "Average analysis time: $averageTime ms")

        if (failedFiles.isNotEmpty()) {
            Log.w(
                tag,
                "Failed files: ${failedFiles.joinToString(", ")}"
            )
        }

        // Report execution failures after processing all images.
        assertTrue(
            "$failedCount image(s) failed to process.",
            failedCount == 0
        )
    }
}