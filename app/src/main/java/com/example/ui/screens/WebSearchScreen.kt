package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UserSettings
import com.example.ui.WebSearchUiModel
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAiraColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WebSearchScreen(
  settings: UserSettings,
  searchState: WebSearchUiModel,
  isSearchConfigured: Boolean,
  onQueryChange: (String) -> Unit,
  onRunSearch: () -> Unit,
  onSaveToHistory: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val airaColors = LocalAiraColors.current

  val suggestedTopics = listOf(
    "Latest AI news",
    "ISRO upcoming missions",
    "Android Jetpack Compose updates",
    "Renewable energy trends 2026",
  )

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
              text = "Web Search & Grounding",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Google Search verified sources separated from AI summary",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(16.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.TravelExplore,
                contentDescription = null,
                tint = CyanPulse,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Live Google Search Grounding",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = (if (isSearchConfigured) EmeraldSuccess else MaterialTheme.colorScheme.error).copy(alpha = 0.16f),
              ) {
                Text(
                  text = if (isSearchConfigured) "Operational" else "Unavailable",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSearchConfigured) EmeraldSuccess else MaterialTheme.colorScheme.error,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            OutlinedTextField(
              value = searchState.query,
              onValueChange = onQueryChange,
              placeholder = { Text("Search current events, facts, prices, or research…") },
              singleLine = false,
              minLines = 2,
              maxLines = 4,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("web_search_input"),
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              suggestedTopics.forEach { topic ->
                AssistChip(
                  onClick = {
                    onQueryChange(topic)
                  },
                  label = { Text(topic, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            if (!searchState.errorMessage.isNullOrBlank()) {
              Text(
                text = searchState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            GradientActionButton(
              text = if (searchState.isSearching) "Searching the Web…" else "Search & Summarize",
              onClick = onRunSearch,
              enabled = isSearchConfigured && !searchState.isSearching,
              leadingIcon = {
                if (searchState.isSearching) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("web_search_button"),
            )
          }
        }

        // Section 1: Verified Web Sources & Dates (Explicitly separated from AI summary)
        if (searchState.sources.isNotEmpty() || searchState.searchQueries.isNotEmpty()) {
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Verified,
                  contentDescription = null,
                  tint = EmeraldSuccess,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Verified Web Sources (${searchState.sources.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = EmeraldSuccess,
                )
              }

              if (searchState.searchQueries.isNotEmpty()) {
                Text(
                  text = "Search queries: ${searchState.searchQueries.joinToString(" · ")}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              searchState.sources.forEach { source ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(source.url))
                        context.startActivity(intent)
                      }
                    },
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = source.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "${source.domain} · ${source.retrievedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                      contentDescription = "Open source link",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // Section 2: AI-Generated Explanation & Summary
        if (searchState.answerText.isNotBlank()) {
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "${settings.assistantName} AI Summary",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyanPulse,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { clipboardManager.setText(AnnotatedString(searchState.answerText)) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy summary")
                }
                IconButton(
                  onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, searchState.answerText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Search Summary"))
                  },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = "Share summary")
                }
                if (settings.saveHistoryEnabled) {
                  IconButton(
                    onClick = onSaveToHistory,
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save search to history")
                  }
                }
              }

              FormattedMessageText(
                text = searchState.answerText,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}
