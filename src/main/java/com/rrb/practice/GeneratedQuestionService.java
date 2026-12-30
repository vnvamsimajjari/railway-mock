package com.rrb.practice;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class GeneratedQuestionService {
  private final List<Question> previous;
  private final Set<String> archiveHashes;

  public GeneratedQuestionService(PreviousQuestionBank previous) {
    this.previous = List.copyOf(previous.questions());
    this.archiveHashes = loadArchiveHashes();
  }

  static String normalized(String q) {
    return java.text.Normalizer.normalize(q, java.text.Normalizer.Form.NFKC)
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{N}]", "");
  }

  private static Set<String> loadArchiveHashes() {
    try (var in = GeneratedQuestionService.class.getResourceAsStream("/archive-stem-hashes.txt")) {
      if (in == null) return Set.of();
      return Set.copyOf(
          new String(in.readAllBytes(), StandardCharsets.UTF_8)
              .lines()
              .filter(x -> x.matches("[a-f0-9]{64}"))
              .toList());
    } catch (Exception ex) {
      throw new IllegalStateException("Archive index unavailable", ex);
    }
  }

  private static String stemHash(String stem) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(normalized(stem).getBytes(StandardCharsets.UTF_8)));
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  // Same numbers and substantially same wording must not become a new question.
  static String signature(String q) {
    return q.toLowerCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{N}. ]", " ")
        .replaceAll("\\s+", " ")
        .strip();
  }

  static boolean nearDuplicate(String a, String b) {
    if (normalized(a).equals(normalized(b))) return true;
    var nums = java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)?");
    var na = nums.matcher(a).results().map(java.util.regex.MatchResult::group).sorted().toList();
    var nb = nums.matcher(b).results().map(java.util.regex.MatchResult::group).sorted().toList();
    if (!na.equals(nb)) return false;
    Set<String> x = new HashSet<>(Arrays.asList(signature(a).split(" "))),
        y = new HashSet<>(Arrays.asList(signature(b).split(" ")));
    if (x.size() < 4 || y.size() < 4) return false;
    var union = new HashSet<>(x);
    union.addAll(y);
    x.retainAll(y);
    return (double) x.size() / union.size() >= 0.78;
  }

  public List<Question> archivedPaper(List<LocalResults.SeenQuestion> history) {
    Set<String> used = new HashSet<>();
    for (var q : history) used.add(normalized(q.stem()));
    List<Question> result = new ArrayList<>();
    for (var e :
        List.of(
            Map.entry("Mathematics", 30),
            Map.entry("Reasoning", 30),
            Map.entry("General Awareness", 40))) {
      List<Question> candidates =
          new ArrayList<>(previous.stream().filter(q -> e.getKey().equals(q.section())).toList());
      Collections.shuffle(candidates);
      int added = 0;
      for (Question q : candidates) {
        if (added == e.getValue()) break;
        if (used.contains(normalized(q.q()))
            || history.stream()
                .anyMatch(h -> h.section().equals(q.section()) && nearDuplicate(h.stem(), q.q()))
            || result.stream()
                .anyMatch(x -> x.section().equals(q.section()) && nearDuplicate(x.q(), q.q())))
          continue;
        used.add(normalized(q.q()));
        result.add(q.renumber(result.size() + 1));
        added++;
      }
      if (added != e.getValue())
        throw new IllegalStateException(
            "Not enough unseen previous-paper questions in " + e.getKey() + ".");
    }
    return List.copyOf(result);
  }

  public List<Question> localPaper(int level, List<LocalResults.SeenQuestion> history) {
    return localPaper(level, history, Map.of());
  }

  public List<Question> localPaper(
      int level, List<LocalResults.SeenQuestion> history, Map<String, Double> weights) {
    if (level < 1 || level > 3) throw new IllegalArgumentException("Invalid difficulty.");
    Set<String> used = new HashSet<>();
    for (var x : history) used.add(normalized(x.stem()));
    List<Question> out = new ArrayList<>();
    LocalQuestionFactory factory = new LocalQuestionFactory(new Random());
    for (var e :
        List.of(
            Map.entry("Mathematics", 30),
            Map.entry("Reasoning", 30),
            Map.entry("General Awareness", 40))) {
      String section = e.getKey();
      int half = e.getValue() / 2;
      List<Question> rows = new ArrayList<>();
      List<Question> priorCandidates =
          new ArrayList<>(previous.stream().filter(q -> section.equals(q.section())).toList());
      weightedOrder(priorCandidates, weights);
      for (Question q : priorCandidates) {
        if (rows.size() == half) break;
        if (used.contains(normalized(q.q()))
            || history.stream()
                .anyMatch(h -> section.equals(h.section()) && nearDuplicate(h.stem(), q.q()))
            || rows.stream().anyMatch(x -> nearDuplicate(x.q(), q.q()))) continue;
        used.add(normalized(q.q()));
        rows.add(q);
      }
      if (rows.size() != half)
        throw new IllegalStateException(
            "Not enough unseen previous-paper questions for " + section + ".");
      var fresh = new ArrayList<Question>();
      List<Question> pool = candidates(factory, section, level);
      weightedOrder(pool, weights);
      Map<String, Integer> topicCounts = new HashMap<>();
      // Reserved model coverage in new practice questions, not a claim of official topic quotas.
      List<String> priorities =
          switch (section) {
            case "Mathematics" -> List.of("Geometry", "Trigonometry", "Statistics");
            case "Reasoning" ->
                List.of(
                    "Number series",
                    "Alphabet series",
                    "Coding-decoding",
                    "Syllogism",
                    "Analogy",
                    "Blood relations");
            default ->
                List.of(
                    "Current affairs",
                    "Current affairs",
                    "Current affairs",
                    "Physics",
                    "Chemistry",
                    "Biology");
          };
      for (String topic : priorities)
        for (Question q : pool) {
          if (!q.topic().equalsIgnoreCase(topic)
              || used.contains(normalized(q.q()))
              || archiveHashes.contains(stemHash(q.q()))
              || history.stream()
                  .anyMatch(h -> section.equals(h.section()) && nearDuplicate(h.stem(), q.q()))
              || fresh.stream().anyMatch(x -> nearDuplicate(x.q(), q.q()))) continue;
          used.add(normalized(q.q()));
          fresh.add(q);
          topicCounts.merge(q.topic(), 1, Integer::sum);
          break;
        }
      // First pass strives for topic breadth, second pass permits repeats, never duplicate stems.
      for (int cap = 1; cap <= half && fresh.size() < half; cap++) {
        for (Question q : pool) {
          if (fresh.size() == half) break;
          if (topicCounts.getOrDefault(q.topic(), 0) >= cap) continue;
          if (used.contains(normalized(q.q()))
              || archiveHashes.contains(stemHash(q.q()))
              || history.stream()
                  .anyMatch(h -> section.equals(h.section()) && nearDuplicate(h.stem(), q.q()))
              || fresh.stream().anyMatch(x -> nearDuplicate(x.q(), q.q()))
              || rows.stream().anyMatch(x -> nearDuplicate(x.q(), q.q()))) continue;
          used.add(normalized(q.q()));
          fresh.add(q);
          topicCounts.merge(q.topic(), 1, Integer::sum);
        }
      }
      if (fresh.size() != half)
        throw new IllegalStateException(
            "Not enough unseen new practice questions for " + section + ".");
      rows.addAll(fresh);
      Collections.shuffle(rows);
      for (Question q : rows) out.add(q.renumber(out.size() + 1));
    }
    return List.copyOf(out);
  }

  private static void weightedOrder(List<Question> rows, Map<String, Double> weights) {
    Collections.shuffle(rows);
    Random r = new Random();
    Map<Question, Double> ranks = new IdentityHashMap<>();
    for (Question q : rows) {
      double weight =
          Math.max(0.1, Math.min(5.0, weights.getOrDefault(ProgressAnalytics.topicKey(q), 1.0)));
      ranks.put(q, -Math.log(Math.max(1e-12, r.nextDouble())) / weight);
    }
    rows.sort(Comparator.comparingDouble(ranks::get));
  }

  private static List<Question> candidates(
      LocalQuestionFactory factory, String section, int level) {
    if (section.equals("General Awareness")) return new ArrayList<>(factory.awareness());
    List<Question> pool = new ArrayList<>();
    int models =
        section.equals("Mathematics")
            ? LocalQuestionFactory.MATH_MODELS
            : LocalQuestionFactory.REASONING_MODELS;
    for (int i = 0; i < models; i++)
      for (int j = 0; j < 12; j++) {
        Question q =
            section.equals("Mathematics") ? factory.math(i, level) : factory.reasoning(i, level);
        pool.add(q);
      }
    return pool;
  }

  public List<Question> similar(Question original, int level) {
    LocalQuestionFactory factory = new LocalQuestionFactory(new Random());
    List<Question> pool = candidates(factory, original.section(), Math.max(1, Math.min(3, level)));
    Collections.shuffle(pool);
    List<Question> out = new ArrayList<>();
    for (Question q : pool) {
      if (!ProgressAnalytics.topicKey(q).equals(ProgressAnalytics.topicKey(original))
          || nearDuplicate(q.q(), original.q())
          || out.stream().anyMatch(x -> nearDuplicate(x.q(), q.q()))) continue;
      out.add(q.renumber(out.size() + 1));
      if (out.size() == 3) break;
    }
    return List.copyOf(out);
  }

  public List<Question> drill(
      List<LocalResults.SeenQuestion> history, Map<String, Double> weights) {
    List<Question> out = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (var h : history) seen.add(normalized(h.stem()));
    LocalQuestionFactory factory = new LocalQuestionFactory(new Random());
    for (String section : List.of("Mathematics", "Reasoning")) {
      var pool = candidates(factory, section, 3);
      weightedOrder(pool, weights);
      int count = 0;
      for (Question q : pool) {
        if (!seen.add(normalized(q.q())) || archiveHashes.contains(stemHash(q.q()))) continue;
        out.add(q.renumber(out.size() + 1));
        if (++count == 10) break;
      }
      if (count < 10) throw new IllegalStateException("Not enough unseen drill questions");
    }
    return List.copyOf(out);
  }
}
