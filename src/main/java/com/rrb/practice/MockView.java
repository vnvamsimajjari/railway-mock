package com.rrb.practice;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.page.WebStorage;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import java.io.ByteArrayInputStream;
import java.time.*;
import java.util.*;

@CssImport("./styles/mock.css")
@JsModule("./mock-browser.js")
@JsModule("./practice-tools.js")
@Route("")
@PageTitle("RailMockMitra | Free RRB NTPC UG practice")
public class MockView extends VerticalLayout {
  private List<Question> qs;
  private final QuestionBank bank;
  private final GeneratedQuestionService generator;
  private final LocalResults results;
  private Registration reg;
  private final H2 title = new H2();
  private final Span candidate = new Span();
  private List<LocalResults.SeenQuestion> seenQuestions = List.of();
  private String logStatus = "";
  private LocalResults.Report currentReport;
  private Attempt a;
  private final Span timer = new Span();
  private final VerticalLayout body = new VerticalLayout();
  private final VerticalLayout palette = new VerticalLayout();
  private final Span statusAnswered = new Span(),
      statusNotAnswered = new Span(),
      statusUnseen = new Span(),
      statusMarked = new Span(),
      statusMarkedAnswered = new Span();
  private Button beginButton;
  private Span permissionStatus;
  private boolean proctorGranted;
  private final Span progress = new Span();
  private final Button showPalette = new Button("Question palette");
  private final List<Button> tiles = new ArrayList<>();
  private boolean paletteOpen, pollRegistered;
  private ProgressAnalytics.Summary learning = ProgressAnalytics.summarize(List.of(), today());
  private Map<String, Double> weights = Map.of();
  private boolean discipline = false;
  private LocalDate revisionDate = null;
  private String mode = "standard";
  private static final String DISCIPLINE_KEY = "rrb.mock.discipline.v1",
      REVISION_KEY = "rrb.mock.revision.v1";

  private static LocalDate today() {
    return LocalDate.now(ZoneId.of("Asia/Kolkata"));
  }

  private void mountTools() {
    Div tools = new Div();
    tools.setWidthFull();
    body.add(tools);
    tools.getElement().executeJs("window.RailMockTools.mount(this)");
  }

  private String reviewFilter = "Wrong and skipped", reviewSection = "All sections";

  public MockView(QuestionBank bank, GeneratedQuestionService generator, LocalResults results) {
    this.bank = bank;
    this.generator = generator;
    this.results = results;
    reg = VaadinSession.getCurrent().getAttribute(Registration.class);
    qs = reg == null ? bank.questions() : reg.questions();
    setWidthFull();
    setPadding(true);
    setSpacing(true);
    setMaxWidth("980px");
    addClassName("mock-shell");
    setAlignItems(Alignment.STRETCH);
    title.setText("RailMockMitra");
    title.addClassName("brand-title");
    Span subtitle = new Span("PRACTICE STUDIO");
    subtitle.addClassName("eyebrow");
    VerticalLayout brand = new VerticalLayout(subtitle, title);
    brand.setPadding(false);
    brand.setSpacing(false);
    candidate.addClassName("candidate-pill");
    candidate.setVisible(reg != null);
    if (reg != null) candidate.setText(reg.name());
    HorizontalLayout mast = new HorizontalLayout(brand, candidate);
    mast.addClassName("masthead");
    mast.setWidthFull();
    mast.setAlignItems(Alignment.CENTER);
    mast.setJustifyContentMode(JustifyContentMode.BETWEEN);
    add(mast);
    body.setPadding(false);
    body.setSpacing(true);
    body.setWidthFull();
    body.addClassName("mock-body");
    add(body);
    Span credit = new Span("Independent RRB NTPC UG practice · RailMockMitra");
    credit.addClassName("site-credit");
    add(credit);
    getElement().executeJs("window.RailMockTools.initialize()");
    a = VaadinSession.getCurrent().getAttribute(Attempt.class);
    if (reg != null) mode = reg.mode();
    if (a == null || reg == null) {
      a = null;
      home();
    } else if (a.submitted()) review();
    else if (!"standard".equals(mode)) exam();
    else disqualify("Exam page was reloaded or reopened.");
  }

