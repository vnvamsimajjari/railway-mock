package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;

class ApiMockTest {
  @Test
  void registrationUsesNameOnly() throws Exception {
    var qs = new QuestionBank(new ObjectMapper()).questions();
    var r = Registration.create("Test User", 2, qs);
    assertEquals("Medium", r.label());
    assertNotEquals(r.id(), Registration.create("Test User", 2, qs).id());
    assertThrows(IllegalArgumentException.class, () -> Registration.create(" ", 2, qs));
    var a = new Attempt(3, 0);
    a.choose(0, 1);
    a.choose(2, 0);
    assertEquals("1, 3", LocalResults.numbers(a, true));
    assertEquals("2", LocalResults.numbers(a, false));
  }

  @Test
  void localQuestionHistoryAndDuplicates() throws Exception {
    var mapper = new ObjectMapper();
    var bank = new QuestionBank(mapper);
    var store = new LocalResults(mapper);
    var prior = store.seen(store.recordQuestions(List.of(), bank.questions()));
    assertEquals(100, prior.size());
    assertTrue(store.seen("[]").isEmpty());
    assertTrue(
        GeneratedQuestionService.nearDuplicate(
            "A shopkeeper bought a book for 250 rupees and sold it for 300 rupees.",
            "A shopkeeper bought a book for 250 rupees and sold it for 300 rupees!"));
    assertFalse(
        GeneratedQuestionService.nearDuplicate(
            "A shopkeeper bought a book for 250 rupees and sold it for 300 rupees.",
            "A shopkeeper bought a book for 350 rupees and sold it for 500 rupees."));
  }
}
