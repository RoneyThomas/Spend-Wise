/*
 * Module: AddExpenseScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Expense and income creation screen supporting manual Material 3 OutlinedTextField entry,
 *     a Material 3 DatePickerDialog, and Gemini AI receipt scanning via camera (FileProvider)
 *     or gallery image selection to auto-populate transaction fields.
 *
 * External Sources / References:
 *     - Material 3 DatePickerDialog & TextFields: https://developer.android.com/develop/ui/compose/components/datepickers
 *     - AndroidX FileProvider & ActivityResultContracts: https://developer.android.com/training/secure-file-sharing/setup-sharing
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Add Expense form UI.
 *     - 2026-12-12 (ClaireTingting): Integrated camera/gallery Gemini AI receipt scanning.
 *     - 2026-12-13 (Roney Thomas): Upgraded to M3 TopAppBar, unified OutlinedTextFields,
 *                                  UTC DatePickerDialog, IME padding, and dynamic currency symbol.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.roneythomas.spendwise.ai.ReceiptAnalyzer
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.ui.components.SpendWiseDropdownField
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Full-screen form for logging a new expense or income entry, with optional AI receipt
 * scanning via camera or photo gallery and calendar date picking.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    onClose: () -> Unit,
    onSave: (
        amount: Double,
        category: String,
        date: String,
        notes: String,
        receiptLabel: String,
        merchant: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Groceries") }
    val dateFormatter = remember {
        SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            isLenient = false
        }
    }
    // Format Material 3 DatePicker UTC midnight timestamps without local timezone day-shift.
    val utcDateFormatter = remember {
        SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    var dateText by remember { mutableStateOf(dateFormatter.format(Date())) }
    var showDatePicker by remember { mutableStateOf(false) }

    var dateError by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var receiptStatus by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val receiptAnalyzer = remember { ReceiptAnalyzer() }

    var isAnalyzing by remember { mutableStateOf(false) }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var merchantText by remember { mutableStateOf("") }
    var cameraImageUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun analyzeReceiptImage(
        uri: Uri,
        fallbackMimeType: String? = null,
        temporaryFile: Boolean = false,
    ) {
        if (isAnalyzing) return

        isAnalyzing = true
        receiptError = null
        receiptStatus = "Analyzing receipt..."

        coroutineScope.launch {
            try {
                val (imageBytes, mimeType) = withContext(Dispatchers.IO) {
                    val type = context.contentResolver.getType(uri)
                        ?: fallbackMimeType
                        ?: throw IllegalStateException("Unable to determine image format.")

                    require(type in listOf("image/jpeg", "image/png")) {
                        "Please select a JPG or PNG image."
                    }

                    val bytes = context.contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read the receipt image.")

                    Pair(bytes, type)
                }

                val result = receiptAnalyzer.analyzeReceipt(
                    imageBytes = imageBytes,
                    mimeType = mimeType,
                )

                if (
                    result.merchant == null &&
                    result.amount == null &&
                    result.category == null &&
                    result.date == null &&
                    result.notes == null
                ) {
                    receiptStatus = null
                    receiptError = "No valid receipt information detected."
                } else {
                    merchantText = result.merchant.orEmpty()
                    amountText = result.amount?.let {
                        String.format(Locale.US, "%.2f", it)
                    }.orEmpty()
                    result.category?.let { selectedCategory = it }
                    result.date?.let { raw ->
                        val parts = raw.split("-")
                        if (parts.size == 3) {
                            dateText = "${parts[1]}/${parts[2]}/${parts[0]}"
                        }
                    }
                    dateError = false
                    notesText = result.notes.orEmpty()
                    amountError = false
                    receiptStatus = "Receipt analyzed successfully."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                receiptStatus = null
                receiptError = e.message ?: "Receipt analysis failed."
            } finally {
                if (temporaryFile) {
                    runCatching { context.contentResolver.delete(uri, null, null) }
                }
                isAnalyzing = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            analyzeReceiptImage(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val imageUri = cameraImageUri?.let { Uri.parse(it) }
        if (success && imageUri != null) {
            analyzeReceiptImage(
                uri = imageUri,
                fallbackMimeType = "image/jpeg",
                temporaryFile = true,
            )
        } else if (imageUri != null) {
            runCatching { context.contentResolver.delete(imageUri, null, null) }
        }
        cameraImageUri = null
    }

    fun launchReceiptCamera() {
        if (isAnalyzing) return
        receiptError = null
        try {
            val receiptDirectory = File(context.cacheDir, "receipts")
            receiptDirectory.mkdirs()
            val imageFile = File.createTempFile("receipt_", ".jpg", receiptDirectory)
            val imageUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile,
            )
            cameraImageUri = imageUri.toString()
            cameraLauncher.launch(imageUri)
        } catch (e: Exception) {
            cameraImageUri?.let {
                runCatching { context.contentResolver.delete(Uri.parse(it), null, null) }
            }
            cameraImageUri = null
            receiptError = e.message ?: "Unable to open the camera."
        }
    }

    fun submitForm() {
        val parsed = amountText.replace(",", "").toDoubleOrNull()
        val parsedDate = runCatching {
            val input = dateText.trim()
            val date = dateFormatter.parse(input)
            if (date != null && dateFormatter.format(date) == input) date else null
        }.getOrNull()

        amountError = parsed == null || !parsed.isFinite() || parsed <= 0.0
        dateError = parsedDate == null

        if (!amountError && !dateError && parsed != null && parsedDate != null) {
            onSave(
                parsed,
                selectedCategory,
                dateFormatter.format(parsedDate),
                notesText.trim(),
                receiptStatus ?: "Not attached",
                merchantText.trim(),
            )
        }
    }

    val extendedColors = SpendWiseThemeTokens.extendedColors
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outline

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    )

    if (showDatePicker) {
        val initialMillis = remember(dateText) {
            runCatching { utcDateFormatter.parse(dateText.trim())?.time }.getOrNull()
                ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateText = utcDateFormatter.format(Date(millis))
                            dateError = false
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .displayCutoutPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Add Expense",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                )
            },
            actions = {
                Button(
                    onClick = ::submitForm,
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .padding(end = SpendWiseSpacing.md)
                        .heightIn(min = 40.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(
                        horizontal = SpendWiseSpacing.lg,
                        vertical = SpendWiseSpacing.sm,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpendWiseSpacing.lg)
                .padding(top = SpendWiseSpacing.sm, bottom = SpendWiseSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
        ) {
            // 1. Receipt Attachment Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .drawBehind {
                        drawRoundRect(
                            color = outlineColor,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                            ),
                        )
                    }
                    .padding(SpendWiseSpacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clearAndSetSemantics {},
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SpendWiseIcons.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Receipt Attachment",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = receiptStatus ?: "Scan or upload a JPG/PNG to auto-fill details",
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isAnalyzing -> primaryColor
                                    receiptStatus != null -> extendedColors.success
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    if (isAnalyzing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Gemini AI is analyzing your receipt...",
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryColor,
                            )
                        }
                    }

                    receiptError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = errorColor,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                    ) {
                        FilledTonalButton(
                            onClick = { launchReceiptCamera() },
                            enabled = !isAnalyzing,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.lg,
                                vertical = SpendWiseSpacing.sm,
                            ),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        ) {
                            Icon(
                                imageVector = SpendWiseIcons.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                            Text(
                                text = "Scan Receipt",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            enabled = !isAnalyzing,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.lg,
                                vertical = SpendWiseSpacing.sm,
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            Icon(
                                imageVector = SpendWiseIcons.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                            Text(
                                text = "Pick from Gallery",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // 2. Expense Details Form (Unified Material 3 OutlinedTextFields)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    ) {
                        Text(
                            text = "Expense Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "* Required",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Merchant
                    OutlinedTextField(
                        value = merchantText,
                        onValueChange = { merchantText = it },
                        singleLine = true,
                        label = { Text("Merchant") },
                        placeholder = { Text("e.g., Whole Foods Market") },
                        supportingText = { Text("Store or business name") },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Amount *
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) {
                                amountText = input
                                amountError = false
                            }
                        },
                        singleLine = true,
                        isError = amountError,
                        label = { Text("Amount *") },
                        placeholder = { Text("0.00") },
                        prefix = {
                            Text(
                                text = SpendWiseThemeTokens.currency.symbol,
                                style = MaterialTheme.typography.bodyLarge.tabularNums(),
                            )
                        },
                        supportingText = {
                            Text(
                                text = if (amountError) {
                                    "Enter a valid amount greater than 0"
                                } else {
                                    "Total transaction amount"
                                },
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.tabularNums(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Category *
                    SpendWiseDropdownField(
                        label = "Category *",
                        value = selectedCategory,
                        options = SpendWiseSampleData.categories,
                        helperText = "Choose the expense classification",
                        onOptionSelected = { selectedCategory = it },
                    )

                    // Date with Material 3 DatePickerDialog trigger
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = {
                            dateText = it
                            dateError = false
                        },
                        singleLine = true,
                        isError = dateError,
                        label = { Text("Date *") },
                        placeholder = { Text("MM/DD/YYYY") },
                        supportingText = {
                            Text(
                                text = if (dateError) {
                                    "Enter a valid date (MM/DD/YYYY) or tap the calendar"
                                } else {
                                    "Format: MM/DD/YYYY"
                                },
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = SpendWiseIcons.CalendarMonth,
                                    contentDescription = "Select date from calendar",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.tabularNums(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Notes
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { if (it.length <= 280) notesText = it },
                        minLines = 3,
                        maxLines = 5,
                        label = { Text("Notes") },
                        placeholder = { Text("Optional merchant or item details") },
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Optional details")
                                Text(
                                    text = "${notesText.length} / 280",
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Android Studio Compose Preview for [AddExpenseScreen]. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun AddExpenseScreenPreview() {
    SpendWiseTheme {
        AddExpenseScreen(
            onClose = {},
            onSave = { _, _, _, _, _, _ -> },
        )
    }
}