  private void home() {
    leaveExamLayout();
    body.removeAll();
    candidate.setVisible(false);
    H3 heading = new H3("Your next step starts here");
    Span eyebrow = new Span("RRB NTPC UNDERGRADUATE • CBT-1");
    eyebrow.addClassName("eyebrow");
    VerticalLayout hero =
        new VerticalLayout(
            eyebrow,
            heading,
            new Paragraph("100 questions · 90 minutes · +1 correct / −⅓ wrong"),
            new Paragraph("Maths 30 • Reasoning 30 • General Awareness 40"));
    hero.addClassName("hero");
    hero.setWidthFull();
    body.add(hero);
    VerticalLayout card = new VerticalLayout();
    card.addClassName("panel");
    card.setWidthFull();
    TextField name = new TextField("Candidate name");
    name.setMaxLength(80);
    name.setWidthFull();
    name.setPlaceholder("Enter your full name");
    TextField mobile = new TextField("Mobile number (optional)");
    mobile.setMaxLength(10);
    mobile.setWidthFull();
    mobile.setHelperText("Not required; not saved in reports.");
    Checkbox anonymous = new Checkbox("Practice anonymously");
    anonymous.addValueChangeListener(e -> name.setEnabled(!e.getValue()));
    Select<Integer> mock = new Select<>();
    mock.setLabel("Difficulty level");
    mock.setItems(1, 2, 3);
    mock.setItemLabelGenerator(Registration::level);
    mock.setValue(1);
    mock.setWidthFull();
    Select<String> source = new Select<>();
    source.setLabel("Question source");
    source.setItems("PDF previous papers · Instant", "Generated mixed paper · Instant");
    source.setValue("PDF previous papers · Instant");
    source.setWidthFull();
    Select<String> practiceMode = new Select<>();
    practiceMode.setLabel("Practice mode");
    practiceMode.setItems(
        "Standard CBT (90 min)", "Untimed practice", "Pressure drill (20 questions / 15 min)");
    practiceMode.setValue("Standard CBT (90 min)");
    practiceMode.setWidthFull();
    Checkbox adaptive = new Checkbox("Adapt mixed questions to weak topics", true);
    Checkbox disciplineToggle =
        new Checkbox("Optional discipline mode: revision after 3 missed days");
    Span recommended = new Span();
    recommended.addClassName("muted");
    Span availability = new Span("Loading practice settings…");
    availability.addClassName("muted");
    Span status = new Span();
    status.addClassName("error-text");
    Button start = new Button("Continue to exam rules  →");
    start.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
    start.setWidthFull();
    start.setEnabled(false);
    Runnable updateLevel =
        () -> {
          boolean archive = !"Generated mixed paper · Instant".equals(source.getValue());
          mock.setVisible(!archive);
          int n = mock.getValue() == null ? 1 : mock.getValue();
          availability.setText(
              archive
                  ? "100 verified archived UG CBT-1 questions • mixed difficulty • no API wait."
                  : Registration.level(n)
                      + " • 50 previous-year UG + 50 new syllabus-style questions, generated"
                      + " locally.");
        };
    source.addValueChangeListener(e -> updateLevel.run());
    updateLevel.run();
    mock.addValueChangeListener(e -> updateLevel.run());
    practiceMode.addValueChangeListener(
        e -> {
          boolean drill = practiceMode.getValue().startsWith("Pressure");
          source.setEnabled(!drill);
          mock.setEnabled(!drill);
        });
    disciplineToggle.addValueChangeListener(
        e -> {
          discipline = e.getValue();
          if (e.isFromClient()) WebStorage.setItem(DISCIPLINE_KEY, Boolean.toString(discipline));
        });
    WebStorage.getItem(
        DISCIPLINE_KEY,
        v -> {
          discipline = "true".equals(v);
          disciplineToggle.setValue(discipline);
        });
    WebStorage.getItem(
        REVISION_KEY,
        v -> {
          try {
            revisionDate = LocalDate.parse(v);
          } catch (Exception ignored) {
          }
        });
    WebStorage.getItem(
        LocalResults.QUESTIONS_KEY,
        value -> {
          seenQuestions = results.seen(value);
          WebStorage.getItem(
              LocalResults.STORAGE_KEY,
              oldReports -> {
                learning = ProgressAnalytics.summarize(results.read(oldReports), today());
                if (learning.attemptCount() > 0) {
                  mock.setValue(learning.recommendedLevel());
                  recommended.setText(
                      "Recommended: "
                          + Registration.level(learning.recommendedLevel())
                          + " (average of latest 3 completed standard mocks). You can change"
                          + " this.");
                }
                // Preserve prior version's starter-paper history for an upgraded browser.
                if (value == null
                    && results.read(oldReports).stream()
                        .anyMatch(r -> "Mock 01".equals(r.paper()) || "Simple".equals(r.paper()))) {
                  seenQuestions =
                      bank.questions().stream()
                          .map(q -> new LocalResults.SeenQuestion(q.section(), q.q()))
                          .toList();
                }
                updateLevel.run();
                start.setEnabled(true);
              });
        });
    start.addClickListener(
        e -> {
          if (!anonymous.getValue() && name.getValue().isBlank()) {
            status.setText("Enter your name or choose anonymous mode.");
            return;
          }
          if (!mobile.getValue().isBlank() && !mobile.getValue().matches("[6-9][0-9]{9}")) {
            status.setText("Leave mobile blank or enter a valid 10-digit Indian number.");
            return;
          }
          mode =
              practiceMode.getValue().startsWith("Pressure")
                  ? "drill"
                  : practiceMode.getValue().startsWith("Untimed") ? "practice" : "standard";
          if ("standard".equals(mode)
              && ProgressAnalytics.disciplineLocked(discipline, learning, revisionDate, today())) {
            status.setText(
                "Optional discipline is on. Complete an untimed practice session today, or switch"
                    + " this setting off.");
            return;
          }
          weights = adaptive.getValue() ? ProgressAnalytics.adaptiveWeights(learning) : Map.of();
          int level =
              "PDF previous papers · Instant".equals(source.getValue())
                  ? 4
                  : mock.getValue() == null ? 1 : mock.getValue();
          if ("drill".equals(mode)) level = 3;
          String person = anonymous.getValue() ? "Anonymous" : name.getValue().strip();
          consentPage(person, level);
        });
    card.add(
        new H3("Registration"),
        name,
        anonymous,
        mobile,
        practiceMode,
        source,
        mock,
        recommended,
        adaptive,
        disciplineToggle,
        availability,
        status,
        start,
        new Button("My Progress", e -> progressDashboard()),
        new Button("View saved score reports", e -> history()),
        new Button("Reset question history", e -> resetQuestionHistory()));
    body.add(card);
    mountTools();
  }

  private void resetQuestionHistory() {
    Dialog dialog = new Dialog();
    dialog.setHeaderTitle("Reset question history?");
    dialog.add(
        new Paragraph(
            "Previously seen questions can appear again. Saved score reports and feedback will not"
                + " be deleted."));
    dialog
        .getFooter()
        .add(
            new Button("Cancel", e -> dialog.close()),
            new Button(
                "Reset question history",
                e -> {
                  WebStorage.setItem(LocalResults.QUESTIONS_KEY, "[]");
                  seenQuestions = List.of();
                  dialog.close();
                  home();
                  com.vaadin.flow.component.notification.Notification.show(
                      "Question history reset. Saved scores are unchanged.");
                }));
    dialog.open();
  }

