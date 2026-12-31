package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class LocalResultsTest {
  @Test
  void historyAndPdf() throws Exception {
    var mapper = new ObjectMapper();
    var service = new LocalResults(mapper);
    var bank = new QuestionBank(mapper);
    var r = Registration.create("Test Candidate", 1, bank.questions());
    var a = new Attempt(100, 0);
    a.choose(0, bank.questions().get(0).answer());
    a.submit();
    var report = service.report(r, a, "Easy to use");
    String json = service.upsert(null, report);
    assertFalse(json.contains("9876543210"));
    assertEquals(1, service.read(service.upsert(json, report)).size());
    byte[] pdf = service.pdf(report);
    try (var doc = Loader.loadPDF(pdf)) {
      String txt = new PDFTextStripper().getText(doc);
      assertTrue(txt.contains("Test Candidate"));
      assertTrue(txt.contains("Score: 1.00 / 100"));
      assertTrue(txt.contains("Easy to use"));
      assertFalse(txt.contains("9876543210"));
    }
  }

  @Test
  void detailedPdfIncludesAllQuestionsAnswersAndExplanations() throws Exception {
    LocalResults service = new LocalResults(new ObjectMapper());
    List<Question> questions = new ArrayList<>();
    List<Integer> selected = new ArrayList<>();
    for (int i = 1; i <= 100; i++) {
      questions.add(
          new Question(
              i,
              "Mathematics",
              "Percentages",
              "Question marker " + i + ": 2 × ₹5?",
              List.of("Rs. 5", "Rs. 10", "Rs. 15", "Rs. 20"),
              1,
              "Multiply",
              "Explanation marker "
                  + i
                  + ": multiply 2 by 5. "
                  + "Detailed explanation text. ".repeat(12)));
      selected.add(i == 1 ? 1 : null);
    }
    Registration reg = Registration.create("QA Candidate", 1, questions);
    Attempt attempt = new Attempt(100, 0);
    attempt.choose(0, 1);
    attempt.submit();
    LocalResults.Report report = service.report(reg, attempt, "");
    try (var doc = Loader.loadPDF(service.pdf(report, questions, selected))) {
      String text = new PDFTextStripper().getText(doc);
      assertTrue(doc.getNumberOfPages() > 3);
      assertTrue(text.contains("Score: 1.00 / 100"));
      assertTrue(text.contains("Answer key & explanations"));
      assertTrue(text.contains("Correct answer: B. Rs. 10"));
      assertTrue(text.contains("Your answer: B. Rs. 10"));
      assertTrue(text.contains("Your answer: Not answered"));
      for (int i = 1; i <= 100; i++) {
        assertTrue(text.contains("Q" + i + " | Mathematics"));
        assertTrue(text.contains("Explanation marker " + i + ":"));
      }
      assertTrue(text.contains("2 x Rs. 5?"));
    }
    try (var doc = Loader.loadPDF(service.pdf(report))) {
      assertFalse(new PDFTextStripper().getText(doc).contains("Answer key & explanations"));
    }
  }
}
