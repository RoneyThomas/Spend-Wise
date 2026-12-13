package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.ui.components.SpendWiseDropdownField
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.CircularProgressIndicator
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import me.roneythomas.spendwise.ai.ReceiptAnalyzer
import java.util.Locale
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.compose.runtime.saveable.rememberSaveable
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    onClose: () -> Unit,
    onSave: (
        amount: Double,
        category: String,
        date: String,
        notes: String,
        receiptLabel: String,
        merchant: String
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

    var dateText by remember {
        mutableStateOf(dateFormatter.format(Date()))
    }

    var dateError by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var receiptStatus by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf(false) }
    // Context and coroutine scope for receipt analysis.
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val receiptAnalyzer = remember { ReceiptAnalyzer() }

    // Receipt analysis states.
    var isAnalyzing by remember { mutableStateOf(false) }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var merchantText by remember { mutableStateOf("") }
    // Store the URI of the captured receipt image.
    var cameraImageUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // Analyze a receipt image from either Gallery or Camera.
    fun analyzeReceiptImage(
        uri: Uri,
        fallbackMimeType: String? = null,
        temporaryFile: Boolean = false
    ) {

        if (isAnalyzing) return

        isAnalyzing = true
        receiptError = null
        receiptStatus = "Analyzing receipt..."

        coroutineScope.launch {

            try {

                // Read the receipt image on a background thread.
                val (imageBytes, mimeType) = withContext(Dispatchers.IO) {

                    val type = context.contentResolver.getType(uri)
                        ?: fallbackMimeType
                        ?: throw IllegalStateException(
                            "Unable to determine image format."
                        )

                    require(type in listOf("image/jpeg", "image/png")) {
                        "Please select a JPG or PNG image."
                    }

                    val bytes = context.contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes() }
                        ?: throw IllegalStateException(
                            "Unable to read the receipt image."
                        )

                    Pair(bytes, type)
                }

                // Analyze the receipt using Gemini AI.
                val result = receiptAnalyzer.analyzeReceipt(
                    imageBytes = imageBytes,
                    mimeType = mimeType
                )

                // Check whether any receipt information was extracted.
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

                    // Auto-fill the expense form.
                    merchantText = result.merchant.orEmpty()

                    amountText = result.amount?.let {
                        String.format(Locale.US, "%.2f", it)
                    }.orEmpty()

                    result.category?.let {
                        selectedCategory = it
                    }

                    dateText = result.date?.let {
                        val parts = it.split("-")
                        "${parts[1]}/${parts[2]}/${parts[0]}"
                    }.orEmpty()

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

                // Remove the temporary camera image after analysis.
                if (temporaryFile) {
                    runCatching {
                        context.contentResolver.delete(uri, null, null)
                    }
                }

                isAnalyzing = false
            }
        }
    }

    // Select a receipt image from the device.
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            analyzeReceiptImage(uri)
        }
    }

    // Capture a full-resolution receipt image.
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->

        val imageUri = cameraImageUri?.let {
            Uri.parse(it)
        }

        if (success && imageUri != null) {

            // Analyze the captured receipt image.
            analyzeReceiptImage(
                uri = imageUri,
                fallbackMimeType = "image/jpeg",
                temporaryFile = true
            )

        } else if (imageUri != null) {

            // Remove the temporary file if capture is cancelled.
            runCatching {
                context.contentResolver.delete(imageUri, null, null)
            }
        }

        cameraImageUri = null
    }

    // Create a temporary image file and launch the camera.
    fun launchReceiptCamera() {

        if (isAnalyzing) return

        receiptError = null

        try {

            // Create the receipt cache directory.
            val receiptDirectory = File(
                context.cacheDir,
                "receipts"
            )

            receiptDirectory.mkdirs()

            // Create a temporary JPEG image file.
            val imageFile = File.createTempFile(
                "receipt_",
                ".jpg",
                receiptDirectory
            )

            // Generate a secure content URI.
            val imageUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            cameraImageUri = imageUri.toString()

            // Launch the system camera.
            cameraLauncher.launch(imageUri)

        } catch (e: Exception) {

            cameraImageUri?.let {
                runCatching {
                    context.contentResolver.delete(
                        Uri.parse(it), null, null
                    )
                }
            }

            cameraImageUri = null
            receiptError = e.message ?: "Unable to open the camera."
        }
    }

    val extendedColors = SpendWiseThemeTokens.extendedColors
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 104.dp),
    ) {
        // App Bar: "Add Expense" + button "Save" (primary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = SpendWiseSpacing.lg,
                    end = SpendWiseSpacing.lg,
                    top = SpendWiseSpacing.lg,
                    bottom = SpendWiseSpacing.md,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                )
                Text(
                    text = "Add Expense",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Button(
                onClick = {

                    val parsed = amountText
                        .replace(",", "")
                        .toDoubleOrNull()

                    val parsedDate = runCatching {
                        val input = dateText.trim()
                        val date = dateFormatter.parse(input)

                        if (date != null && dateFormatter.format(date) == input) {
                            date
                        } else {
                            null
                        }
                    }.getOrNull()

                    amountError = parsed == null ||
                            !parsed.isFinite() ||
                            parsed <= 0.0

                    dateError = parsedDate == null

                    if (!amountError && !dateError &&
                        parsed != null && parsedDate != null
                    ) {

                        onSave(
                            parsed,
                            selectedCategory,
                            dateFormatter.format(parsedDate),
                            notesText.trim(),
                            receiptStatus ?: "Not attached",
                            merchantText.trim()
                        )
                    }
                },
                enabled = !isAnalyzing,
                modifier = Modifier.height(40.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = SpendWiseSpacing.xl, vertical = 0.dp),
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
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
        ) {
            // 1. File Upload ("Receipt Attachment")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .drawBehind {
                        drawRoundRect(
                            color = outlineColor,
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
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
                                .background(MaterialTheme.colorScheme.primaryContainer),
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
                            )
                            Text(
                                text = receiptStatus ?: "Supports JPG and PNG images",
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isAnalyzing -> primaryColor
                                    receiptStatus != null -> extendedColors.success
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    // Display the loading indicator during AI analysis.
                    if (isAnalyzing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                SpendWiseSpacing.sm
                            )
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )

                            Text(
                                text = "Gemini AI is analyzing your receipt...",
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryColor
                            )
                        }
                    }

                    // Display the receipt analysis error.
                    receiptError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = errorColor
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                    ) {
                        Button(
                            onClick = { launchReceiptCamera() },
                            enabled = !isAnalyzing,
                            modifier = Modifier.height(40.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.lg,
                                vertical = 0.dp
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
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
                            modifier = Modifier.height(40.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.lg,
                                vertical = 0.dp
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

            // 2. Form ("New Expense")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "New Expense",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "*Required",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Merchant name extracted from the receipt.
                    AddExpenseOutlinedField(
                        label = "Merchant",
                        value = merchantText,
                        onValueChange = { merchantText = it },
                        placeholder = "Enter merchant name",
                        helperText = "Store or business name",
                    )

                    // Amount * (Filled M3 input with 2.dp primary bottom indicator)
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                        Text(
                            text = "Amount *",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (amountError) errorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val indicatorColor = if (amountError) errorColor else primaryColor
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .drawBehind {
                                    val strokeWidth = 2.dp.toPx()
                                    drawLine(
                                        color = indicatorColor,
                                        start = Offset(0f, size.height - strokeWidth / 2f),
                                        end = Offset(size.width, size.height - strokeWidth / 2f),
                                        strokeWidth = strokeWidth,
                                    )
                                }
                                .padding(horizontal = SpendWiseSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        ) {
                            Text(
                                text = "$",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (amountText.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        style = MaterialTheme.typography.bodyLarge.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() || it == '.' }) {
                                            amountText = input
                                            amountError = false
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = MaterialTheme.typography.bodyLarge.tabularNums()
                                        .copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Text(
                            text = if (amountError) {
                                "Please enter a valid amount greater than 0"
                            } else {
                                "Enter the total transaction amount"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (amountError) errorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Category *
                    SpendWiseDropdownField(
                        label = "Category *",
                        value = selectedCategory,
                        options = SpendWiseSampleData.categories,
                        helperText = "Choose the expense classification",
                        onOptionSelected = { selectedCategory = it },
                    )

                    // Date
                    AddExpenseOutlinedField(
                        label = "Date",
                        value = dateText,
                        onValueChange = {
                            dateText = it
                            dateError = false
                        },
                        placeholder = "MM/DD/YYYY",
                        helperText = "Enter the transaction date (MM/DD/YYYY)",
                        tabularNums = true,
                    )

                    if (dateError) {
                        Text(
                            text = "Please enter a valid date (MM/DD/YYYY).",
                            style = MaterialTheme.typography.bodySmall,
                            color = errorColor
                        )
                    }

                    // Notes (Textarea)
                    var notesFocused by remember { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 104.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (notesFocused) 1.5.dp else 1.dp,
                                    color = if (notesFocused) primaryColor else outlineColor,
                                    shape = MaterialTheme.shapes.extraSmall,
                                )
                                .padding(SpendWiseSpacing.lg),
                        ) {
                            if (notesText.isEmpty()) {
                                Text(
                                    text = "Whole Foods Market weekly haul",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = notesText,
                                onValueChange = { if (it.length <= 280) notesText = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { notesFocused = it.isFocused },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Optional merchant or item details",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${notesText.length} / 280",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddExpenseOutlinedField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    helperText: String,
    tabularNums: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val textStyle = if (tabularNums) {
        MaterialTheme.typography.bodyLarge.tabularNums()
    } else {
        MaterialTheme.typography.bodyLarge
    }

    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (focused) 1.5.dp else 1.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = MaterialTheme.shapes.extraSmall,
                )
                .padding(horizontal = SpendWiseSpacing.lg),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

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