  private void consentPage(String person, int level) {
    body.removeAll();
    candidate.setText(person);
    candidate.setVisible(true);
    if (!"standard".equals(mode)) {
      VerticalLayout intro =
          new VerticalLayout(
              new H3("drill".equals(mode) ? "Pressure drill" : "Untimed practice"),
              new Paragraph(
                  "drill".equals(mode)
                      ? "20 new Hard maths and reasoning questions in 15 minutes. A separate"
                          + " practice score; standard CBT scores are unchanged."
                      : "No exam countdown. Elapsed time per question is tracked. This is separate"
                          + " from the 90-minute standard CBT and does not use camera or"
                          + " microphone."));
      intro.addClassName("panel");
      Button beginPractice =
          new Button(
              "Start practice",
              e -> {
                try {
                  List<Question> paper =
                      "drill".equals(mode)
                          ? generator.drill(seenQuestions, weights)
                          : level == 4
                              ? generator.archivedPaper(seenQuestions)
                              : generator.localPaper(level, seenQuestions, weights);
                  begin(person, level, paper);
                } catch (Exception ex) {
                  com.vaadin.flow.component.notification.Notification.show(
                      "Not enough unseen questions. Return to registration or reset question"
                          + " history.");
                }
              });
      intro.add(beginPractice, new Button("Back", e -> home()));
      body.add(intro);
      return;
    }
    VerticalLayout card = new VerticalLayout();
    card.setWidthFull();
    card.addClassName("panel");
    card.add(
        new H3("Terms & Conditions"),
        new Paragraph("Dear " + person + ","),
        new Paragraph(
            "Welcome to the "
                + Registration.level(level)
                + " practice test. Read these rules before starting."));
    var rules = new UnorderedList();
    for (String rule :
        List.of(
            "100 questions in 90 minutes. Your timer starts only after you press Begin exam.",
            "Each correct answer earns 1 mark; each incorrect answer deducts one-third; unattempted"
                + " answers earn zero.",
            "Optional hints are for practice. After submission, review the verified answer key and"
                + " available worked explanations. PDF-only mode uses archived answer keys and"
                + " available worked explanations. Answers are locked on submission.",
            "Camera and microphone permission is required for a local-only preview and activity"
                + " indicator. No audio or video is recorded, uploaded, or stored.",
            "Keep this exam tab open. Switching apps or tabs for more than 3 seconds, reloading, or"
                + " stopping camera/microphone access ends the exam as disqualified. Physical use"
                + " of another device cannot be reliably detected by a browser.",
            "Before Begin, three face samples are compared locally to establish a temporary"
                + " reference. During the practice test, a different face, multiple faces, absence"
                + " or an unclear camera view triggers a 60-second warning; persistent failure ends"
                + " the attempt. This is an approximate same-session continuity check, not identity"
                + " verification. Face comparisons stay on your device in temporary browser memory"
                + " and are erased when the attempt ends. No photos, videos or face descriptors are"
                + " saved or uploaded.",
            "Request a break before leaving the camera: up to two automatically approved breaks in"
                + " any rolling hour. Break duration is unrestricted, but the exam timer continues"
                + " and the exam tab must remain open. Resume when ready.",
            "Full screen is optional where supported. You may exit full screen without leaving the"
                + " exam tab.",
            "Previous-paper mode uses 100 archived UG CBT-1 response-sheet questions (mixed"
                + " difficulty, no API). Generated mixed mode uses 50 archived and 50 new locally"
                + " generated practice questions; neither mode needs an external AI API. History"
                + " covers observed matches in 86 archived papers only; this is not an official RRB"
                + " exam.",
            "Your candidate name is used in this session and saved with your score report in this"
                + " browser. A phone number is optional and is not used for generating papers or"
                + " stored in score reports.")) rules.add(new ListItem(rule));
    card.add(rules, new Paragraph("Regards, Team RailMockMitra"));
    Checkbox agree = new Checkbox("I have read and accept the terms and conditions.");
    Button accept = new Button("OK, I agree →");
    accept.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
    accept.setWidthFull();
    accept.setEnabled(false);
    agree.addValueChangeListener(e -> accept.setEnabled(e.getValue()));
    Span status = new Span();
    status.addClassName("muted");
    Button back = new Button("Back to registration", e -> home());
    Button archiveFallback = new Button("Start instant previous-paper practice instead");
    archiveFallback.setWidthFull();
    archiveFallback.setVisible(false);
    archiveFallback.addClickListener(
        e -> {
          if (!agree.getValue() || !archiveFallback.isEnabled()) return;
          archiveFallback.setEnabled(false);
          accept.setEnabled(false);
          try {
            welcome(person, 4, generator.archivedPaper(List.copyOf(seenQuestions)));
          } catch (Exception ex) {
            status.setText(
                "Not enough unseen archived questions. Go back and choose a different source.");
            back.setEnabled(true);
            archiveFallback.setEnabled(true);
            accept.setEnabled(true);
          }
        });
    accept.addClickListener(
        e -> {
          if (!agree.getValue() || !accept.isEnabled()) return;
          accept.setEnabled(false);
          back.setEnabled(false);
          agree.setEnabled(false);
          archiveFallback.setVisible(false);
          if (level == 4) {
            try {
              welcome(person, 4, generator.archivedPaper(List.copyOf(seenQuestions)));
            } catch (Exception ex) {
              status.setText(
                  "Not enough unseen archived questions. Go back and choose a different source.");
              back.setEnabled(true);
              agree.setEnabled(true);
              accept.setEnabled(true);
            }
            return;
          }
          try {
            welcome(
                person, level, generator.localPaper(level, List.copyOf(seenQuestions), weights));
          } catch (Exception ex) {
            status.setText(
                "Not enough unseen mixed questions. No timer started. Choose previous-paper"
                    + " practice or return to registration.");
            accept.setEnabled(true);
            agree.setEnabled(true);
            back.setEnabled(true);
            archiveFallback.setVisible(true);
            archiveFallback.setEnabled(true);
          }
        });
    card.add(agree, status, accept, archiveFallback, back);
    body.add(card);
  }

