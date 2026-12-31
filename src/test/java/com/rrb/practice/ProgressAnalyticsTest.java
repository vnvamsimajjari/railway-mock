package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class ProgressAnalyticsTest {
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

  private static Question question(int id, String topic) {
    return new Question(
        id,
        "Mathematics",
        topic,
        "Test question " + id,
        List.of("a", "b", "c", "d"),
        0,
        "Hint",
        "Answer");
  }

  @Test
  void tracksTimeAcrossNavigationAndBreaksWithoutExceedingDeadline() {
    Attempt a = new Attempt(3, 1000, 10000);
    a.go(1, 3000);
    assertTrue(a.requestBreak(4000));
    a.go(2, 5000); // navigation is not allowed while break active
    a.resume(6000);
    a.go(0, 8000);
    a.go(2, 9000);
    a.submit(12000); // deadline 11,000 ms
    assertEquals(3000, a.timeMillis(0));
    assertEquals(3000, a.timeMillis(1));
    assertEquals(2000, a.timeMillis(2));
    a.submit(99999);
    assertEquals(2000, a.timeMillis(2));
  }

  @Test
  void untimedPracticeStillMeasuresAndHasNoCountdown() {
    Attempt a = Attempt.untimed(2, 0);
    assertFalse(a.timed());
    a.go(1, 9_000_000);
    a.submit(10_000_000);
    assertEquals(Long.MAX_VALUE, a.remaining(10_000_000));
    assertEquals(9_000_000, a.timeMillis(0));
    assertEquals(1_000_000, a.timeMillis(1));
  }

  @Test
  void breakdownCountsWrongMissedAndActualTimeAndAliases() {
    List<Question> qs =
        List.of(question(1, "Averages"), question(2, "Average"), question(3, "Geometry"));
    Attempt a = new Attempt(3, 1000);
    a.choose(0, 0);
    a.go(1, 4500);
    a.choose(1, 2);
    a.go(2, 6000);
    a.submit(8000);
    var rows = ProgressAnalytics.breakdown(qs, a);
    var average = rows.get(0);
    assertEquals("Average", average.topic());
    assertEquals(2, average.sampleSize());
    assertEquals(1, average.correct());
    assertEquals(1, average.wrong());
    assertEquals(0, average.missed());
    assertEquals(5000, average.timeMillis());
    var geometry = rows.get(1);
    assertEquals(1, geometry.missed());
    assertEquals(1, geometry.weakness());
    assertEquals(2000, geometry.timeMillis());
  }

  private static LocalResults.Report report(
      String date,
      double score,
      int correct,
      int wrong,
      int missed,
      List<ProgressAnalytics.TopicStats> topics,
      String kind) {
    return new LocalResults.Report(
        date + kind,
        "Candidate",
        "Paper",
        date + " 12:00:00 IST",
        score,
        correct + wrong,
        missed,
        correct,
        wrong,
        0,
        0,
        "",
        "",
        "",
        topics,
        kind);
  }

  @Test
  void progressRecentRecommendationAndAdaptiveWeights() {
    var averages = new ProgressAnalytics.TopicStats("Mathematics", "Averages", 3, 1, 1, 10000);
    var geometry = new ProgressAnalytics.TopicStats("Mathematics", "Geometry", 0, 3, 2, 15000);
    var r1 = report("2026-12-30", 70, 70, 0, 30, List.of(averages, geometry), "standard");
    var r2 = report("2026-12-29", 65, 65, 0, 35, List.of(geometry), "standard");
    var r3 = report("2026-12-28", 50, 50, 0, 50, List.of(), "standard");
    var r4 = report("2026-12-27", 1, 1, 0, 99, List.of(), "standard");
    var drill = report("2026-12-30", 20, 20, 0, 0, List.of(), "drill");
    var practice = report("2026-12-30", 100, 100, 0, 0, List.of(), "practice");
    var sum = ProgressAnalytics.summarize(List.of(r4, drill, r2, r1, r3, practice), TODAY);
    assertEquals(4, sum.attemptCount());
    assertEquals(70, sum.bestScore());
    assertEquals(70, sum.latestScore());
    assertEquals(100, sum.accuracy());
    assertEquals(3, sum.recommendedLevel());
    assertEquals(4, sum.streak());
    assertEquals(0, sum.missedDays());
    var weights = ProgressAnalytics.adaptiveWeights(sum);
    assertTrue(weights.get("Mathematics|Geometry") > weights.get("Mathematics|Average"));
    assertEquals(1.0, weights.getOrDefault("Mathematics|Algebra", 1.0));
    assertEquals(10, sum.topics().getFirst().sampleSize());
  }

  @Test
  void disciplineOptionalAndLegacyDataRetainsCompatibility() throws Exception {
    var results = new LocalResults(new ObjectMapper());
    String legacy =
        """
[{"id":"legacy","name":"Candidate","paper":"Medium","submittedAt":"2026-12-25 12:00:00 IST","score":40,"attempted":40,"skipped":60,"correct":40,"wrong":0,"accuracy":100,"hints":0,"attemptedNumbers":"","unattemptedNumbers":"","feedback":"old"}]
""";
    var reports = results.read(legacy);
    assertEquals(1, reports.size());
    assertEquals("standard", reports.getFirst().kind());
    assertTrue(reports.getFirst().topics().isEmpty());
    var sum = ProgressAnalytics.summarize(reports, TODAY);
    assertEquals(4, sum.missedDays());
    assertEquals(0, sum.streak());
    assertEquals(2, sum.recommendedLevel());
    assertTrue(ProgressAnalytics.disciplineLocked(true, sum, null, TODAY));
    assertFalse(ProgressAnalytics.disciplineLocked(false, sum, null, TODAY));
    assertFalse(ProgressAnalytics.disciplineLocked(true, sum, TODAY, TODAY));
    assertFalse(
        ProgressAnalytics.disciplineLocked(
            true, ProgressAnalytics.summarize(List.of(), TODAY), null, TODAY));
    var drill =
        report(
            "2026-12-30",
            10,
            10,
            0,
            10,
            List.of(new ProgressAnalytics.TopicStats("Mathematics", "Geometry", 5, 0, 5, 4000)),
            "drill");
    var updated = results.read(results.upsert(legacy, drill.withFeedback("new")));
    assertEquals(2, updated.size());
    assertEquals("new", updated.getFirst().feedback());
    assertEquals(drill.topics(), updated.getFirst().topics());
    assertEquals("drill", updated.getFirst().kind());
    try (var doc = Loader.loadPDF(results.pdf(drill))) {
      assertTrue(new PDFTextStripper().getText(doc).contains("Score: 10.00 / 20"));
    }
  }
}
