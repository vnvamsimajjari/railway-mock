package com.rrb.practice;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.WebStorage;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import java.time.*;
import java.util.*;

final class PracticeComponents {
  private PracticeComponents() {}

  static VerticalLayout analytics(LocalResults results) {
    VerticalLayout content = new VerticalLayout();
    content.addClassName("panel");
    WebStorage.getItem(
        LocalResults.STORAGE_KEY,
        value -> {
          var summary =
              ProgressAnalytics.summarize(
                  results.read(value), LocalDate.now(ZoneId.of("Asia/Kolkata")));
          content.removeAll();
          content.add(
              new H3("Standard mock performance"),
              new Paragraph(
                  "Attempts: " + summary.attemptCount() + " · Daily streak: " + summary.streak()),
              new Paragraph(
                  String.format(
                      Locale.ROOT,
                      "Best %.2f · Latest %.2f · Accuracy %.1f%%",
                      summary.bestScore(),
                      summary.latestScore(),
                      summary.accuracy())),
              new Paragraph(
                  "Recommended level: "
                      + Registration.level(summary.recommendedLevel())
                      + " (average of up to last 3 attempts: <35 Simple, 35 to <60 Medium, 60+"
                      + " Hard)."));
          content.add(
              new H3("Weak-topic heatmap"),
              new Paragraph(
                  "Wrong or missed / total shown; time tracked in this browser session. Small"
                      + " samples are less reliable."));
          for (var row : summary.topics()) {
            Span line =
                new Span(
                    String.format(
                        Locale.ROOT,
                        "%s · %s: %d/%d need revision; %d wrong, %d skipped; %.1fs average",
                        row.section(),
                        row.topic(),
                        row.needsRevision(),
                        row.sampleSize(),
                        row.wrong(),
                        row.missed(),
                        row.averageSeconds()));
            line.getStyle()
                .set("display", "block")
                .set("padding", "0.45rem")
                .set(
                    "border-left",
                    "6px solid "
                        + (row.weakness() >= .65
                            ? "#b91c1c"
                            : row.weakness() >= .3 ? "#b45309" : "#15803d"));
            content.add(line);
          }
          if (summary.topics().isEmpty())
            content.add(
                new Paragraph(
                    "No topic-level samples yet. Complete a standard mock to populate this"
                        + " section."));
        });
    return content;
  }

  static void mistakeReplay(Question original, GeneratedQuestionService generator, int level) {
    Dialog d = new Dialog();
    d.setHeaderTitle("Mistake Replay · " + original.topic());
    VerticalLayout content = new VerticalLayout(new Paragraph(original.explanation()));
    content.setPadding(false);
    List<Question> similar = generator.similar(original, level == 4 ? 2 : level);
    if (similar.isEmpty())
      content.add(new Paragraph("No verified same-topic practice variants are available yet."));
    else if (similar.size() < 3)
      content.add(
          new Paragraph("Only " + similar.size() + " distinct same-topic questions available."));
    for (Question q : similar) {
      RadioButtonGroup<Integer> choices = new RadioButtonGroup<>();
      choices.setItems(0, 1, 2, 3);
      choices.setItemLabelGenerator(i -> q.options().get(i));
      choices.addThemeVariants(RadioGroupVariant.LUMO_VERTICAL);
      Span answer = new Span();
      Button check =
          new Button(
              "Check answer",
              e -> {
                if (choices.getValue() != null) {
                  answer.setText(
                      (choices.getValue() == q.answer()
                              ? "Correct. "
                              : "Incorrect. Correct: " + q.options().get(q.answer()) + ". ")
                          + q.explanation());
                }
              });
      content.add(new H4(q.q()), choices, check, answer);
    }
    d.add(content);
    d.getFooter().add(new Button("Close", e -> d.close()));
    d.open();
  }
}