  private void welcome(String person, int level, List<Question> questions) {
    body.removeAll();
    VerticalLayout card = new VerticalLayout();
    card.addClassName("panel");
    card.setWidthFull();
    card.add(
        new H2("All the best, " + person + "!"),
        new Paragraph(Registration.level(level) + " • 100 questions • 90 minutes"),
        new Paragraph(
            "Your paper is ready. Enable your camera and microphone and capture your reference face"
                + " for this attempt. Keep only your face visible in good light. The exam timer has"
                + " not started. No photos or face descriptors are stored or uploaded."));
    proctorGranted = false;
    permissionStatus = new Span("Camera and microphone not enabled");
    permissionStatus.addClassName("muted");
    permissionStatus.getElement().setAttribute("data-proctor-enrollment", "");
    Button enable = new Button("Enable camera, mic & capture face");
    enable.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    enable.setWidthFull();
    // Media API runs in the browser; no MediaRecorder, network or media payloads.
    enable.getElement().executeJs("window.RailMockBrowser.bindEnrollment.call(this)");
    beginButton =
        new Button(
            "Begin exam  →",
            e -> {
              if (proctorGranted) begin(person, level, questions);
            });
    beginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
    beginButton.setWidthFull();
    beginButton.setEnabled(false);
    // Fullscreen must be requested directly within a trusted user click.
    beginButton.getElement().executeJs("window.RailMockBrowser.bindEnterFullscreen.call(this)");
    card.add(
        ExamComponents.proctorPanel(),
        permissionStatus,
        enable,
        beginButton,
        new Button(
            "Back to registration",
            e -> {
              stopProctor();
              home();
            }));
    body.add(card);
    attachPreview();
  }

  @ClientCallable
  public void proctorReady() {
    if (beginButton != null && beginButton.isAttached() && permissionStatus != null) {
      proctorGranted = true;
      beginButton.setEnabled(true);
      permissionStatus.setText(
          "Camera, microphone and temporary face reference ready. Begin exam when ready.");
      attachPreview();
    }
  }

  @ClientCallable
  public void proctorDenied(String message) {
    if (beginButton != null && beginButton.isAttached() && permissionStatus != null) {
      proctorGranted = false;
      beginButton.setEnabled(false);
      permissionStatus.setText(
          message == null || message.length() > 200
              ? "Camera, mic or face comparison unavailable. Allow permissions and retry."
              : message);
    }
  }

  private void attachPreview() {
    getElement().executeJs("window.RailMockBrowser.attachPreview.call(this)");
  }

  private void startProctor() {
    getElement().executeJs("window.RailMockBrowser.startProctor.call(this)");
  }

  private void stopProctor() {
    proctorGranted = false;
    getElement().executeJs("window.RailMockBrowser.stopProctor.call(this)");
  }

  @ClientCallable
  public void proctorViolation(String reason) {
    if (a == null || a.submitted()) return;
    if (reason != null && reason.startsWith("Face")) {
      if (!a.breakActive()) {
        String message =
            reason.contains("mismatch")
                ? "Face mismatch persisted for 60 seconds."
                : reason.contains("multiple faces")
                    ? "Multiple faces detected for 60 seconds."
                    : reason.contains("unclear")
                        ? "Face view was unclear for 60 seconds."
                        : reason.contains("unavailable")
                            ? "Face comparison unavailable for 60 seconds."
                            : "Face not detected for 60 seconds.";
        disqualify(message);
      }
    } else
      disqualify(
          reason != null && reason.startsWith("Camera")
              ? "Camera or microphone access ended."
              : "Exam tab or app was left for more than 3 seconds.");
  }

  private void leaveExamLayout() {
    removeClassName("exam-mode");
    setMaxWidth("980px");
    body.removeClassName("exam-body");
    body.setSpacing(true);
  }

  private void disqualify(String reason) {
    stopProctor();
    UI.getCurrent().setPollInterval(-1);
    leaveExamLayout();
    VaadinSession.getCurrent().setAttribute(Attempt.class, null);
    VaadinSession.getCurrent().setAttribute(Registration.class, null);
    a = null;
    reg = null;
    candidate.setVisible(false);
    title.setText("RailMockMitra");
    body.removeAll();
    VerticalLayout card =
        new VerticalLayout(
            new H2("Exam disqualified"),
            new Paragraph(reason),
            new Paragraph("Your attempt has ended. No score has been saved."),
            new Button("Return to registration", e -> home()));
    card.addClassName("panel");
    body.add(card);
  }

  private void begin(String name, int paper, List<Question> questions) {
    reg = Registration.create(name, paper, questions, mode);
    qs = reg.questions();
    title.setText("RailMockMitra · " + reg.label());
    candidate.setText(reg.name());
    candidate.setVisible(true);
    currentReport = null;
    logStatus = "";
    try {
      WebStorage.setItem(
          LocalResults.QUESTIONS_KEY, results.recordQuestions(seenQuestions, questions));
    } catch (Exception ignored) {
    }
    a =
        "practice".equals(mode)
            ? Attempt.untimed(qs.size(), System.currentTimeMillis())
            : new Attempt(
                qs.size(),
                System.currentTimeMillis(),
                "drill".equals(mode) ? 15 * 60 * 1000L : 90 * 60 * 1000L);
    VaadinSession.getCurrent().setAttribute(Registration.class, reg);
    VaadinSession.getCurrent().setAttribute(Attempt.class, a);
    exam();
    if ("standard".equals(mode)) startProctor();
  }

