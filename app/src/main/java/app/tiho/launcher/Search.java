package app.tiho.launcher;

import java.text.Normalizer;
import java.util.Locale;

/** Search is deliberately deterministic: exact, prefix, word prefix, substring. */
public final class Search {
  private Search() {}

  private static final java.util.regex.Pattern MARKS = java.util.regex.Pattern.compile("\\p{M}+");
  private static final java.util.regex.Pattern SEPARATORS =
      java.util.regex.Pattern.compile("[^\\p{L}\\p{N}]+");
  private static final String KEYS = "qwertyuiopasdfghjklzxcvbnm";
  private static final String CYRILLIC = "йцукенгшщзфывапролдячсмить";

  public static String normalize(String value) {
    if (value == null || value.isEmpty()) return "";
    String decomposed =
        Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replace("и\u0306", "й");
    String letters = MARKS.matcher(decomposed).replaceAll("");
    return SEPARATORS.matcher(letters).replaceAll(" ").trim();
  }

  /** Recover a mistyped query on the other Russian/English keyboard, after real name matches. */
  private static String alternateLayout(String text) {
    if (text.length() < 3) return "";
    StringBuilder out = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      int latin = KEYS.indexOf(c), ru = CYRILLIC.indexOf(c);
      out.append(latin >= 0 ? CYRILLIC.charAt(latin) : ru >= 0 ? KEYS.charAt(ru) : c);
    }
    return out.toString();
  }

  public static int score(String label, String original, String query) {
    return new Query(query).score(new Name(label, original));
  }

  /** Precompute stable forms once per application instead of inside the sort comparator. */
  static final class Name {
    final String label, source, compact, latin, sourceLatin;

    Name(String display, String original) {
      label = normalize(display);
      source = display != null && display.equals(original) ? label : normalize(original);
      compact = label.replace(" ", "");
      latin = transliterate(label);
      sourceLatin = label.equals(source) ? latin : transliterate(source);
    }
  }

  static final class Query {
    final String text, compact, latin, alternate;

    Query(String query) {
      text = normalize(query);
      compact = text.replace(" ", "");
      latin = transliterate(text);
      alternate = alternateLayout(text);
    }

    int score(Name name) {
      if (text.isEmpty()) return 4;
      if (name.label.equals(text)) return 0;
      if (name.label.startsWith(text)) return 1;
      if (name.label.contains(" " + text)) return 2;
      if (name.label.contains(text) || name.compact.contains(compact)) return 3;
      if (name.source.contains(text)
          || !latin.isEmpty() && (name.latin.contains(latin) || name.sourceLatin.contains(latin)))
        return 4;
      return !alternate.isEmpty()
              && (name.label.contains(alternate) || name.source.contains(alternate))
          ? 5
          : -1;
    }
  }

  private static final String LETTERS = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
  private static final String[] VALUES = {
    "a", "b", "v", "g", "d", "e", "e", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p", "r", "s",
    "t", "u", "f", "kh", "ts", "ch", "sh", "shch", "", "y", "", "e", "yu", "ya"
  };

  static String transliterate(String s) {
    StringBuilder out = new StringBuilder(s.length());
    for (char c : s.toCharArray()) {
      int i = LETTERS.indexOf(c);
      if (i < 0) out.append(c);
      else out.append(VALUES[i]);
    }
    return out.toString();
  }
}
