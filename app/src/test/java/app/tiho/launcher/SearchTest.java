package app.tiho.launcher;

import static org.junit.Assert.*;

import org.junit.Test;

public class SearchTest {
  @Test
  public void ranksExactAbovePrefixAboveSubstring() {
    assertTrue(Search.score("Maps", "Maps", "Maps") < Search.score("Maps Pro", "Maps Pro", "Maps"));
    assertTrue(
        Search.score("Maps Pro", "Maps Pro", "Maps")
            < Search.score("Google Maps", "Google Maps", "Maps"));
  }

  @Test
  public void supportsRussianYoAndCase() {
    assertTrue(Search.score("Ёлка", "Ёлка", "ЕЛКА") >= 0);
  }

  @Test
  public void supportsAccentsAndSeparators() {
    assertTrue(Search.score("Café", "Café", "cafe") >= 0);
    assertTrue(Search.score("Google Maps", "Google Maps", "googlemaps") >= 0);
  }

  @Test
  public void preservesSearchByOriginalNameAfterRename() {
    assertTrue(Search.score("Работа", "Telegram", "telegram") >= 0);
  }

  @Test
  public void transliteratesRussian() {
    assertTrue(Search.score("Камера", "Камера", "kamera") >= 0);
  }

  @Test
  public void noMatchDoesNotBecomeEmptyNormalizedMatch() {
    assertEquals(-1, Search.score("Camera", "Camera", "Spotify"));
  }

  @Test
  public void handlesEmptyAndPunctuation() {
    assertEquals(4, Search.score("Camera", "Camera", ""));
    assertEquals(4, Search.score("Camera", "Camera", "---"));
  }

  @Test
  public void indexesNamesAcrossMultipleQueries() {
    Search.Name name = new Search.Name("Личная почта", "Proton Mail");
    assertEquals(0, new Search.Query("личная почта").score(name));
    assertEquals(2, new Search.Query("поч").score(name));
    assertEquals(4, new Search.Query("pochta").score(name));
    assertEquals(4, new Search.Query("proton").score(name));
    assertEquals(-1, new Search.Query("браузер").score(name));
  }

  @Test
  public void handlesNullAndEmptySearchInputs() {
    assertEquals(4, Search.score(null, null, null));
    assertEquals(-1, Search.score("Camera", "Camera", "ъ"));
    assertEquals(3, Search.score("Google Play Music", "Google Play Music", "playmu"));
  }

  @Test
  public void recoversRussianOrEnglishKeyboardMismatch() {
    assertEquals(5, Search.score("Camera", "Camera", "сфьукф"));
    assertEquals(5, Search.score("Камера", "Камера", "rfvthf"));
    assertEquals(-1, Search.score("Camera", "Camera", "сф"));
    assertTrue(Search.score("Сфера", "Сфера", "сфе") < Search.score("Cat", "Cat", "сфе"));
  }

  @Test
  public void preservesShortIAndOriginalNameTransliteration() {
    assertEquals("мой", Search.normalize("МОЙ"));
    assertTrue(Search.score("Home", "Мой дом", "moy dom") >= 0);
    assertTrue(Search.score("Работа", "Камера", "kamera") >= 0);
  }
}