  private void exam() {
    if (!"practice".equals(mode) && a.remaining(System.currentTimeMillis()) == 0) {
      finish();
      return;
    }
    addClassName("exam-mode");
    setMaxWidth("none");
    body.addClassName("exam-body");
    body.setSpacing(false);
    body.removeAll();
    timer.addClassName("timer-pill");
    if ("drill".equals(mode)) timer.getStyle().set("background", "#b91c1c").set("color", "white");
    else {
      timer.getStyle().remove("background");
      timer.getStyle().remove("color");
    }
    HorizontalLayout top = new HorizontalLayout(progress, timer);
    top.addClassName("exam-status");
    top.setWidthFull();
    top.setJustifyContentMode(JustifyContentMode.BETWEEN);
    Button full = new Button("Full screen");
    full.addClassName("fullscreen-control");
    full.getElement().executeJs("window.RailMockBrowser.bindToggleFullscreen.call(this)");
    top.add(full);
    addOrUpdateHeader();
    body.add(top);
    Span faceAlert = new Span();
    faceAlert.addClassName("face-warning-strip");
    faceAlert.getElement().setAttribute("data-proctor-alert", "");
    faceAlert.getElement().setAttribute("aria-live", "polite");
    faceAlert.getElement().setAttribute("hidden", "");
    body.add(faceAlert);
    HorizontalLayout tabs = new HorizontalLayout();
    tabs.setWidthFull();
    tabs.addClassName("cbt-sections");
    for (String section : List.of("Mathematics", "Reasoning", "General Awareness")) {
      int first = -1;
      for (int i = 0; i < qs.size(); i++)
        if (qs.get(i).section().equals(section)) {
          first = i;
          break;
        }
      if (first < 0) continue;
      final int sectionStart = first;
      Button tab =
          new Button(
              section,
              e -> {
                a.go(sectionStart);
                exam();
              });
      tab.addThemeVariants(ButtonVariant.LUMO_SMALL);
      if (qs.get(a.current()).section().equals(section))
        tab.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
      tabs.add(tab);
    }
    body.add(tabs);
    Button requestBreak =
        new Button(
            a.breakActive() ? "Resume Exam" : "Request Break",
            e -> {
              if (a.breakActive()) {
                a.resume();
                exam();
              } else requestBreak();
            });
    requestBreak.addClassName("break-button");
    if ("standard".equals(mode)) top.add(requestBreak);
    getElement().executeJs("window.RailMockBrowser.setBreak.call(this,$0);", a.breakActive());
    Question q = qs.get(a.current());
    int idx = a.current();
    Div workspace = new Div();
    workspace.addClassName("cbt-workspace");
    VerticalLayout left = new VerticalLayout();
    left.setPadding(false);
    left.setSpacing(false);
    left.addClassName("cbt-question-pane");
    Span qLabel = new Span("Question No. " + q.id());
    qLabel.addClassName("cbt-question-number");
    Span topic = new Span(q.section() + " · " + q.topic());
    topic.addClassName("cbt-topic");
    HorizontalLayout qHeader = new HorizontalLayout(qLabel, topic);
    qHeader.setWidthFull();
    qHeader.addClassName("cbt-question-header");
    left.add(qHeader);
    VerticalLayout questionCard = new VerticalLayout();
    questionCard.setWidthFull();
    questionCard.addClassName("cbt-question-content");
    questionCard.add(new H3(q.q()));
    RadioButtonGroup<Integer> choices = new RadioButtonGroup<>();
    choices.setItems(0, 1, 2, 3);
    choices.setItemLabelGenerator(i -> q.options().get(i));
    choices.setWidthFull();
    choices.addThemeVariants(RadioGroupVariant.LUMO_VERTICAL);
    choices.addClassName("cbt-options");
    if (a.answer(idx) != null) choices.setValue(a.answer(idx));
    choices.addValueChangeListener(
        e -> {
          a.choose(idx, e.getValue());
          refreshPalette();
          addOrUpdateHeader();
        });
    questionCard.add(choices);
    Paragraph hintText = new Paragraph(q.hint());
    hintText.setVisible(a.hintSeen(idx));
    Button hint = new Button(a.hintSeen(idx) ? "Hide hint" : "Show hint / formula");
    hint.addClassName("cbt-hint");
    hint.addClickListener(
        e -> {
          if (hintText.isVisible()) {
            hintText.setVisible(false);
            hint.setText("Show hint / formula");
          } else {
            a.hint(idx);
            hintText.setVisible(true);
            hint.setText("Hide hint");
          }
        });
    if (reg.paper() != 3 || "practice".equals(mode)) questionCard.add(hint, hintText);
    left.add(questionCard);
    VerticalLayout right = new VerticalLayout();
    right.setPadding(false);
    right.setSpacing(false);
    right.addClassName("cbt-side");
    if (paletteOpen) right.addClassName("palette-open");
    if ("standard".equals(mode)) right.add(ExamComponents.proctorPanel());
    right.add(ExamComponents.historyPanel(q));
    buildPalette();
    palette.setEnabled(!a.breakActive());
    right.add(palette);
    if (a.breakActive()) {
      left.setEnabled(false);
      tabs.setEnabled(false);
      Div breakCard = new Div();
      breakCard.addClassName("break-card");
      breakCard.add(
          new H2("Break approved"),
          new Paragraph(
              "Your exam timer is still running. Return to the camera and tap Resume Exam when"
                  + " ready."));
      workspace.add(breakCard, right);
    } else workspace.add(left, right);
    body.add(workspace);
    HorizontalLayout nav = new HorizontalLayout();
    nav.setWidthFull();
    nav.addClassName("cbt-nav");
    Button prev =
        new Button(
            "Previous",
            e -> {
              a.go(idx - 1);
              exam();
            });
    prev.setEnabled(idx > 0);
    Button clear =
        new Button(
            "Clear Response",
            e -> {
              a.choose(idx, null);
              choices.clear();
              refreshPalette();
              addOrUpdateHeader();
            });
    Button mark =
        new Button(
            a.marked(idx) ? "Unmark Review" : "Mark for Review & Next",
            e -> {
              if (a.marked(idx)) {
                a.mark(idx);
              } else {
                a.mark(idx);
                if (idx + 1 < a.count()) a.go(idx + 1);
              }
              exam();
            });
    Button next =
        new Button(
            idx == a.count() - 1 ? "Review / Submit" : "Save & Next",
            e -> {
              if (idx == a.count() - 1) askSubmit();
              else {
                a.go(idx + 1);
                exam();
              }
            });
    next.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    Button toggle =
        new Button(
            paletteOpen ? "Hide Palette" : "Palette",
            e -> {
              paletteOpen = !paletteOpen;
              if (paletteOpen) right.addClassName("palette-open");
              else right.removeClassName("palette-open");
            });
    toggle.addClassName("cbt-palette-toggle");
    Button submit = new Button("Submit", e -> askSubmit());
    submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    submit.addClassName("cbt-submit");
    nav.add(prev, mark, clear, toggle, next, submit);
    if (a.breakActive()) {
      prev.setEnabled(false);
      mark.setEnabled(false);
      clear.setEnabled(false);
      toggle.setEnabled(false);
      next.setEnabled(false);
    }
    body.add(nav);
    refreshPalette();
    attachPreview();
    startPolling();
  }

