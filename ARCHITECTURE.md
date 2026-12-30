# RailMockMitra architecture
Independent practice app; Java 21 + Spring Boot 3.4.4 + Vaadin Flow 24.7.2 + Maven + PDFBox.

## Reading order
1. MockApplication.java: application startup.
2. Question.java, Registration.java: domain records, question source, unique test ID and practice mode.
3. PreviousQuestionBank.java, QuestionBank.java: local archive/starter JSON loading.
4. LocalQuestionFactory.java: original math/reasoning model generation, fact-based GA and cited current affairs.
5. GeneratedQuestionService.java: 30/30/40 selection, local/archive split, weighted candidate selection and stem deduplication; separate hard drill and same-topic replay.
6. Attempt.java: answer state, marking, deadline, untimed mode, measured per-question time, scoring and breaks.
7. LocalResults.java: local report schema, score PDF and question history.
8. ProgressAnalytics.java: score summaries, observed weak topics, weights, streak and opt-in discipline.
9. MockView.java: Vaadin route and exam lifecycle orchestration.
10. ExamComponents.java: reusable source-history and proctor UI elements; PracticeComponents.java owns progress and Mistake Replay presentation.
11. src/main/frontend/mock-browser.js: browser-only standard exam media/fullscreen code, face monitor.
12. src/main/frontend/practice-tools.js: non-exam theme and private self-review recording.
13. src/main/frontend/styles/mock.css: theme and responsive layout.
14. src/main/resources/META-INF/resources/: local face models and static offline fallback.
15. src/test/: Java and JS tests.

Standard CBT flow: registration → terms → prepare paper → local camera/mic enrollment → begin → answer navigation → submit → score/review → local reports and PDF. Untimed and drill modes have dedicated consent/introduction and no exam proctoring. Practice results do not inflate standard mock analytics. No remote AI provider, no database, no server-side personal account storage. Server restart ends server-session attempts; browser local data persists until cleared.
