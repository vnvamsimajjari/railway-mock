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

  @Test
  void archivedQuestionsHaveQuestionSpecificWorkingAndPdfKeepsSteps() throws Exception {
    var mapper = new ObjectMapper();
    var archive = new PreviousQuestionBank(mapper).questions();
    assertEquals(900, archive.size());
    var solutions = WorkedSolutions.load(mapper);
    assertEquals(900, solutions.size());
    assertTrue(archive.stream().allMatch(q -> q.explanation().startsWith("Question meaning:")
        && q.explanation().contains("Formula / rule:")
        && q.explanation().contains("Step 1:")));
    var discount = archive.stream().filter(q -> q.id() == 70).findFirst().orElseThrow();
    var ratio = archive.stream().filter(q -> q.id() == 78).findFirst().orElseThrow();
    assertTrue(discount.explanation().contains("100/1000 x100=10%"));
    assertTrue(ratio.explanation().contains("56=2x"));
    assertTrue(ratio.explanation().contains("A=5x28=140"));
    var selected = List.of(discount.answer(), ratio.answer());
    var questions = List.of(discount.renumber(1), ratio.renumber(2));
    var service = new LocalResults(mapper);
    var reg = Registration.create("QA Candidate", 1, questions);
    var attempt = new Attempt(2, 0);
    attempt.choose(0, selected.get(0));
    attempt.choose(1, selected.get(1));
    attempt.submit();
    try (var doc = Loader.loadPDF(service.pdf(service.report(reg, attempt, ""), questions, selected))) {
      String txt = new PDFTextStripper().getText(doc);
      assertTrue(txt.contains("Score: 2.00 / 2"));
      assertTrue(txt.contains("Worked solution"));
      assertTrue(txt.contains("Formula / rule:"));
      assertTrue(txt.contains("Step 1:"));
      assertTrue(txt.contains("100/1000 x100=10%"));
      assertTrue(txt.contains("56=2x"));
      assertTrue(txt.contains("A=5x28=140"));
      assertTrue(txt.contains("Final answer:"));
      assertFalse(txt.contains("The archived UG response-sheet answer key marks"));
    }
  }
}
