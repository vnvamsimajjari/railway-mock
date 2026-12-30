# Architecture and learning guide

Source expanded from the live deployment's GitHub commit 3c4d7ee7. Java, CSS, JavaScript and the question-bank contents are unchanged. This is independent exam practice, not an official RRB app.

## Stack
Java 21 + Spring Boot 3.4.4 + Vaadin Flow 24.7.2 + Maven + PDFBox. No database needed; local question data and browser localStorage for reports/history.

## Folder structure
- pom.xml: Maven dependencies and builds.
- Dockerfile: deployment container.
- src/main/java/com/rrb/practice/: Spring Boot entry point, UI and business logic.
- src/main/frontend/styles/mock.css: page styles, layout, responsive design.
- src/main/resources/: properties, JSON question data, local browser proctoring assets.
- src/test/: Java and JavaScript tests.

## Reading order
1. MockApplication.java: application startup.
2. MockView.java: Vaadin route, registration, consent, exam, timer, navigation, result.
3. Registration.java and Question.java: domain records.
4. GeneratedQuestionService.java: selects archived or locally generated question papers; legacy optional API.
5. QuestionBank.java and PreviousQuestionBank.java: question data loading.
6. LocalQuestionFactory.java: template-based generation.
7. Attempt.java: exam state, marking, timing, score.
8. LocalResults.java: local reports, PDF, question history.
9. mock.css: responsive component styling.
10. face-continuity.js: temporary browser-only continuity monitoring, not proof of identity.

Registration -> consent -> question paper preparation -> begin -> answer navigation -> submit -> score -> local history / PDF.

## Build your own next project
Create a separate Java 21 Spring Boot project, then add Vaadin. Define the route and CSS first, separate models and logic into services instead of copying the large prototype view wholesale. Add tests for logic. For persistent or cross-device data, add server-side authentication and a database. Run with `mvn spring-boot:run` then build with `mvn -Pproduction clean package`. Never commit credentials or production personal data.