  private void addOrUpdateHeader() {
    long sec = a.remaining(System.currentTimeMillis());
    if ("practice".equals(mode)) {
      long elapsed = a.timeMillis(a.current()) / 1000;
      timer.setText(String.format("Question time: %02d:%02d", elapsed / 60, elapsed % 60));
    } else timer.setText(String.format("Time left : %02d:%02d", sec / 60, sec % 60));
    progress.setText("Marks: +1 correct · −1/3 wrong | " + a.answered() + " answered");
  }

  private void startPolling() {
    UI ui = UI.getCurrent();
    ui.setPollInterval(1000);
    if (!pollRegistered) {
      pollRegistered = true;
      ui.addPollListener(
          e -> {
            if (a != null && !a.submitted()) {
              addOrUpdateHeader();
              if (!"practice".equals(mode) && a.remaining(System.currentTimeMillis()) == 0)
                finish();
            }
          });
    }
  }

  private void buildPalette() {
    palette.removeAll();
    palette.setPadding(false);
    palette.setSpacing(false);
    palette.addClassName("cbt-palette");
    tiles.clear();
    Div legend = new Div();
    legend.addClassName("cbt-legend");
    statusAnswered.setClassName("legend-answer");
    statusNotAnswered.setClassName("legend-notanswered");
    statusUnseen.setClassName("legend-unseen");
    statusMarked.setClassName("legend-mark");
    statusMarkedAnswered.setClassName("legend-markanswer");
    legend.add(statusAnswered, statusNotAnswered, statusUnseen, statusMarked, statusMarkedAnswered);
    palette.add(legend);
    H4 heading = new H4("Choose a question");
    heading.addClassName("palette-heading");
    palette.add(heading);
    Div grid = new Div();
    grid.addClassName("cbt-grid");
    for (int i = 0; i < qs.size(); i++) {
      int n = i;
      Button tile =
          new Button(
              String.valueOf(i + 1),
              e -> {
                a.go(n);
                paletteOpen = false;
                exam();
              });
      tile.addClassName("cbt-tile");
      tile.setAriaLabel("Question " + (i + 1));
      tiles.add(tile);
      grid.add(tile);
    }
    palette.add(grid);
    refreshPalette();
  }

  private void refreshPalette() {
    if (tiles.size() != qs.size()) return;
    int answered = 0, unseen = 0, notanswered = 0, marked = 0, markedAnswered = 0;
    for (int i = 0; i < tiles.size(); i++) {
      Button b = tiles.get(i);
      b.removeClassNames(
          "tile-answer",
          "tile-notanswered",
          "tile-unseen",
          "tile-mark",
          "tile-markanswer",
          "tile-current");
      String status;
      if (a.marked(i) && a.answer(i) != null) {
        status = "markanswer";
        markedAnswered++;
      } else if (a.marked(i)) {
        status = "mark";
        marked++;
      } else if (a.answer(i) != null) {
        status = "answer";
        answered++;
      } else if (a.visited(i)) {
        status = "notanswered";
        notanswered++;
      } else {
        status = "unseen";
        unseen++;
      }
      b.addClassName("tile-" + status);
      if (i == a.current()) b.addClassName("tile-current");
    }
    statusAnswered.setText(answered + " Answered");
    statusNotAnswered.setText(notanswered + " Not answered");
    statusUnseen.setText(unseen + " Not visited");
    statusMarked.setText(marked + " Marked for review");
    statusMarkedAnswered.setText(markedAnswered + " Answered & marked");
  }

