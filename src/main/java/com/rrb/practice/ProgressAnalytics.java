package com.rrb.practice;

import java.time.LocalDate;
import java.util.*;

/**
 * Aggregates actual completed standard-mock results. Older reports without topic details still
 * contribute to scores and streaks, not to estimated topic metrics.
 */
public final class ProgressAnalytics {
  private ProgressAnalytics() {}

  public record TopicStats(
      String section, String topic, int correct, int wrong, int missed, long timeMillis) {
    public int sampleSize() {
      return correct + wrong + missed;
    }

    public int needsRevision() {
      return wrong + missed;
    }

    public double weakness() {
      return sampleSize() == 0 ? 0 : (double) needsRevision() / sampleSize();
    }

    public double averageSeconds() {
      return sampleSize() == 0 ? 0 : timeMillis / 1000.0 / sampleSize();
    }

    TopicStats plus(TopicStats other) {
      return new TopicStats(
          section,
          topic,
          correct + other.correct,
          wrong + other.wrong,
          missed + other.missed,
          timeMillis + other.timeMillis);
    }
  }

  public record Summary(
      int attemptCount,
      double bestScore,
      double latestScore,
      double accuracy,
      List<TopicStats> topics,
      int recommendedLevel,
      int streak,
      int missedDays) {
    public Summary {
      topics = List.copyOf(topics);
    }
  }

  public static String topicKey(String section, String topic) {
    return section + "|" + canonicalTopic(section, topic);
  }

  // Only merge clear aliases from the original and generated paper banks. Broad
  // archived labels remain broad instead of guessing a more specific subject.
  static String canonicalTopic(String section, String topic) {
    String t = Objects.toString(topic, "Unclassified").strip();
    return switch (t.toLowerCase(Locale.ROOT)) {
      case "average", "averages" -> "Average";
      case "percentage", "percentages", "percentage change" -> "Percentages";
      case "profit and loss", "profit, loss and discount", "discount" ->
          "Profit, loss and discount";
      case "time and distance", "speed distance time", "average speed", "trains", "boats" ->
          "Time and distance";
      case "ratio", "proportion", "ratio and proportion" -> "Ratio and proportion";
      case "hcf", "lcm", "hcf and lcm" -> "HCF and LCM";
      case "ranking", "ordering", "ordering and ranking", "order and comparison" ->
          "Ordering and ranking";
      case "directions", "direction sense" -> "Direction sense";
      case "science", "general science" -> "General science";
      case "polity", "indian polity" -> "Indian polity";
      case "computers", "computer basics" -> "Computer basics";
      default -> t;
    };
  }

  public static String topicKey(Question q) {
    return topicKey(q.section(), q.topic());
  }

  public static List<TopicStats> breakdown(List<Question> questions, Attempt attempt) {
    Map<String, TopicStats> totals = new LinkedHashMap<>();
    for (int i = 0; i < questions.size(); i++) {
      Question q = questions.get(i);
      Integer chosen = attempt.answer(i);
      boolean correct = chosen != null && chosen == q.answer();
      TopicStats row =
          new TopicStats(
              q.section(),
              canonicalTopic(q.section(), q.topic()),
              correct ? 1 : 0,
              chosen != null && !correct ? 1 : 0,
              chosen == null ? 1 : 0,
              attempt.timeMillis(i));
      totals.merge(topicKey(q), row, TopicStats::plus);
    }
    return List.copyOf(totals.values());
  }

