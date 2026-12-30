package com.rrb.practice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Service;

@Service
public class LocalResults {
  public static final String QUESTIONS_KEY = "rrb.mock.seenQuestions.v3";

  public record SeenQuestion(String section, String stem) {}

  public List<SeenQuestion> seen(String raw) {
    if (raw == null || raw.length() > 1_500_000) return List.of();
    try {
      return mapper.readValue(raw, new TypeReference<List<SeenQuestion>>() {}).stream()
          .filter(
              q -> q != null && q.section() != null && q.stem() != null && q.stem().length() < 1500)
          .limit(3000)
          .toList();
    } catch (Exception e) {
      return List.of();
    }
  }

  public String recordQuestions(List<SeenQuestion> previous, List<Question> questions)
      throws Exception {
    var all = new LinkedHashMap<String, SeenQuestion>();
    for (var q : questions)
      all.put(GeneratedQuestionService.normalized(q.q()), new SeenQuestion(q.section(), q.q()));
    for (var q : previous) all.putIfAbsent(GeneratedQuestionService.normalized(q.stem()), q);
    return mapper.writeValueAsString(all.values().stream().limit(3000).toList());
  }

  public static final String STORAGE_KEY = "rrb.mock.resultHistory.v2";
  private final ObjectMapper mapper;

  public LocalResults(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public record Report(
      String id,
      String name,
      String paper,
      String submittedAt,
      double score,
      int attempted,
      int skipped,
      int correct,
      int wrong,
      double accuracy,
      int hints,
      String attemptedNumbers,
      String unattemptedNumbers,
      String feedback,
      List<ProgressAnalytics.TopicStats> topics,
      String kind) {
    public Report {
      topics = topics == null ? List.of() : List.copyOf(topics);
      kind = kind == null || kind.isBlank() ? "standard" : kind;
    }

    public Report(
        String id,
        String name,
        String paper,
        String submittedAt,
        double score,
        int attempted,
        int skipped,
        int correct,
        int wrong,
        double accuracy,
        int hints,
        String attemptedNumbers,
        String unattemptedNumbers,
        String feedback) {
      this(
          id,
          name,
          paper,
          submittedAt,
          score,
          attempted,
          skipped,
          correct,
          wrong,
          accuracy,
          hints,
          attemptedNumbers,
          unattemptedNumbers,
          feedback,
          List.of(),
          "standard");
    }

    public Report withFeedback(String updated) {
      return new Report(
          id,
          name,
          paper,
          submittedAt,
          score,
          attempted,
          skipped,
          correct,
          wrong,
          accuracy,
          hints,
          attemptedNumbers,
          unattemptedNumbers,
          updated,
          topics,
          kind);
    }
  }

  public Report report(Registration reg, Attempt attempt, String feedback) {
    return report(reg, attempt, feedback, "standard");
  }

  public Report report(Registration reg, Attempt attempt, String feedback, String kind) {
    var r = attempt.result(reg.questions(), null);
    return new Report(
        reg.id(),
        reg.name(),
        reg.label(),
        ZonedDateTime.now(ZoneId.of("Asia/Kolkata"))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'IST'")),
        r.score(),
        attempt.answered(),
        r.skipped(),
        r.correct(),
        r.wrong(),
        r.accuracy(),
        attempt.hintsUsed(),
        numbers(attempt, true),
        numbers(attempt, false),
        feedback == null ? "" : feedback,
        ProgressAnalytics.breakdown(reg.questions(), attempt),
        kind);
  }

  static String numbers(Attempt a, boolean attempted) {
    return IntStream.range(0, a.count())
        .filter(i -> (a.answer(i) != null) == attempted)
        .mapToObj(i -> String.valueOf(i + 1))
        .collect(Collectors.joining(", "));
  }

  public List<Report> read(String json) {
    if (json == null || json.isBlank() || json.length() > 1_500_000) return new ArrayList<>();
    try {
      return new ArrayList<>(mapper.readValue(json, new TypeReference<List<Report>>() {}));
    } catch (Exception ex) {
      return new ArrayList<>();
    }
  }

  public String upsert(String json, Report report) throws Exception {
    List<Report> list = read(json);
    list.removeIf(r -> Objects.equals(r.id(), report.id()));
    list.add(0, report);
    if (list.size() > 50) list = new ArrayList<>(list.subList(0, 50));
    return mapper.writeValueAsString(list);
  }

  public byte[] pdf(Report r) {
    try (PDDocument doc = new PDDocument();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      PDPage page = new PDPage(PDRectangle.A4);
      doc.addPage(page);
      try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
        PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float y = 790;
        y = line(cs, bold, 22, 50, y, "RRB NTPC UG | Score report");
        y =
            line(
                cs,
                normal,
                11,
                50,
                y - 4,
                "Practice only - not an official RRB scorecard. Built by Vamsi Majjari.");
        y =
            line(
                cs,
                bold,
                16,
                50,
                y - 16,
                safe(r.name())
                    + " | "
                    + safe(r.paper())
                    + ("drill".equals(r.kind())
                        ? " (Pressure drill)"
                        : "practice".equals(r.kind()) ? " (Untimed practice)" : ""));
        y = line(cs, normal, 10, 50, y, "Test ID: " + safe(r.id()));
        y = line(cs, normal, 11, 50, y, "Submitted: " + safe(r.submittedAt()));
        y =
            line(
                cs,
                bold,
                28,
                50,
                y - 16,
                String.format(
                    Locale.ROOT, "Score: %.2f / %d", r.score(), r.attempted() + r.skipped()));
        y =
            line(
                cs,
                normal,
                13,
                50,
                y,
                "Attempted: " + r.attempted() + "     Not attempted: " + r.skipped());
        y = line(cs, normal, 13, 50, y, "Correct: " + r.correct() + "     Wrong: " + r.wrong());
        y =
            line(
                cs,
                normal,
                12,
                50,
                y,
                String.format(
                    Locale.ROOT, "Accuracy: %.1f%%    Hints used: %d", r.accuracy(), r.hints()));
        y = line(cs, bold, 13, 50, y - 12, "Attempted question numbers");
        y = wrap(cs, normal, y, safe(r.attemptedNumbers()));
        y = line(cs, bold, 13, 50, y - 12, "Unattempted question numbers");
        y = wrap(cs, normal, y, safe(r.unattemptedNumbers()));
        y = line(cs, bold, 13, 50, y - 12, "Feedback");
        wrap(cs, normal, y, safe(r.feedback()));
      }
      doc.save(out);
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException("Could not create score PDF.", e);
    }
  }

  private static String safe(String s) {
    return s == null ? "" : s.replaceAll("[^\\x20-\\x7E]", "?");
  }

  private static float line(
      PDPageContentStream cs, PDFont font, int size, float x, float y, String text)
      throws Exception {
    cs.beginText();
    cs.setFont(font, size);
    cs.newLineAtOffset(x, y);
    cs.showText(text);
    cs.endText();
    return y - size - 8;
  }

  private static float wrap(PDPageContentStream cs, PDFont font, float y, String text)
      throws Exception {
    String remaining = text.isBlank() ? "None" : text;
    while (!remaining.isEmpty() && y > 60) {
      int i = Math.min(83, remaining.length());
      if (i < remaining.length()) {
        int space = remaining.lastIndexOf(' ', i);
        if (space > 0) i = space;
      }
      y = line(cs, font, 10, 50, y, remaining.substring(0, i).strip());
      remaining = remaining.substring(i).strip();
    }
    return y;
  }
}