  private void requestBreak() {
    Dialog d = new Dialog();
    d.setHeaderTitle("Request a break");
    long now = System.currentTimeMillis();
    int remaining = a.breaksRemaining(now);
    d.add(
        new Paragraph("Remaining approvals in the last rolling hour: " + remaining),
        new Paragraph(
            "The exam timer keeps running during your break. Keep this tab open. Return to camera"
                + " and select Resume Exam when ready."));
    Button cancel = new Button("Cancel", e -> d.close());
    Button apply =
        new Button(
            "Apply for approval",
            e -> {
              if (a.requestBreak(System.currentTimeMillis())) {
                d.close();
                exam();
              } else {
                d.close();
                com.vaadin.flow.component.notification.Notification.show(
                    "Break not approved: hourly limit reached or exam has ended.");
              }
            });
    apply.setEnabled(remaining > 0);
    apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    d.getFooter().add(cancel, apply);
    d.open();
  }

  private void askSubmit() {
    Dialog d = new Dialog();
    d.setHeaderTitle("Submit mock test?");
    d.add(
        new Paragraph(
            a.answered()
                + " answered; "
                + (a.count() - a.answered())
                + " skipped. After submission your answers are locked."));
    Button cancel = new Button("Continue exam", e -> d.close());
    Button yes =
        new Button(
            "Submit",
            e -> {
              d.close();
              finish();
            });
    yes.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    d.getFooter().add(cancel, yes);
    d.open();
  }

  private void finish() {
    if (!a.submitted()) {
      a.submit();
      currentReport = results.report(reg, a, "", mode);
      if ("practice".equals(mode) && a.answered() > 0) {
        revisionDate = today();
        WebStorage.setItem(REVISION_KEY, revisionDate.toString());
      }
    }
    stopProctor();
    UI.getCurrent().setPollInterval(-1);
    review();
  }

  private void saveReport(LocalResults.Report report, Span status) {
    WebStorage.getItem(
        LocalResults.STORAGE_KEY,
        value -> {
          try {
            String json = results.upsert(value, report);
            WebStorage.setItem(LocalResults.STORAGE_KEY, json);
            WebStorage.getItem(
                LocalResults.STORAGE_KEY,
                check -> {
                  boolean found =
                      results.read(check).stream().anyMatch(r -> r.id().equals(report.id()));
                  logStatus =
                      found ? "Saved in this browser." : "Could not confirm browser storage.";
                  status.setText(logStatus);
                });
          } catch (Exception e) {
            status.setText("Could not store result in this browser.");
          }
        });
  }

  private Anchor download(LocalResults.Report r) {
    StreamResource resource =
        new StreamResource(
            "RRB-" + r.paper().replace(" ", "-") + "-Score.pdf",
            () -> new ByteArrayInputStream(results.pdf(r)));
    resource.setContentType("application/pdf");
    Anchor anchor = new Anchor(resource, "Download score PDF ↓");
    anchor.getElement().setAttribute("download", true);
    anchor
        .getStyle()
        .set("display", "inline-block")
        .set("padding", "0.8rem 1.2rem")
        .set("background", "#16697a")
        .set("color", "white")
        .set("border-radius", "0.7rem")
        .set("font-weight", "700");
    return anchor;
  }

  private void history() {
    body.removeAll();
    body.add(
        new H3("Saved score reports"),
        new Paragraph(
            "Reports are stored only in this browser. Clearing browser data removes them. Download"
                + " or share a PDF to keep a copy."));
    VerticalLayout list = new VerticalLayout();
    list.setWidthFull();
    body.add(list);
    WebStorage.getItem(
        LocalResults.STORAGE_KEY,
        value -> {
          var stored = results.read(value);
          if (stored.isEmpty()) list.add(new Paragraph("No saved reports yet."));
          for (var report : stored) {
            VerticalLayout card =
                new VerticalLayout(
                    new H4(report.name() + " • " + report.paper()),
                    new Span(report.submittedAt()),
                    new Paragraph(
                        String.format(
                            Locale.ROOT,
                            "%.2f / %d · %d attempted · %d skipped",
                            report.score(),
                            report.attempted() + report.skipped(),
                            report.attempted(),
                            report.skipped())),
                    download(report));
            card.setWidthFull();
            card.getStyle()
                .set("border", "1px solid var(--lumo-contrast-20pct)")
                .set("border-radius", "0.8rem");
            list.add(card);
          }
        });
    Button clear =
        new Button(
            "Clear saved history",
            e -> {
              Dialog d = new Dialog();
              d.setHeaderTitle("Delete reports stored on this device?");
              d.getFooter()
                  .add(
                      new Button("Cancel", x -> d.close()),
                      new Button(
                          "Delete",
                          x -> {
                            WebStorage.removeItem(LocalResults.STORAGE_KEY);
                            d.close();
                            history();
                          }));
              d.open();
            });
    body.add(
        new Button(
            "Back",
            e -> {
              if (a != null && a.submitted()) review();
              else home();
            }),
        clear);
  }

