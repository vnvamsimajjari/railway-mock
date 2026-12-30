package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class SyllabusExpansionTest {
  private static void checkQuestion(Question q) {
    assertEquals(4, q.options().size());
    assertEquals(4, new HashSet<>(q.options()).size());
    assertTrue(q.answer() >= 0 && q.answer() < 4);
    assertFalse(q.hint().isBlank());
    assertFalse(q.explanation().isBlank());
    assertTrue(q.history().isEmpty(), "Generated practice must not have paper history");
  }

  private static int[] numbers(String input) {
    return Pattern.compile("-?\\d+")
        .matcher(input)
        .results()
        .mapToInt(m -> Integer.parseInt(m.group()))
        .toArray();
  }

  private static int answer(Question q) {
    return numbers(q.options().get(q.answer()))[0];
  }

  @Test
  void everyModelHasFourUniqueChoicesAcrossSeedsAndLevels() {
    Set<String> math = new HashSet<>();
    Set<String> reasoning = new HashSet<>();
    for (int level = 1; level <= 3; level++) {
      for (int seed = 0; seed < 100; seed++) {
        var factory = new LocalQuestionFactory(new Random(seed));
        for (int model = 0; model < LocalQuestionFactory.MATH_MODELS; model++) {
          var q = factory.math(model, level);
          checkQuestion(q);
          math.add(q.topic());
        }
        for (int model = 0; model < LocalQuestionFactory.REASONING_MODELS; model++) {
          var q = factory.reasoning(model, level);
          checkQuestion(q);
          reasoning.add(q.topic());
        }
      }
    }
    assertTrue(math.containsAll(Set.of("Geometry", "Trigonometry", "Statistics")));
    assertTrue(
        reasoning.containsAll(
            Set.of(
                "Number series",
                "Alphabet series",
                "Coding-decoding",
                "Syllogism",
                "Analogy",
                "Blood relations")));
  }

  @Test
  void expandedMathematicsAnswersMatchIndependentArithmetic() {
    var factory = new LocalQuestionFactory(new Random(41));
    for (int level = 1; level <= 3; level++) {
      for (int i = 0; i < 100; i++) {
        Question geometry = factory.math(15, level);
        int[] a = numbers(geometry.q());
        assertEquals(180 - a[0] - a[1], answer(geometry));
        Question triangle = factory.math(16, level);
        int[] b = numbers(triangle.q());
        assertEquals(b[1] * b[1] - b[0] * b[0], answer(triangle) * answer(triangle));
        Question median = factory.math(17, level);
        int[] v = numbers(median.q());
        java.util.Arrays.sort(v);
        assertEquals(v[2], answer(median));
        Question square = factory.math(18, level);
        int side = numbers(square.q())[0];
        assertEquals(side * side, answer(square));
        Question elevation = factory.math(19, level);
        int base = numbers(elevation.q())[0];
        assertEquals(base * 4 / 3, answer(elevation));
        Question mean = factory.math(20, level);
        assertEquals(java.util.Arrays.stream(numbers(mean.q())).sum() / 5, answer(mean));
        Question volume = factory.math(21, level);
        int[] dimensions = numbers(volume.q());
        assertEquals(dimensions[1] * dimensions[0] * dimensions[0] * dimensions[0], answer(volume));
      }
    }
  }

  @Test
  void numberAndAlphabetSeriesAndCodesMatchExampleRules() {
    var factory = new LocalQuestionFactory(new Random(123));
    for (int level = 1; level <= 3; level++) {
      for (int i = 0; i < 100; i++) {
        Question numeric = factory.reasoning(15, level);
        int[] terms = numbers(numeric.q());
        int expected;
        int d1 = terms[1] - terms[0], d2 = terms[2] - terms[1];
        int d3 = terms[3] - terms[2], d4 = terms[4] - terms[3];
        if (d2 - d1 == d3 - d2 && d3 - d2 == d4 - d3) {
          expected = terms[4] + d4 + (d4 - d3);
        } else {
          int factor = d2 / d1;
          assertEquals(d2 * factor, d3);
          assertEquals(d3 * factor, d4);
          expected = terms[4] + d4 * factor;
        }
        assertEquals(expected, answer(numeric));

        Question alphabet = factory.reasoning(16, level);
        String[] letters = alphabet.q().split(", ");
        int a = letters[0].charAt(0) - 'A', b = letters[1].charAt(0) - 'A';
        int c = letters[2].charAt(0) - 'A', d = letters[3].charAt(0) - 'A';
        int step1 = Math.floorMod(b - a, 26),
            step2 = Math.floorMod(c - b, 26),
            step3 = Math.floorMod(d - c, 26);
        assertEquals(Math.floorMod(step2 - step1, 26), Math.floorMod(step3 - step2, 26));
        char next = (char) ('A' + Math.floorMod(d + step3 + (step3 - step2), 26));
        assertEquals(String.valueOf(next), alphabet.options().get(alphabet.answer()));

        Question coding = factory.reasoning(17, level);
        var matcher =
            Pattern.compile("In a code, ([A-Z]+) is written as ([A-Z]+)\\. How is ([A-Z]+) written")
                .matcher(coding.q());
        assertTrue(matcher.find());
        String example = matcher.group(1), encoded = matcher.group(2), target = matcher.group(3);
        int oddShift = encoded.charAt(0) - example.charAt(0);
        int evenShift = encoded.charAt(1) - example.charAt(1);
        StringBuilder translated = new StringBuilder();
        for (int j = 0; j < target.length(); j++) {
          translated.append(
              (char)
                  ('A'
                      + Math.floorMod(
                          target.charAt(j) - 'A' + (j % 2 == 0 ? oddShift : evenShift), 26)));
        }
        assertEquals(translated.toString(), coding.options().get(coding.answer()));
      }
    }
  }

  @Test
  void schoolScienceAndDatedCurrentAffairsAreDistributedAcrossAwarenessBank() {
    List<Question> bank = new LocalQuestionFactory(new Random(2)).awareness();
    bank.forEach(SyllabusExpansionTest::checkQuestion);
    assertEquals(bank.size(), bank.stream().map(Question::q).distinct().count());
    List<Question> recent = bank.stream().filter(q -> q.topic().equals("Current affairs")).toList();
    assertTrue(recent.size() >= 18);
    assertTrue(recent.stream().allMatch(q -> q.explanation().contains("https://")));
    assertTrue(recent.stream().anyMatch(q -> q.q().contains("2026 FIFA")));
    var topics = bank.stream().limit(20).map(Question::topic).distinct().toList();
    assertTrue(topics.size() >= 10);
    assertTrue(
        topics.containsAll(Set.of("Current affairs", "Physics", "Biology", "Chemical compounds")));
    assertEquals(
        3, bank.stream().limit(20).filter(q -> q.topic().equals("Current affairs")).count());
  }
}
