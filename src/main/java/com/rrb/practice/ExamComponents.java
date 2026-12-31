package com.rrb.practice;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.*;

final class ExamComponents {
  private ExamComponents() {}

  static Div proctorPanel() {
    Div panel = new Div();
    panel.addClassName("proctor-panel");
    Div view = new Div();
    view.addClassName("proctor-video");
    view.getElement().setAttribute("data-proctor-preview", "");
    Span mic = new Span("Microphone: waiting");
    mic.getElement().setAttribute("data-proctor-mic", "");
    mic.addClassName("proctor-mic");
    Span face = new Span("Face: waiting");
    face.getElement().setAttribute("data-proctor-face", "");
    face.addClassName("proctor-face");
    panel.add(new Span("LOCAL CAMERA • NOT RECORDED"), view, mic, face);
    return panel;
  }

  static Component historyPanel(Question q) {
    Div content = new Div();
    content.addClassName("question-history-content");
    if (q.history().isEmpty()) {
      content.add(
          new Span("New practice question"),
          new Paragraph(
              "Created from UG syllabus-style question models; no previous-exam occurrence is"
                  + " claimed."));
    } else {
      content.add(
          new Span(q.history().size() + " verified match" + (q.history().size() == 1 ? "" : "es")),
          new Paragraph(
              "Exact stem and correct answer match in 86 archived 2025–2026 UG CBT-1 response-sheet"
                  + " copies; not a count of every RRB exam."));
      for (var h : q.history()) {
        Div row = new Div();
        row.addClassName("history-row");
        row.add(
            new Span(h.date() + " • Shift " + h.shift()),
            new Span("Q" + h.questionNumber() + " • " + h.section() + " • PDF page " + h.page()));
        content.add(row);
      }
    }
    Details details = new Details("Question history", content);
    details.setOpened(true);
    details.addClassName("question-history");
    return details;
  }
}
