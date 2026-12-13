package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.LocalAiraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(
  settings: UserSettings,
  memoriesState: UiState<List<MemoryItem>>,
  onAddMemory: (String, MemoryCategory) -> Unit,
  onUpdateMemory: (String, String, MemoryCategory) -> Unit,
  onDeleteMemory: (String) -> Unit,
  onClearAllMemories: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<MemoryItem?>(null) }
  var showClearConfirm by remember { mutableStateOf(false) }
  val airaColors = LocalAiraColors.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        navigationIcon = {
          if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
              )
            }
          }
        },
        title = {
          Column {
            Text(
              text = "${settings.assistantName} Memory",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "User-approved preferences & facts",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          val hasItems = (memoriesState as? UiState.Success)?.data?.isNotEmpty() == true
          if (hasItems) {
            IconButton(
              onClick = { showClearConfirm = true },
              modifier = Modifier.testTag("clear_all_memories_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = "Clear all saved memories",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        modifier = Modifier.testTag("add_memory_button"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add memory")
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(airaColors.backdropBrush)
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .padding(horizontal = 16.dp),
      ) {
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(14.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = CyanPulse,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = if (settings.memoryEnabled) {
                "Memory is active. Only items you explicitly approve are saved and shared with ${settings.assistantName}."
              } else {
                "Memory is currently paused in Privacy Settings. Saved items are kept safely without influencing replies."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (memoriesState) {
          is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          is UiState.Error -> {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = memoriesState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
          is UiState.Success -> {
            val memories = memoriesState.data
            if (memories.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(24.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp),
                  )
                  Spacer(modifier = Modifier.height(14.dp))
                  Text(
                    text = "No saved memories yet",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Share preferences in chat or tap + to teach ${settings.assistantName} how you prefer answers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            } else {
              LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
              ) {
                items(memories, key = { it.id }) { item ->
                  MemoryItemCard(
                    item = item,
                    onEdit = { editingItem = item },
                    onDelete = { onDeleteMemory(item.id) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    MemoryEditDialog(
      title = "Add Personal Memory",
      initialContent = "",
      initialCategory = MemoryCategory.PREFERENCE,
      onDismiss = { showAddDialog = false },
      onConfirm = { content, category ->
        onAddMemory(content, category)
        showAddDialog = false
      },
    )
  }

  editingItem?.let { item ->
    MemoryEditDialog(
      title = "Edit Memory",
      initialContent = item.content,
      initialCategory = item.categoryEnum,
      onDismiss = { editingItem = null },
      onConfirm = { content, category ->
        onUpdateMemory(item.id, content, category)
        editingItem = null
      },
    )
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Delete all memories?") },
      text = {
        Text("This permanently removes all saved personal preferences from your cloud account.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onClearAllMemories()
            showClearConfirm = false
          }
        ) {
          Text("Delete All", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MemoryItemCard(
  item: MemoryItem,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("memory_item_card"),
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = item.categoryEnum.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Edit memory",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "Delete memory",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = item.content,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun MemoryEditDialog(
  title: String,
  initialContent: String,
  initialCategory: MemoryCategory,
  onDismiss: () -> Unit,
  onConfirm: (String, MemoryCategory) -> Unit,
) {
  var content by remember { mutableStateOf(initialContent) }
  var category by remember { mutableStateOf(initialCategory) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = content,
          onValueChange = { if (it.length <= 500) content = it },
          label = { Text("What should AIRA remember?") },
          placeholder = { Text("e.g., Explain technical topics with real-world analogies") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_content_input"),
        )
        Text(
          text = "Category",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          MemoryCategory.entries.take(2).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.weight(1f),
            )
          }
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          MemoryCategory.entries.drop(2).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    },
    confirmButton = {
      OutlinedButton(
        onClick = { onConfirm(content.trim(), category) },
        enabled = content.isNotBlank(),
        modifier = Modifier.testTag("save_memory_confirm_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
