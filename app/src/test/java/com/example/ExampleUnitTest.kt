package com.example

import com.example.core.VoiceAssistantManager
import com.example.data.ai.GeminiAssistantRepository
import com.example.data.model.ConversationMode
import com.example.data.model.MemoryCategory
import com.example.data.model.PreferredLanguage
import com.example.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ExampleUnitTest {
  @Test
  fun `detectLanguageTag recognizes multilingual scripts accurately`() {
    assertEquals("hi", GeminiAssistantRepository.detectLanguageTag("नमस्ते, आज का मौसम कैसा है?"))
    assertEquals("bn", GeminiAssistantRepository.detectLanguageTag("আপনি কেমন আছেন?"))
    assertEquals("as", GeminiAssistantRepository.detectLanguageTag("অসমীয়া ভাষাত কওক ৰ"))
    assertEquals("ur", GeminiAssistantRepository.detectLanguageTag("آپ کیسے ہیں؟ شکریہ"))
    assertEquals("ar", GeminiAssistantRepository.detectLanguageTag("مرحبا كيف حالك اليوم"))
    assertEquals("ja", GeminiAssistantRepository.detectLanguageTag("おはようございます"))
    assertEquals("en", GeminiAssistantRepository.detectLanguageTag("Explain quantum entanglement simply"))
  }

  @Test
  fun `model enums resolve all 12 languages and fall back safely`() {
    assertEquals(PreferredLanguage.AUTO, PreferredLanguage.fromRaw("UNKNOWN_LANG"))
    assertEquals(PreferredLanguage.HI, PreferredLanguage.fromRaw("HI"))
    assertEquals(PreferredLanguage.BN, PreferredLanguage.fromRaw("BN"))
    assertEquals(PreferredLanguage.AS, PreferredLanguage.fromRaw("AS"))
    assertEquals(PreferredLanguage.UR, PreferredLanguage.fromRaw("UR"))
    assertEquals(PreferredLanguage.ES, PreferredLanguage.fromRaw("ES"))
    assertEquals(PreferredLanguage.FR, PreferredLanguage.fromRaw("FR"))
    assertEquals(PreferredLanguage.DE, PreferredLanguage.fromRaw("DE"))
    assertEquals(PreferredLanguage.AR, PreferredLanguage.fromRaw("AR"))
    assertEquals(PreferredLanguage.JA, PreferredLanguage.fromRaw("JA"))
    assertEquals(PreferredLanguage.BILINGUAL, PreferredLanguage.fromRaw("BILINGUAL"))
    assertEquals(ThemeMode.DARK, ThemeMode.fromRaw("LEGACY"))
    assertEquals(ThemeMode.LIGHT, ThemeMode.fromRaw("LIGHT"))
    assertEquals(MemoryCategory.PREFERENCE, MemoryCategory.fromRaw(null))
    assertEquals(ConversationMode.CHAT, ConversationMode.fromRaw("INVALID"))
    assertEquals(ConversationMode.STUDIO, ConversationMode.fromRaw("STUDIO"))
    assertEquals(ConversationMode.SEARCH, ConversationMode.fromRaw("SEARCH"))
  }

  @Test
  fun `voice assistant resolves TTS locales and feminine voice hints`() {
    assertEquals("hi", VoiceAssistantManager.resolveTtsLocale("hi", PreferredLanguage.AUTO).language)
    assertEquals("bn", VoiceAssistantManager.resolveTtsLocale("bn", PreferredLanguage.AUTO).language)
    assertEquals("ja", VoiceAssistantManager.resolveTtsLocale("ja", PreferredLanguage.AUTO).language)
    assertEquals(Locale.FRENCH, VoiceAssistantManager.resolveTtsLocale("en", PreferredLanguage.FR))
    assertEquals(Locale.GERMAN, VoiceAssistantManager.resolveTtsLocale("en", PreferredLanguage.DE))

    assertTrue(VoiceAssistantManager.isFeminineVoiceName("hi-in-x-hia-network"))
    assertTrue(VoiceAssistantManager.isFeminineVoiceName("en-us-x-sfg-local"))
    assertFalse(VoiceAssistantManager.isFeminineVoiceName("en-us-x-iom-male-only").not())
    assertFalse(VoiceAssistantManager.isFeminineVoiceName("en-us-x-tpd-local"))
  }
}
