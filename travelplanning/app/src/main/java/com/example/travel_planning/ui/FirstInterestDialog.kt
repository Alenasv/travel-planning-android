package com.example.travel_planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FirstInterestDialog(
    interests: List<String>?,
    onSave: (List<String>) -> Unit,
    onSkip: () -> Unit,
    onRetry: () -> Unit
) {
    var selection by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val selectedInterests = selection.filter { it in interests.orEmpty() }
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Что вам интересно?") },
        text = {
            when {
                interests == null -> CircularProgressIndicator()
                interests.isEmpty() -> Text("Не удалось загрузить интересы.")
                else -> FlowRow(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    interests.forEach { interest ->
                        val selected = interest in selection
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selection = ArrayList(
                                    if (selected) selection - interest else selection + interest
                                )
                            },
                            label = { Text(interest) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (interests?.isEmpty() == true) {
                TextButton(onClick = onRetry) { Text("Повторить") }
            } else {
                TextButton(
                    onClick = { onSave(selectedInterests) },
                    enabled = selectedInterests.isNotEmpty()
                ) { Text("Сохранить") }
            }
        },
        dismissButton = { TextButton(onClick = onSkip) { Text("Пропустить") } }
    )
}
