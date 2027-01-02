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
    return pdf(r, List.of(), List.of());
  }

  /** Creates the normal score report followed by the current mock's complete answer key. */
  public byte[] pdf(Report r, List<Question> questions, List<Integer> selected) {
    if (questions.size() != selected.size()) {
      throw new IllegalArgumentException("Question and answer counts must match.");
    }
    try (PDDocument doc = new PDDocument();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      PDPage page = new PDPage(PDRectangle.A4);
      doc.addPage(page);
      try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
        PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float y = 790;
        y = line(cs, bold, 22, 50, y, "Railway Mock | RRB NTPC UG");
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
      if (!questions.isEmpty()) appendAnswerKey(doc, questions, selected);
      doc.save(out);
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException("Could not create score PDF.", e);
    }
  }

  private static void appendAnswerKey(
      PDDocument doc, List<Question> questions, List<Integer> selected) throws Exception {
    try (AnswerPages pdf = new AnswerPages(doc)) {
      pdf.write(pdf.bold, 19, "Answer key & explanations");
      pdf.write(pdf.normal, 10, "All questions in the order presented in this mock.");
      pdf.space(12);
      for (int i = 0; i < questions.size(); i++) {
        Question q = questions.get(i);
        Integer picked = selected.get(i);
        pdf.ensure(160);
        pdf.write(
            pdf.bold, 13, "Q" + (i + 1) + " | " + safe(q.section()) + " | " + safe(q.topic()));
        pdf.write(pdf.normal, 11, q.q());
        for (int j = 0; j < q.options().size(); j++) {
          pdf.write(pdf.normal, 10, (char) ('A' + j) + ". " + q.options().get(j));
        }
        String explanation = q.explanation();
        boolean reviewNeeded = !q.history().isEmpty() && explanation != null
            && (explanation.contains("inconsistent") || explanation.contains("incomplete")
                || explanation.contains("corrupted") || explanation.contains("underdetermined")
                || explanation.contains("Caution:") || explanation.contains("key differ")
                || explanation.contains("does not identify the denominator")
                || explanation.contains("not -") || explanation.contains("unlisted box"));
        pdf.write(pdf.bold, 10,
            (reviewNeeded ? "Archived key (review needed): " : "Correct answer: ")
                + (char) ('A' + q.answer()) + ". " + q.options().get(q.answer()));
        String yourAnswer =
            picked == null
                ? "Not answered"
                : (char) ('A' + picked) + ". " + q.options().get(picked);
        pdf.write(pdf.normal, 10, "Your answer: " + yourAnswer);
        pdf.space(5);
        pdf.write(pdf.bold, 11, "Worked solution");
        if (explanation != null && explanation.startsWith("Question meaning:")) {
          for (String part : explanation.split("\\R")) {
            pdf.write(pdf.normal, 11, part);
            pdf.space(3);
          }
        } else if (!q.history().isEmpty()) {
          // Topic-level hints in the response sheets are not worked solutions. Do not
          // present generic or potentially unrelated formulas as a verified calculation.
          pdf.write(pdf.normal, 11,
              "Detailed working for this archived question has not yet been reviewed. "
                  + "The archived answer key is shown above; verify against the original paper.");
        } else {
          pdf.write(pdf.bold, 10, "Formula / method:");
          pdf.write(pdf.normal, 11, q.hint() == null ? "Use the given facts." : q.hint());
          pdf.write(pdf.bold, 10, "Calculation / explanation:");
          pdf.write(pdf.normal, 11, explanation == null || explanation.isBlank()
              ? "No worked explanation is available." : explanation);
        }
        pdf.write(pdf.bold, 10, (reviewNeeded ? "Archived answer (unverified): " : "Final answer: ") + q.options().get(q.answer()));
        if (!q.history().isEmpty()) {
          Question.Occurrence occurrence = q.history().getFirst();
          pdf.write(
              pdf.normal,
              9,
              "Archive source: "
                  + occurrence.date()
                  + " | Shift "
                  + occurrence.shift()
                  + " | Original Q"
                  + occurrence.questionNumber());
        }
        pdf.space(13);
      }
    }
  }

  private static final class AnswerPages implements AutoCloseable {
    private final PDDocument doc;
    private final PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private PDPageContentStream cs;
    private float y;
    private int pageNumber;

    AnswerPages(PDDocument doc) throws Exception {
      this.doc = doc;
      nextPage();
    }

    private void nextPage() throws Exception {
      if (cs != null) cs.close();
      PDPage page = new PDPage(PDRectangle.A4);
      doc.addPage(page);
      cs = new PDPageContentStream(doc, page);
      y = 796;
      y = line(cs, bold, 10, 48, y, "Railway Mock  |  Answer review  |  " + (++pageNumber));
      y -= 8;
    }

    private void ensure(float height) throws Exception {
      if (y - height < 48) nextPage();
    }

    private void write(PDFont font, int size, String text) throws Exception {
      String remaining = printable(text);
      if (remaining.isBlank()) remaining = "-";
      while (!remaining.isEmpty()) {
        ensure(size + 8);
        int width = remaining.length();
        while (width > 1 && font.getStringWidth(remaining.substring(0, width)) * size / 1000f > 499)
          width--;
        if (width < remaining.length()) {
          int space = remaining.lastIndexOf(' ', width - 1);
          if (space > 0) width = space;
        }
        y = line(cs, font, size, 48, y, remaining.substring(0, width).strip());
        remaining = remaining.substring(width).strip();
      }
    }

    private void space(float amount) {
      y -= amount;
    }

    @Override
    public void close() throws Exception {
      if (cs != null) cs.close();
    }
  }

  private static String printable(String value) {
    if (value == null) return "";
    return safe(
        value
            .replace("₹", "Rs. ")
            .replace("×", " x ")
            .replace("÷", " / ")
            .replace("−", "-")
            .replace("–", "-")
            .replace("—", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("°", " degrees")
            .replace("≤", "<=")
            .replace("≥", ">=")
            .replace("≠", "!=")
            .replace("½", "1/2")
            .replace("⅓", "1/3")
            .replace("¼", "1/4")
            .replace("“", "\"")
            .replace("”", "\"")
            .replace("’", "'")
            .replace("‘", "'")
            .replaceAll("\\s+", " "));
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
