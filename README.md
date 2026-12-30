# RailMockMitra
Independent RRB NTPC Undergraduate CBT-1 practice app built by Vamsi Majjari using Java 21, Spring Boot 3.4.4, Vaadin 24.7.2 and Maven. This is not an official RRB exam or scorecard.

## Run locally
Install JDK 21 and Maven. Run `mvn spring-boot:run`, then open http://localhost:8080. Run `mvn test` for Java tests and `node --test src/test/js/*.test.js` for browser logic tests. Production: `mvn -Pproduction clean package`; run `java -jar target/rrb-mock-1.0.0.jar` or build the Dockerfile. A live server is required for the exam. No database or paid question-generation service is required.

## Practice modes
- Standard CBT-1: 100 questions, 90 minutes, Mathematics 30, Reasoning 30, General Awareness 40. +1 correct, −1/3 wrong, 0 skipped. Timer begins on Begin exam.
- PDF previous papers: 100 answer-key-matched archived questions; mixed difficulty. Generated mixed: 50 archived and 50 new Java-built questions with the same section split. Simple/Medium/Hard vary original model values and some multi-step questions; not calibrated historical difficulties. No external API or credentials.
- Untimed practice: the same paper choices, no countdown, track each question's elapsed time. Separate from standard CBT scores; no camera or microphone needed.
- Pressure drill: 20 new Hard mathematics/reasoning questions, 15-minute red countdown, separate results; no change to standard CBT rules.

The expanded practice bank includes number/alphabet series, coding-decoding, analogy, syllogism, relationships, geometry, trigonometry, statistics, science and dated current affairs. New model coverage targets are for practice, not official RRB topic weights. Current affairs include direct primary-source links in review. Exact and heuristic same-value duplicate exclusions use the browser's last 3,000 seen stems; if the available new pool runs out, choose another source or reset only question history.

## Local progress and revision
My Progress uses completed standard mocks only: latest/best score, count, attempted accuracy, streak, observed wrong/skipped and sample sizes per topic, and measured time. Old reports without topic details remain valid for score summaries and do not invent topic statistics. Adaptive weighting is optional and preserves 30/30/40 and archive/generated split. Recommendation uses up to three latest standard scores: below 35 Simple, 35–<60 Medium, 60+ Hard. No minimum-score access gate. Optional discipline mode after three missed days can be turned off or unlocked by completing untimed practice that day. Review offers available distinct same-topic variants (up to 3, never fabricates when unavailable).

Registration asks name or anonymous mode. Mobile is optional, unverified, not used or saved; no login or account creation. Browser-local score history and feedback, downloadable PDF, and seen-question history are separate. Clearing device data removes local settings and history. Reports are not centrally collected.

Home/review offer optional self-review voice recording (maximum 60 seconds), explicit start/stop/play/delete, only local IndexedDB, no uploads and no autoplay. It is separate from exams; next-day playback prompt appears in the app. Dark mode and mobile layout are available. Offline fallback only explains connectivity; it does not run or cache exams.

## Standard mock privacy
Standard CBT uses local camera/microphone preview, optional fullscreen and temporary same-session face comparison. It cannot verify identity/liveness or reliably detect another physical device. No media or descriptors recorded or uploaded in the exam. Persistent 60-second detection failure or leaving the tab for >3 seconds ends the attempt. Up to two breaks per rolling hour; the standard timer continues. Face-api.js 0.22.2 and upstream model license are bundled under proctor resources.

## Archive scope
Curated 900-question bank from 86 saved 2025–2026 UG CBT-1 response-sheet copies, representing 82 selected source shifts. Source labels give actual date/shift/question number and exact stem+correct-answer matches across collected copies, not all RRB exams. Archived answer key preserved; worked explanation may be unavailable. Original questions show no invented historical match. The newer expanded syllabus models are generated locally.
