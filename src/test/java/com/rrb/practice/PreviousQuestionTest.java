package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;

class PreviousQuestionTest {
  @Test
  void archivedSourceMetadata() throws Exception {
    var bank = new PreviousQuestionBank(new ObjectMapper());
    assertEquals(900, bank.questions().size());
    assertEquals(
        270, bank.questions().stream().filter(x -> x.section().equals("Mathematics")).count());
    assertEquals(10, bank.questions().stream().filter(x -> x.history().size() > 1).count());
    var h =
        bank.questions().stream()
            .filter(x -> x.q().contains("leading Indian political leaders"))
            .findFirst()
            .orElseThrow()
            .history();
    assertEquals(2, h.size());
    assertEquals("2025-08-13", h.get(0).date());
    assertEquals(2, h.get(0).shift());
    assertEquals(20, h.get(0).questionNumber());
    assertEquals(35, h.get(1).questionNumber());
  }

  @Test
  void instantArchivedPaperDoesNotRequireApiAndDoesNotRepeat() throws Exception {
    var mapper = new ObjectMapper();
    var bank = new QuestionBank(mapper);
    var previous = new PreviousQuestionBank(mapper);
    var svc = new GeneratedQuestionService(previous);
    var first = svc.archivedPaper(List.of());
    assertEquals(100, first.size());
    assertEquals(30, first.stream().filter(q -> q.section().equals("Mathematics")).count());
    assertEquals(30, first.stream().filter(q -> q.section().equals("Reasoning")).count());
    assertEquals(40, first.stream().filter(q -> q.section().equals("General Awareness")).count());
    assertTrue(first.stream().allMatch(q -> !q.history().isEmpty()));
    var history =
        first.stream().map(q -> new LocalResults.SeenQuestion(q.section(), q.q())).toList();
    var second = svc.archivedPaper(history);
    assertEquals(100, second.size());
    assertEquals(
        200,
        java.util.stream.Stream.concat(first.stream(), second.stream())
            .map(q -> GeneratedQuestionService.normalized(q.q()))
            .distinct()
            .count());
    assertEquals("Previous papers (mixed difficulty)", Registration.level(4));
  }

  @Test
  void locallyGeneratedMixedWithoutApi() throws Exception {
    var mapper = new ObjectMapper();
    var bank = new QuestionBank(mapper);
    var previous = new PreviousQuestionBank(mapper);
    var svc = new GeneratedQuestionService(previous);
    var first = svc.localPaper(1, List.of());
    var history =
        first.stream().map(q -> new LocalResults.SeenQuestion(q.section(), q.q())).toList();
    var second = svc.localPaper(3, history);
    for (var paper : List.of(first, second)) {
      assertEquals(100, paper.size());
      assertEquals(50, paper.stream().filter(q -> !q.history().isEmpty()).count());
      assertEquals(30, paper.stream().filter(q -> q.section().equals("Mathematics")).count());
      assertEquals(30, paper.stream().filter(q -> q.section().equals("Reasoning")).count());
      assertEquals(40, paper.stream().filter(q -> q.section().equals("General Awareness")).count());
      assertTrue(
          paper.stream()
              .allMatch(
                  q ->
                      q.options().stream().distinct().count() == 4
                          && q.answer() >= 0
                          && q.answer() < 4));
    }
    assertEquals(
        200,
        java.util.stream.Stream.concat(first.stream(), second.stream())
            .map(q -> GeneratedQuestionService.normalized(q.q()))
            .distinct()
            .count());
  }

  @Test
  void localTemplateOptionsAndMediumPaper() throws Exception {
    var factory = new LocalQuestionFactory(new Random(729));
    for (int difficulty = 1; difficulty <= 3; difficulty++)
      for (int j = 0; j < 600; j++) {
        for (var q : List.of(factory.math(j, difficulty), factory.reasoning(j, difficulty))) {
          assertEquals(4, q.options().stream().distinct().count());
          assertTrue(q.answer() >= 0 && q.answer() < 4);
          assertFalse(q.explanation().isBlank());
        }
      }
    var mapper = new ObjectMapper();
    var bank = new QuestionBank(mapper);
    var previous = new PreviousQuestionBank(mapper);
    var svc = new GeneratedQuestionService(previous);
    var paper = svc.localPaper(2, List.of());
    assertEquals(100, paper.size());
    assertEquals(50, paper.stream().filter(q -> q.history().isEmpty()).count());
  }

  @Test
  void expandedTopicCoverageAndPressureDrill() throws Exception {
    var svc = new GeneratedQuestionService(new PreviousQuestionBank(new ObjectMapper()));
    List<LocalResults.SeenQuestion> history = new ArrayList<>();
    for (int level = 1; level <= 3; level++) {
      var paper = svc.localPaper(level, history, Map.of("Reasoning|Number series", 3.0));
      var topics = paper.stream().filter(q -> q.history().isEmpty()).map(Question::topic).toList();
      for (String topic :
          List.of(
              "Number series",
              "Alphabet series",
              "Coding-decoding",
              "Geometry",
              "Trigonometry",
              "Statistics",
              "Current affairs",
              "Physics",
              "Chemistry",
              "Biology")) assertTrue(topics.contains(topic), topic);
      assertEquals(100, paper.size());
      assertEquals(50, paper.stream().filter(q -> q.history().isEmpty()).count());
      paper.forEach(q -> history.add(new LocalResults.SeenQuestion(q.section(), q.q())));
    }
    var drill = svc.drill(history, Map.of());
    assertEquals(20, drill.size());
    assertTrue(drill.stream().allMatch(q -> q.history().isEmpty()));
  }
}