  private void review() {
    leaveExamLayout();
    body.removeAll();
    Attempt.Result r = a.result(qs, null);
    body.add(new H2(reg.name() + " • " + reg.label()));
    body.add(new Span("Test ID: " + reg.id()));
    H2 score = new H2(String.format(Locale.ROOT, "Score %.2f / %d", r.score(), a.count()));
    score.getStyle().set("color", "#16697a");
    body.add(score);
    body.add(new Paragraph("Attempted: " + a.answered() + " · Not attempted: " + r.skipped()));
    Details numbers =
        new Details(
            "Question numbers",
            new VerticalLayout(
                new Paragraph("Attempted: " + LocalResults.numbers(a, true)),
                new Paragraph("Not attempted: " + LocalResults.numbers(a, false))));
    body.add(numbers);
    if (currentReport == null) currentReport = results.report(reg, a, "", mode);
    Span saved = new Span(logStatus);
    body.add(saved);
    if (logStatus.isBlank()) saveReport(currentReport, saved);
    TextArea feedback = new TextArea("Feedback (optional)");
    feedback.setWidthFull();
    feedback.setMaxLength(500);
    feedback.setValue(currentReport.feedback());
    VerticalLayout reportActions = new VerticalLayout(download(currentReport));
    reportActions.setPadding(false);
    Button sendFeedback =
        new Button(
            "Save feedback",
            e -> {
              var old = currentReport;
              currentReport = old.withFeedback(feedback.getValue());
              saveReport(currentReport, saved);
              reportActions.removeAll();
              reportActions.add(download(currentReport));
            });
    sendFeedback.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    body.add(
        feedback,
        sendFeedback,
        reportActions,
        new Button("View saved reports", e -> history()),
        new Button("My Progress", e -> progressDashboard()));
    body.add(
        new Paragraph(
            "Correct: " + r.correct() + " · Wrong: " + r.wrong() + " · Skipped: " + r.skipped()));
    body.add(
        new Paragraph(
            String.format(
                Locale.ROOT, "Accuracy %.1f%% · Hints used %d", r.accuracy(), a.hintsUsed())));
    for (String section : List.of("Mathematics", "Reasoning", "General Awareness")) {
      Attempt.Result s = a.result(qs, section);
      body.add(
          new Span(
              String.format(
                  Locale.ROOT,
                  "%s: %.2f marks · %d correct · %d wrong · %d skipped",
                  section,
                  s.score(),
                  s.correct(),
                  s.wrong(),
                  s.skipped())));
    }
    HorizontalLayout filters = new HorizontalLayout();
    filters.getStyle().set("flex-wrap", "wrap");
    Select<String> f = new Select<>();
    f.setLabel("Review");
    f.setItems("Wrong and skipped", "Wrong only", "Skipped only", "Correct only", "All questions");
    f.setValue(reviewFilter);
    f.addValueChangeListener(
        e -> {
          reviewFilter = e.getValue();
          review();
        });
    Select<String> s = new Select<>();
    s.setLabel("Section");
    s.setItems("All sections", "Mathematics", "Reasoning", "General Awareness");
    s.setValue(reviewSection);
    s.addValueChangeListener(
        e -> {
          reviewSection = e.getValue();
          review();
        });
    filters.add(f, s);
    body.add(filters);
    int shown = 0;
    for (int i = 0; i < qs.size(); i++) {
      Question q = qs.get(i);
      Integer selected = a.answer(i);
      boolean wrong = selected != null && selected != q.answer(),
          skipped = selected == null,
          correct = !wrong && !skipped;
      if (!reviewSection.equals("All sections") && !q.section().equals(reviewSection)) continue;
      if (!(switch (reviewFilter) {
        case "Wrong and skipped" -> wrong || skipped;
        case "Wrong only" -> wrong;
        case "Skipped only" -> skipped;
        case "Correct only" -> correct;
        default -> true;
      })) continue;
      shown++;
      VerticalLayout card = new VerticalLayout();
      card.setWidthFull();
      card.setSpacing(false);
      card.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)");
      card.getStyle().set("border-radius", "var(--lumo-border-radius-l)");
      Span label =
          new Span(
              "Q"
                  + q.id()
                  + " · "
                  + (wrong ? "Incorrect" : skipped ? "Skipped" : "Correct")
                  + " · "
                  + q.topic());
      label.getStyle().set("font-weight", "bold");
      card.add(label, new H4(q.q()));
      card.add(
          new Paragraph(
              "Your answer: " + (selected == null ? "Not answered" : q.options().get(selected))),
          new Paragraph("Correct answer: " + q.options().get(q.answer())));
      String exp = q.explanation();
      int url = exp.indexOf(" https://");
      card.add(
          new Paragraph(
              "Solution: "
                  + (url < 0 ? exp : exp.substring(0, url).replaceFirst("Source:$", "").strip())));
      if (!q.history().isEmpty()) card.add(ExamComponents.historyPanel(q));
      if (url >= 0) {
        Anchor source = new Anchor(exp.substring(url + 1).strip(), "Official source");
        source.setTarget("_blank");
        card.add(source);
      }
      if (wrong || skipped)
        card.add(new Button("Mistake Replay: similar questions", e -> mistakeReplay(q)));
      body.add(card);
    }
    if (shown == 0) body.add(new Paragraph("No questions match this filter."));
    Button restart =
        new Button(
            "Start new attempt",
            e -> {
              Dialog d = new Dialog();
              d.setHeaderTitle("Reset this attempt?");
              d.add(new Paragraph("Your current review will be replaced."));
              d.getFooter()
                  .add(
                      new Button("Cancel", x -> d.close()),
                      new Button(
                          "Reset",
                          x -> {
                            d.close();
                            VaadinSession.getCurrent().setAttribute(Attempt.class, null);
                            VaadinSession.getCurrent().setAttribute(Registration.class, null);
                            a = null;
                            reg = null;
                            qs = bank.questions();
                            title.setText("RailMockMitra");
                            home();
                          }));
              d.open();
            });
    body.add(restart);
    mountTools();
  }

  private void progressDashboard() {
    body.removeAll();
    body.add(
        new H2("My Progress"),
        new Paragraph(
            "Completed standard CBT attempts only. Untimed practice and pressure drills remain in"
                + " saved reports, separate from the standard score."),
        PracticeComponents.analytics(results));
    body.add(
        new Button(
            "Back",
            e -> {
              if (a != null && a.submitted()) review();
              else home();
            }));
    mountTools();
  }

  private void mistakeReplay(Question original) {
    PracticeComponents.mistakeReplay(original, generator, reg.paper());
  }
}