  public static Summary summarize(List<LocalResults.Report> reports, LocalDate today) {
    Objects.requireNonNull(today);
    List<LocalResults.Report> valid =
        reports.stream()
            .filter(Objects::nonNull)
            .filter(
                report ->
                    "standard".equals(report.kind())
                        && report.correct() >= 0
                        && report.wrong() >= 0
                        && report.skipped() >= 0
                        && report.correct() + report.wrong() + report.skipped() == 100
                        && Double.isFinite(report.score()))
            .sorted(
                Comparator.comparing(
                        (LocalResults.Report r) -> Objects.toString(r.submittedAt(), ""))
                    .reversed())
            .toList();
    if (valid.isEmpty()) return new Summary(0, 0, 0, 0, List.of(), 1, 0, 0);
    double best = valid.stream().mapToDouble(LocalResults.Report::score).max().orElse(0);
    double latest = valid.get(0).score();
    long correct = valid.stream().mapToLong(LocalResults.Report::correct).sum();
    long wrong = valid.stream().mapToLong(LocalResults.Report::wrong).sum();
    Map<String, TopicStats> topics = new LinkedHashMap<>();
    Set<LocalDate> days = new HashSet<>();
    for (LocalResults.Report report : valid) {
      LocalDate date = dateOf(report.submittedAt());
      if (date != null && !date.isAfter(today)) days.add(date);
      for (TopicStats row : report.topics()) {
        if (row == null
            || row.section() == null
            || row.topic() == null
            || row.correct() < 0
            || row.wrong() < 0
            || row.missed() < 0
            || row.timeMillis() < 0
            || row.sampleSize() < 1
            || row.sampleSize() > 100) continue;
        topics.merge(
            topicKey(row.section(), row.topic()),
            new TopicStats(
                row.section(),
                canonicalTopic(row.section(), row.topic()),
                row.correct(),
                row.wrong(),
                row.missed(),
                row.timeMillis()),
            TopicStats::plus);
      }
    }
    int streak = 0;
    LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
    while (days.contains(cursor)) {
      streak++;
      cursor = cursor.minusDays(1);
    }
    int missed =
        days.stream()
            .max(LocalDate::compareTo)
            .map(
                last ->
                    (int)
                        Math.min(
                            Integer.MAX_VALUE,
                            Math.max(
                                0, java.time.temporal.ChronoUnit.DAYS.between(last, today) - 1)))
            .orElse(0);
    // Average of up to three latest standard mocks: <35 Simple, 35–<60 Medium, >=60 Hard.
    double average =
        valid.stream().limit(3).mapToDouble(LocalResults.Report::score).average().orElse(0);
    int recommendation = average >= 60 ? 3 : average >= 35 ? 2 : 1;
    List<TopicStats> ordered =
        topics.values().stream()
            .sorted(
                Comparator.comparingDouble(TopicStats::weakness)
                    .reversed()
                    .thenComparing(Comparator.comparingInt(TopicStats::sampleSize).reversed())
                    .thenComparing(TopicStats::section)
                    .thenComparing(TopicStats::topic))
            .toList();
    return new Summary(
        valid.size(),
        best,
        latest,
        correct + wrong == 0 ? 0 : 100.0 * correct / (correct + wrong),
        ordered,
        recommendation,
        streak,
        missed);
  }

  /**
   * Relative topic weights only; the paper generator must retain its exact section split. Neutral
   * weight 1.0 for unseen topics, and observed weaknesses receive up to 3.0. A small sample gets a
   * conservative adjustment rather than a full weight boost.
   */
  public static Map<String, Double> adaptiveWeights(Summary summary) {
    Map<String, Double> weights = new HashMap<>();
    for (TopicStats t : summary.topics()) {
      double evidence = t.sampleSize() / (t.sampleSize() + 4.0);
      weights.put(topicKey(t.section(), t.topic()), 1 + 2 * t.weakness() * evidence);
    }
    return Map.copyOf(weights);
  }

  /** Optional discipline: three fully missed days, except on a day with a completed revision. */
  public static boolean disciplineLocked(
      boolean enabled, Summary summary, LocalDate revisionDate, LocalDate today) {
    return enabled
        && summary.attemptCount() > 0
        && summary.missedDays() >= 3
        && !Objects.equals(revisionDate, today);
  }

  private static LocalDate dateOf(String stamp) {
    try {
      return LocalDate.parse(stamp.substring(0, 10));
    } catch (Exception ex) {
      return null;
    }
  }
}
